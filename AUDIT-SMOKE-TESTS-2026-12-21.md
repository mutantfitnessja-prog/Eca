# HÉCATE — Auditoría de humo de módulos y límites de acceso

Fecha: 2026-12-21  
Alcance: pruebas GET no destructivas en Hatchable; no se ejecutaron compras, claims, combates, migraciones ni despliegues.

## Resultado ejecutivo

- EMPIRE v21: endpoint administrativo de salud responde correctamente como admin (HTTP 200); el mismo endpoint rechaza llamadas anónimas (HTTP 401).
- MINER v213: endpoints de minería y cartera responden como usuario autenticado (HTTP 200) y rechazan llamadas públicas (HTTP 401). El catálogo público informa que las ventas están desactivadas.
- CARDS v147: colección, arena y catálogo cosmético HEC responden como usuario autenticado (HTTP 200) y rechazan llamadas públicas (HTTP 401).
- Las funciones consultadas no registraron errores en sus contadores de invocaciones de las últimas 24 horas al momento de la inspección.
- Dry-run de EMPIRE: sin errores ni advertencias; indicó 1 migración en el conjunto que se desplegaría. No se desplegó porque esta auditoría no necesitaba cambiar producción.

## Automatizaciones y registros (consulta adicional)

Consulta realizada el 2026-12-21 mediante Hatchable:
- **MINER:** tarea horaria `/api/jobs/process-stripe-inbox` activa; 152 ejecuciones en 7 días, 0 errores, sin último error.
- **CARDS:** limpieza PvP horaria activa (168 ejecuciones/7 días), rotación diaria activa (7/7) y clasificación semanal activa (1/1); las tres con 0 errores y sin último error.
- **EMPIRE:** barrido horario de salud activo (45 ejecuciones/7 días), 0 errores y sin último error.
- Los filtros de logs de nivel error devolvieron 0 entradas en las últimas 24 horas para MINER, CARDS y EMPIRE.

Esto verifica el estado declarado y el historial de ejecuciones de las tareas; no demuestra por sí solo la corrección funcional de cada proceso ni garantiza futuras ejecuciones.

## Matriz de pruebas

| Módulo | Ruta | Anónimo | Usuario autenticado | Resultado |
|---|---|---:|---:|---|
| EMPIRE | GET /api/ops/health | 401 | No aplica (requiere admin) | Correcto |
| EMPIRE | GET /api/ops/health | — | Admin 200 | Correcto |
| MINER | GET /api/player/mining | 401 | 200 | Correcto |
| MINER | GET /api/player/wallet | 401 | 200 | Correcto |
| MINER | GET /api/products | No probado | 200 | Catálogo disponible; ventas desactivadas |
| MINER | GET /api/checkout | 401 | No probado | Rechazo anónimo correcto |
| CARDS | GET /api/collection | 401 | 200 | Correcto |
| CARDS | GET /api/arena | 401 | 200 | Correcto |
| CARDS | GET /api/shop/hec | 401 | 200 | Correcto |

Las pruebas autenticadas usaron el nivel de prueba de usuario proporcionado por Hatchable; no se realizaron acciones de compra ni cambios de saldo intencionados.

## Hallazgos y decisiones

1. **Separación de módulos preservada.** MINER mantiene su libro mayor HEC y CARDS su propia economía de cosméticos. No se fusionan carteras, saldos, inventarios ni tablas.
2. **Límites de acceso activos.** Los endpoints de datos personales probados rechazan llamadas anónimas en el borde de la plataforma.
3. **Comercio MINER aún cerrado.** El endpoint de catálogo informa `sales_enabled: false`; no se debe activar Checkout hasta completar revisión legal, fiscal, consentimiento, entrega e idempotencia en sandbox.
4. **Monitor EMPIRE administrativo.** La ruta de salud está protegida como admin y no expone el panel de estado a visitantes anónimos.
5. **Cobertura incompleta.** No se probaron POST/PUT/DELETE, webhooks con firmas, tareas programadas, compras, reembolsos, PvP con dos cuentas, ni recuperación de cuenta.
6. **Próxima prioridad.** Añadir pruebas automatizadas reproducibles en CI a los repositorios que contienen código fuente; primero inventariar sus stacks y no asumir que el repositorio coordinador Eca es la aplicación.

## Revisión estática adicional del flujo de comercio MINER

Lectura de código, sin ejecutar pagos ni cambiar configuración:
- El endpoint Stripe valida la firma con `webhooks.verifyHmac` sobre el cuerpo original y consulta el secreto desde la configuración segura; los eventos aceptados se guardan en una bandeja con restricción de evento duplicado.
- El procesador de la bandeja contrasta pedido, producto, sesión Stripe, estado pagado, importe y moneda antes de entregar.
- La actualización de pedido, entitlement, acreditación HEC, recompensas de referido y cierre del evento se agrupan en una transacción de base de datos. Hay restricciones de unicidad para evitar duplicar entregas/acreditaciones.
- Las recompensas de afiliación se controlan mediante configuración y permanecen apagadas según el estado operativo documentado.

**Pendiente antes de abrir ventas:** pruebas de integración en sandbox del proveedor para pagos completados, pagos asíncronos, eventos repetidos, eventos fuera de orden, importe/moneda discordantes, fallos de entrega, reintentos, reembolsos y contracargos. La revisión estática no sustituye esas pruebas y no se ha verificado aquí el ciclo de reembolso/contracargo.

## Límites de esta auditoría

- Una prueba HTTP 200 confirma que la ruta responde, no que todas las reglas de negocio sean correctas.
- Los contadores de errores son una fotografía del momento de consulta.
- No se ejecutó escaneo DAST contra producción ni se descargaron ZIP de procedencia no verificada.
- No se desplegó ninguna modificación ni se tocaron claves, pagos, pedidos o saldos.

## Referencias de seguridad y automatización

- Playwright MCP: https://playwright.dev/docs/getting-started-mcp
- Playwright Test: https://github.com/microsoft/playwright
- OWASP AI Agent Security Cheat Sheet: https://cheatsheetseries.owasp.org/cheatsheets/AI_Agent_Security_Cheat_Sheet.html
- OWASP Agent and MCP Security: https://github.com/OWASP/DevSecOpsGuideline/blob/master/current-version/2-Process/2-2-Develop/2-2-5-AI-Agent-and-MCP-Security.md

