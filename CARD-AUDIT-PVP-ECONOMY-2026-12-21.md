# HÉCATE CARDS — Auditoría estática PvP y economía interna
Fecha: 2026-12-21
Proyecto Hatchable: `proj_Bm035sUaEah8` (versión live conocida v147)
Alcance: lectura de código y migraciones; no se ejecutaron partidas, compras, reclamaciones ni cambios de datos. No se desplegó nada.

## Hallazgos principales

### P1 — El reparto de recompensas PvP puede quedarse sin completar
Archivo: `api/arena/action.js`.
La acción que termina el duelo primero persiste `status='completed'` y `winner_id`; después publica eventos y, en una consulta separada, intenta aplicar XP, fragmentos y rating mediante `rewards_applied`. Si la publicación de eventos o la consulta de liquidación falla después de guardar el resultado, el duelo ya está cerrado. Las siguientes acciones se rechazan porque el estado ya no es `active`, y el trabajo periódico `api/jobs/pvp-cleanup.js` solo cancela partidas activas abandonadas: no recupera liquidaciones pendientes.
Impacto: un duelo puede quedar registrado como finalizado pero sin entregar la progresión correspondiente.
Recomendación: separar la liquidación en un job idempotente que procese `status='completed' AND winner_id IS NOT NULL AND rewards_applied=false`; ejecutarlo periódicamente y mantener una clave única por match para auditoría. El cierre del duelo no debe depender de que las notificaciones funcionen. Añadir prueba de fallo entre el commit del resultado y la liquidación.

### P1 — Abrir sobres no tiene clave de idempotencia
Archivo: `api/shop/open-pack.js`.
El gasto de 80 fragmentos, la asignación de carta y el avance de misiones se realizan juntos en una sola sentencia SQL, lo cual evita una asignación parcial dentro de esa operación. Sin embargo, la petición no exige una clave idempotente. Si el servidor completa la operación y la respuesta se pierde, el cliente puede repetir la petición y gastar otros 80 fragmentos para abrir un segundo sobre.
Impacto: dobles aperturas involuntarias en reintentos de red.
Recomendación: exigir `idempotency_key` por usuario y operación, guardar el resultado del sobre asociado a esa clave y devolver el mismo resultado ante reintentos. Probar reintentos concurrentes y respuesta perdida.

### P2 — Notificaciones en el camino crítico del turno
Archivo: `api/arena/action.js`.
Después de guardar el nuevo estado del duelo se publican dos eventos antes de ejecutar la liquidación de recompensas. Si un evento falla, la partida ya habrá cambiado en base de datos, pero la petición puede terminar con error y no alcanzar la liquidación.
Recomendación: tratar las notificaciones como efectos secundarios recuperables (outbox o captura de error) y ejecutar la liquidación independientemente de ellas. El cliente debe volver a consultar el estado ante errores ambiguos.

## Controles positivos observados

- Endpoints de Arena, colección, mazos, sobres y tienda declaran acceso autenticado `user`.
- Las acciones de duelo comprueban que el usuario pertenece a la partida y que le corresponde el turno (salvo rendición).
- Las mutaciones del estado PvP usan comparación del estado anterior en el UPDATE; una acción concurrente obsoleta recibe conflicto en vez de sobrescribir el turno más reciente.
- La liquidación de recompensas tiene un marcador persistente `rewards_applied` y un límite de cinco recompensas por pareja y día.
- El matchmaking usa un bloqueo asesor global, selección con `FOR UPDATE SKIP LOCKED` y limpieza de tickets de ambos participantes.
- Guardado de mazos: 8–30 cartas, máximo dos copias, lista permitida y comprobación de propiedad contra la colección.
- Compra de reliquias HEC: exige clave idempotente, usa bloqueo por jugador, verifica saldo y registra débito, inventario y ledger en una operación SQL.
- La colección solo devuelve cartas del usuario autenticado; la respuesta pública de partida oculta la mano rival y ambos mazos de robo.

## Pendiente antes de considerar producción validada

1. Implementar y probar recuperación automática de liquidaciones PvP pendientes.
2. Añadir idempotencia a apertura de sobres.
3. Añadir pruebas automatizadas de concurrencia, reintentos, fallos de notificación y liquidación.
4. Ejecutar pruebas de extremo a extremo en entorno de prueba con dos cuentas controladas; no usar cuentas reales ni balances de producción.
5. Revisar por separado límites de frecuencia, abuso de matchmaking y consistencia del catálogo de cartas/efectos.

## Estado de cambios
Solo se ha añadido este informe al repositorio coordinador Eca. No se modificó el código de HÉCATE CARDS, no se cambió la base de datos y no se desplegó ninguna versión.
