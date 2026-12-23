# HÉCATE EMPIRE — revisión de salud y accesos
Fecha: 23-12-2026
Proyecto Hatchable: `proj_NGOiPSe4ckav`, versión observada v123.

## Verificación de salud
Se ejecutó la ruta administrativa de solo lectura `GET /api/ops/health`. Respondió HTTP 200 y devolvió siete módulos en modo `read_only_monitoring`:
- CARDS: protegido por autenticación (401 al sondeo anónimo); origen alcanzable.
- MINER: HTTP 200; origen alcanzable.
- MINER TIENDA: protegido por autenticación (401); origen alcanzable.
- EMPIRE: protegido por autenticación (401); origen alcanzable.
- PET: fuente archivada, sin despliegue web conectado.
- STUDIO: fuente archivada, sin despliegue web conectado.
- EDITORIAL: fuente archivada, sin despliegue web conectado.

El monitor horario `/api/jobs/health-sweep` está activo, con 0 errores en los últimos 7 días. La función registra solo metadatos de salud y elimina registros de monitorización con más de 30 días.

## Acceso de CARDS
- `GET /api/leaderboard` como usuario anónimo devolvió 401, como exige su acceso declarado.
- La misma ruta como usuario autenticado de prueba devolvió 200.
- No se llamó a `/api/me`, porque tiene efectos secundarios de inicialización.

## MINER y tienda auxiliar
- `GET /api/products` en MINER devolvió 200 y `sales_enabled: false`.
- `GET /api/player/wallet` como anónimo devolvió 401.
- En la tienda auxiliar, los logs de las últimas 24 h muestran errores 503 en checkout/webhook. No se ejecutó ningún POST de compra o webhook. La configuración de pagos de prueba sigue siendo un requisito pendiente; no se leyeron ni cambiaron secretos.
- No se habilitaron ventas ni se realizaron cargos.

## Estado y límites
- No se modificaron rutas, permisos, datos, balances, inventarios, claves, configuraciones de pago ni despliegues.
- Los 401 de las sondas son respuestas esperadas de protección, no fallos de disponibilidad.
- PET, STUDIO y EDITORIAL aparecen como fuentes archivadas, no como aplicaciones desplegadas.
- Los 503 de la tienda auxiliar deben resolverse con configuración TEST segura y validación posterior; no usar claves live ni abrir ventas hasta completar QA.
