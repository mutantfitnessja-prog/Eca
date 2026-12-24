# HÉCATE — revisión de errores runtime
Fecha: 23-12-2026
Alcance: lectura de logs de Hatchable de los últimos 7 días, código fuente actual y consultas SELECT de verificación. No se modificó ningún runtime ni dato.

## MINER principal
- Proyecto observado: `proj_bZiacFq8Teop`, versión observada v249.
- Log histórico: POST `/api/jobs/daily-snapshot` devolvió 500 el 21-12-2026. El error registrado fue permiso insuficiente para ejecutar `CREATE TABLE IF NOT EXISTS ops_daily_snapshot` en el esquema de la aplicación.
- El archivo actual `api/jobs/daily-snapshot.js` ya no ejecuta DDL; solo agrega datos y escribe en la tabla de snapshots.
- La tabla `ops_daily_snapshot` existe en el esquema de la aplicación, confirmado mediante SELECT de information_schema.
- En la ventana más reciente de 24 horas no aparecieron errores MINER.
- Interpretación: incidencia histórica posiblemente ligada a una versión anterior de la función o al intento de inicialización de la tabla. No se ha reproducido en la versión actual. No otorgar permisos CREATE generales ni reintentar DDL en producción.
- Seguimiento 23-12-2026: los logs de hoy muestran dos ejecuciones POST con HTTP 200 (06:56:32 UTC y 10:59:25 UTC); la tarea programada aparece activa y sin last_error. No se ha consultado ni modificado el contenido de snapshots. El error histórico de 21-12 no se ha repetido en estas ejecuciones.
- Próximo control: revisar el siguiente ciclo programado; no invocar manualmente la tarea porque también ejecuta una limpieza de retención de datos antiguos.

## MINER — TIENDA auxiliar
- Proyecto observado: `proj_9JS8BwCJNtxq`, versión observada v7.
- Logs: seis respuestas 503 en `POST /api/checkout` y `POST /api/webhooks/stripe` en los últimos 7 días, incluida una el 23-12-2026.
- El código de checkout devuelve 503 si falta `STRIPE_SECRET_KEY` o si no empieza por `sk_test_`. El webhook devuelve 503 si falta `STRIPE_WEBHOOK_SECRET`.
- El manifiesto de proyecto no muestra variables de entorno expuestas; eso no permite leer ni verificar el contenido del gestor de secretos.
- Interpretación: los 503 son coherentes con secretos Stripe TEST ausentes/no configurados o con un fallo de lectura del gestor de configuración. No hay evidencia en estos logs de un cargo real ni de un checkout de prueba completado.
- Acción segura: mantener checkout y webhooks cerrados; configurar solo claves de prueba en Hatchable Setup cuando el propietario las tenga y verificar el endpoint de salud de Stripe. Nunca introducir secretos en el repositorio, archivos, mensajes o logs.
- Mantener esta tienda auxiliar separada del MINER principal hasta completar conciliación, idempotencia, pedidos y wallet canónica. No fusionar bases de datos ni historiales.

## Riesgos y límites
- No se ejecutaron pagos, reembolsos, webhooks simulados, migraciones, DDL, grants, cambios de saldo ni despliegues.
- Los errores 503 son fallos de configuración/control de disponibilidad, no prueba de transacciones fallidas o exitosas.
- No se puede afirmar que la tienda esté lista para vender.
- No cambiar claves, políticas de permisos o datos productivos sin una operación de configuración explícita y prueba controlada.
