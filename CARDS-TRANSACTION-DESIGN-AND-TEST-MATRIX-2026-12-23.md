# HÉCATE CARDS — detalles de atomicidad y pruebas de compra
Fecha: 23-12-2026
Proyecto revisado: Hatchable `proj_Bm035sUaEah8`, v151.
Alcance: revisión estática del código y del esquema; sin cambios en producción ni lecturas de saldos personales.

## Confirmaciones del esquema
- `hec_transactions` tiene unicidad por `(user_id, idempotency_key)`.
- `pack_open_requests` tiene clave primaria compuesta por `(user_id, idempotency_key)`.
- `player_cosmetics` tiene clave primaria compuesta por `(user_id, cosmetic_id)`.
- `player_inventory` tiene clave primaria compuesta por `(user_id, item_id)`.
- `player_profiles` tiene restricciones CHECK para nivel, XP, victorias y shards; incluye una restricción de shards no negativos.
- `hec_wallets` tiene una restricción CHECK para el balance.
- `card_collection` tiene una restricción CHECK para quantity.
- La inspección del esquema no ha demostrado por sí sola el comportamiento concurrente de los endpoints.

## Matices del SDK Hatchable que cambian el diseño
La guía oficial de Hatchable `data/transactions` confirma:
1. `db.transaction([...])` ejecuta las sentencias secuencialmente en una sola transacción Postgres; error SQL en cualquier sentencia revierte todas.
2. Un UPDATE que devuelve cero filas NO provoca rollback por sí mismo.
3. No se puede intercalar lógica JavaScript entre sentencias de la lista.
4. La guía recomienda CHECK constraints o un guard SQL que provoque error para revertir condiciones lógicas, o bien una fase SELECT/check en JS seguida de una transacción condicional.
5. Una CTE modificadora y su SELECT principal comparten snapshot; no se debe releer la tabla para inferir cambios hechos por esa CTE.

Por tanto, el arreglo no debe consistir solo en envolver el código actual en `db.transaction`. Debe definir de forma explícita cómo se valida saldo suficiente y cómo se hace rollback si no se puede debitar.

## Hallazgos adicionales del código
### Tienda HEC
- El handler ejecuta la concesión inicial de 50 HEC en la ruta GET, mediante un grant idempotente `welcome-hec-v1`; GET tiene efectos de escritura.
- La compra principal está en una única sentencia con CTEs; el advisory lock, lectura de recibo, débito, inventario y ledger comparten la sentencia.
- El registro `game_audit_events` se inserta después, en una llamada separada. Si falla el audit insert, la compra ya pudo confirmarse aunque la petición devuelva error.
- El retry con la misma clave puede recuperar el recibo, pero el audit event podría no existir o duplicarse según el camino de ejecución.

### Cosméticos
- Débito e inserción de propiedad están dentro de una única sentencia CTE, pero el advisory lock y la comprobación de propiedad usan el snapshot de esa sentencia.
- No hay clave idempotente de solicitud ni recibo específico de compra.
- El evento de auditoría se inserta después, fuera de la operación que debita y concede.

### Apertura de sobres
- Débito, carta, progreso de misión, audit event y recibo se producen en una sola sentencia CTE.
- La clave única del recibo debería hacer que una colisión de unicidad aborte la sentencia entera; falta verificar si el cliente recibe un error recuperable y cómo devolver el recibo original.
- El advisory lock está dentro de la misma sentencia, por lo que la lectura del recibo anterior y la selección del premio no deben asumir un snapshot actualizado después de esperar por el lock.

## Diseño de corrección recomendado
1. Para HEC y cosméticos, definir un contrato de idempotencia por usuario y clave, incluyendo el identificador de artículo. Rechazar la reutilización de una clave para un artículo distinto.
2. Hacer que la adquisición del lock transaccional sea una sentencia separada y anterior a la sentencia que lee el recibo y muta datos, dentro de la misma transacción; validar el comportamiento del SDK en staging.
3. Asegurar rollback real para saldo insuficiente mediante CHECK constraint ya existente cuando sea aplicable, o guard SQL que genere error; nunca confiar solo en `rowCount === 0`.
4. Incluir recibo, débito, propiedad/inventario, ledger y audit event en la misma transacción cuando representen una única compra.
5. Para el welcome grant GET, mantener la idempotencia existente y estudiar mover la inicialización a un flujo explícito; cualquier cambio de contrato requiere revisar clientes que consumen esa ruta.
6. Reintento tras timeout: devolver el recibo confirmado de la misma clave, sin volver a mutar saldo ni inventario.
7. Probar en una base aislada con fixtures desechables y dos o más conexiones concurrentes; nunca en la base de producción.

## Matriz mínima de pruebas
- Dos solicitudes simultáneas, misma clave y mismo artículo.
- Dos solicitudes simultáneas, misma clave y artículos distintos.
- Dos claves distintas para el mismo artículo no acumulable.
- Dos compras distintas con saldo suficiente.
- Saldo exacto, saldo insuficiente y dos compras que compiten por saldo insuficiente.
- Timeout tras commit y reintento con la misma clave.
- Fallo forzado del audit event.
- Verificar siempre: saldo inicial/final, número de recibos, cantidad concedida, número de ledger y eventos de auditoría.

## Estado
Informe documental solamente. No se creó staging, no se ejecutaron compras, no se insertaron fixtures y no se cambió código ni base de datos. No desplegar hasta contar con una base aislada y resultados repetibles.
