# HÉCATE — expansión de herramientas y automatización
Fecha: 23-12-2026
Rama: `tooling-expansion-2026-12-23`

## Resultado de investigación
Se priorizan herramientas mantenidas, con licencia visible y utilidad demostrable. No se recomienda descargar ZIP/APK de agregadores ni ejecutar instaladores remotos sin verificar firma/hash, licencia, permisos y contenido.

## Integraciones ya verificadas
- ECA CI: Semgrep Community 1.190.0, Gitleaks 8.30.1, Trivy 0.77.0, Betterleaks 2.0.3, OSV-Scanner 2.8.0, Syft 1.58.0; workflow de baseline ejecutado correctamente en runners efímeros. El éxito del workflow no equivale a cero hallazgos: se deben revisar los artefactos.
- HÉCATE Studio CI: Playwright Test, axe-core, Lighthouse CI y Dependabot configurados y ejecutados en CI; no se instalan en el móvil ni en Hatchable runtime.
- CARDS: Phaser 4.3.0 incorporado al laboratorio aislado 2D; mantenerlo desconectado de partidas, inventario, economía y backend hasta superar regresión.
- ChatGPT: GitHub, Hatchable, Lovable, Firecrawl, PostHog, Floot y Superpowers están disponibles/conectados según el registro de integración. No se añade otro MCP automáticamente: los servidores MCP externos requieren revisión de permisos y conexión explícita.

## Nuevas recomendaciones por módulo
| Módulo | Herramienta | Uso | Estado |
|---|---|---|---|
| CARDS | Phaser 4.3.0 | Laboratorio 2D, animación y efectos de cartas | Ya integrado en laboratorio; no sustituir el motor del juego sin pruebas |
| EDITORIAL | EPUBCheck 5.4.0 | Validación EPUB 2/3 | Candidata; no instalada |
| PET | Godot 4.8 Android Editor | Prototipos 2D y exportación Android | Candidata; editor Android en etapa experimental |
| EMPIRE / interno | Activepieces | Automatizaciones no financieras, avisos y tareas | Candidata; MIT; no desplegar hasta decidir hosting, secretos y backups |
| QA de navegador | Playwright MCP | Automatización de navegador asistida por agente | Candidata; requiere Node.js 20+ y cliente MCP; fijar versión, no usar `@latest` en producción |

## Automatizaciones recomendadas, sin permisos financieros
1. Notificación de fallos de GitHub Actions y resumen semanal de errores.
2. Comprobación diaria de enlaces y estado HTTP de los módulos.
3. Revisión semanal de Dependabot, CVE y artefactos SBOM.
4. Validación de EPUB antes de exportar o publicar.
5. QA de interfaz desktop/móvil en staging.
6. Resumen de incidencias por módulo, sin copiar datos privados entre proyectos.

No automatizar cobros, reembolsos, entrega de HEC, recompensas de afiliados, publicación, migraciones o cambios de permisos sin pruebas y aprobación específica.

## Fuentes oficiales y aprendizaje
- Playwright MCP: https://playwright.dev/mcp/installation
- GitHub MCP: https://docs.github.com/en/copilot/concepts/customizations/mcp
- Semgrep: https://github.com/semgrep/semgrep
- Trivy: https://www.trivy.dev/docs/latest/getting-started/
- Phaser 4: https://phaser.io/download
- Godot Android: https://godotengine.org/download/android/
- Godot export Android: https://docs.godotengine.org/en/stable/tutorials/export/exporting_for_android.html
- EPUBCheck (W3C): https://github.com/w3c/epubcheck
- Activepieces: https://github.com/activepieces/activepieces
- YouTube — GitHub: Playwright + GitHub Actions: https://www.youtube.com/watch?v=yU2wtTsPF2A
- YouTube — Godot Android setup: https://www.youtube.com/watch?v=Gj-BANZkLeg
- Comunidad Reddit — comparación n8n / Activepieces / Kestra: https://www.reddit.com/r/automation/comments/1u851vz/n8n_vs_activepieces_vs_kestra_i_tested_the_top_3/

## Decisiones de arquitectura
- No fusionar repositorios, cuentas, bases de datos, carteras, inventarios, claves ni economías.
- MINER mantiene HEC como crédito virtual interno; pagos y recompensas continúan cerrados hasta completar pruebas sandbox.
- CARDS sigue siendo 2D; PET permanece independiente y puede evaluar Godot.
- Herramientas de CI corren en runners efímeros; no son instalaciones en Android ni en producción.
- ZIPs de código no son instaladores universales. Cada paquete requiere revisión y prueba aislada.

## Estado de esta rama
Esta actualización modifica únicamente inventario documental y reglas del validador del manifiesto. No cambia runtime, bases de datos, permisos, pagos, claves ni despliegues.
