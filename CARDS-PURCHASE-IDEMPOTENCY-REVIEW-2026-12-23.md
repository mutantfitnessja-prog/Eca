# HÉCATE CARDS — revisión de compras e idempotencia
Fecha: 23-12-2026
Proyecto: `proj_Bm035sUaEah8`, versión live observada: v151.

## Estado operativo
- Logs de error de los últimos 7 días: 0 entradas.
- No se ejecutaron compras de prueba en producción ni llamadas POST a tienda.
- No se modificaron HEC, fragmentos, inventarios, colecciones, cosméticos, perfiles, partidas ni ledger.
- Hallazgos siguientes son revisión estática; no equivalen a una reproducción confirmada.

## Hallazgos
### 1. HEC — `api/shop/hec.js`
La compra combina advisory lock, lectura de idempotencia, débito, incremento de inventario y ledger dentro de una única sentencia SQL. El lock está dentro de un CTE de esa misma sentencia. En concurrencia, el snapshot de la sentencia puede no reflejar el commit que libera el lock. Además, `ON CONFLICT DO NOTHING` en el ledger no revierte por sí solo CTE de débito/inventario que ya hayan actualizado filas. El handler puede responder `already_processed` al encontrar el recibo previo sin demostrar que no hubo una segunda mutación.
Severidad: alta, riesgo estático pendiente de reproducción aislada.

### 2. Cosméticos — `api/shop/cosmetics.js`
La compra debita fragmentos y luego inserta el cosmético con `ON CONFLICT DO NOTHING`. No exige clave de idempotencia ni registra un recibo de compra. En una carrera, el insert descartado no garantiza revertir el débito anterior.
Severidad: alta, riesgo estático pendiente de reproducción aislada.

### 3. Apertura de sobres — `api/shop/open-pack.js`
Tiene recibos con clave única y comprobación de reintento, pero el advisory lock también está dentro de la misma sentencia. La inserción del recibo no usa `ON CONFLICT DO NOTHING`; una colisión concurrente de la misma clave debería abortar la sentencia completa y evitar que el débito sobreviva, aunque puede provocar un 500 en el segundo intento en vez de devolver el recibo anterior. Hay que reproducirlo en staging.
Severidad: media, comportamiento concurrente por verificar.

## Corrección propuesta — no aplicada
1. Usar `db.transaction([...])` con dos sentencias SQL separadas: primera, adquirir `pg_advisory_xact_lock(hashtextextended(user_id, 0))`; segunda, ejecutar lectura de recibo/propiedad, débito, concesión e inserción de ledger. Así la lectura crítica ocurre en una sentencia posterior a la espera del lock, dentro de la misma transacción.
2. Mantener débito y concesión/ledger en la misma transacción; cualquier error SQL debe revertir todos los cambios.
3. En cosméticos, añadir recibo idempotente por usuario y clave, con unicidad; una misma clave no podrá utilizarse para otro cosmético.
4. En apertura de sobres, tratar la colisión concurrente de clave como reintento: capturar el conflicto de unicidad y volver a leer el recibo ya confirmado, sin repetir el débito.
5. Crear pruebas en staging con dos solicitudes simultáneas: misma clave/mismo artículo, misma clave/artículo distinto, claves distintas/mismo artículo, dos artículos distintos, saldo justo, saldo insuficiente, timeout y reintento.
6. Verificar tras cada caso: un solo débito, una sola concesión, un recibo coherente y saldo no negativo.

## Orden de trabajo seguro
- No desplegar correcciones hasta disponer de staging y pruebas concurrentes repetibles.
- No ejecutar pruebas de compra contra la base de datos real.
- No editar balances, wallets ni ledger para “arreglar” resultados.
- Mantener CARDS separado de PET, MINER y demás módulos.
