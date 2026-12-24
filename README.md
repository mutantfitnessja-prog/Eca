# HÉCATE — Índice central del ecosistema

## Puerta principal
**HÉCATE EMPIRE:** https://hecate-empire.hatchable.site/

EMPIRE es el punto único de entrada y dirección del ecosistema. Su dashboard reúne el directorio de módulos, operaciones, comercio canónico y archivo. El portal está actualmente en modo privado.

## Módulos y estado verificado (23-12-2026)

| División | Estado | Dirección / fuente |
|---|---|---|
| HÉCATE MINER | v249 activo; ventas cerradas | https://hecate-miner.hatchable.site |
| HÉCATE CARDS | v151 activo; auditoría de compras pendiente | https://hecate-cards.hatchable.site |
| HÉCATE PET | Fuente 1.3.8; 42/42 pruebas Node | Pendiente de build y despliegue web |
| HÉCATE STUDIO | Fuente 0.4.1; 6/6 pruebas Python | Uso interno; no publicar sin auth y worker aislado |
| HÉCATE EDITORIAL | Kron v4.4; controles v6.6 | Revisión editorial pendiente |

## Reglas comerciales y de economía
- MINER es la única tienda canónica de la división.
- HEC es crédito virtual interno de MINER; no es criptomoneda, inversión ni saldo retirable.
- Las ventas en EUR, los pagos y las recompensas siguen desactivados hasta completar pruebas sandbox, entrega, reembolso, antifraude y cumplimiento.
- CARDS y PET mantienen economías y cuentas separadas de MINER.
- MINER COMMERCE es un entorno auxiliar archivado, fuera de la navegación. Su historial y pedido pendiente se conservan; no se cuenta como ingreso.

## Repositorios y fuentes
- [HÉCATE Studio / Creador APK](https://github.com/mutantfitnessja-prog/hecate-creador-apk): repositorio de prototipo local. Su README declara almacenamiento local en localStorage, sin autenticación ni sincronización cloud y sin compilación APK en navegador. No equivale a la fuente saneada Studio 0.4.1 del paquete maestro.
- [HÉCATE PET / Eca](https://github.com/mutantfitnessja-prog/Eca): índice y coordinación; mantiene las ramas de PET y CARDS separadas.
- Las fuentes de producción alojadas en Hatchable siguen siendo los proyectos activos; los prototipos Lovable no publicados no se consideran producción ni se fusionan automáticamente.

## Arquitectura y seguridad
1. Cada producto conserva su propio motor, permisos, cuentas y datos.
2. No se fusionan saldos, carteras, pedidos, inventarios ni bases de datos.
3. No se versionan archivos .env, tokens, contraseñas ni claves privadas.
4. Los ZIP originales y el historial de los repositorios se preservan.
5. EMPIRE consolida la entrada; un único origen HTTP con rutas internas /miner, /cards, /pet, /studio y /editorial requiere dominio propio, DNS/proxy y adaptación de cookies, CSP, CORS, OAuth y WebSockets.
6. Los prototipos o módulos no desplegados no se muestran como activos ni se abren mediante enlaces rotos.

## Herramientas IA, pruebas y seguridad
- [Catálogo de herramientas IA y política de integración](AI-TOOLING-SECURITY.md): criterios de evaluación de ZIP/Skills/MCP, pruebas, análisis estático, CI y controles específicos por módulo.
- [Expansión de herramientas y automatización (23-12-2026)](TOOLING-EXPANSION-2026-12-23.md): herramientas verificadas, candidatas nuevas, tutoriales y automatizaciones seguras.
- [Revisión de errores runtime (23-12-2026)](LIVE-ERROR-REVIEW-2026-12-23.md): hallazgos de MINER y la tienda auxiliar, causas probables y límites de actuación.
- [Paquete de inicio verificado de herramientas](TOOLKIT-STARTER-PACK/README.md): manifiesto de 14 herramientas candidatas, separación por módulo y validador sin dependencias externas.
- [Workflow de validación](.github/workflows/validate-toolkit.yml): comprueba el manifiesto al cambiar el paquete.
- [Auditoría de humo 2026-12-21](AUDIT-SMOKE-TESTS-2026-12-21.md): resultados no destructivos de rutas públicas, autenticación de MINER/CARDS y monitor administrativo de EMPIRE.
- [Auditoría PvP y economía de CARDS](CARD-AUDIT-PVP-ECONOMY-2026-12-21.md): hallazgos de liquidación PvP e idempotencia de sobres.
- [Revisión de idempotencia de compras CARDS (23-12-2026)](CARDS-PURCHASE-IDEMPOTENCY-REVIEW-2026-12-23.md): riesgo estático en tienda HEC/cosméticos y plan de corrección con transacciones, sin cambios productivos.
- [Diseño transaccional y matriz de pruebas CARDS (23-12-2026)](CARDS-TRANSACTION-DESIGN-AND-TEST-MATRIX-2026-12-23.md): restricciones verificadas del esquema, límites de `db.transaction`, efectos secundarios de GET y plan de pruebas aisladas.
- El catálogo diferencia herramientas candidatas de instalaciones realmente activas; no implica que servidores MCP o complementos nuevos estén conectados a ChatGPT.

## Paquete maestro
El paquete limpio vigente es HECATE_EMPIRE_MASTER_BUNDLE_2026-12-19_v3.zip, guardado en la Biblioteca de ChatGPT bajo /HÉCATE EMPIRE/. Incluye fuentes modulares y el overlay del dashboard central; no es una aplicación monolítica.
