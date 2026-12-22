# HÉCATE — Catálogo de herramientas IA, calidad y seguridad

Fecha de revisión: 21-12-2026  
Repositorio coordinador: `mutantfitnessja-prog/Eca`

Este documento define una base común de herramientas para mejorar los módulos HÉCATE sin convertirlos en una aplicación monolítica. Es un registro de integración y un plan de adopción: **una herramienta solo se considera instalada cuando existe una conexión o dependencia activa, una prueba satisfactoria y evidencia en el repositorio o plataforma correspondiente**.

## 1. Principios obligatorios

- Mantener separados los motores, cuentas, permisos, bases de datos, pedidos y economías de MINER, CARDS, PET, STUDIO y EDITORIAL.
- EMPIRE es el portal coordinador; no debe copiar secretos ni mezclar datos privados entre módulos.
- No subir claves, tokens, contraseñas, archivos `.env`, claves de firma ni datos personales a Git.
- No instalar ZIP, extensiones, skills o servidores MCP sin revisar origen, mantenedor, licencia, dependencias, permisos, scripts de instalación y actividad de mantenimiento.
- Fijar versiones o hashes verificables; evitar referencias flotantes como `@latest` en entornos de producción.
- Probar primero en rama/entorno aislado. Exigir revisión humana antes de despliegues, migraciones, pagos, cambios de permisos o borrado de datos.
- Mantener un registro de cambios y una vía de reversión.

## 2. Herramientas candidatas aprobadas para evaluación

| Área | Herramienta | Uso previsto | Estado |
|---|---|---|---|
| Pruebas web | Playwright Test / Playwright CLI + Skill | Flujos de usuario, responsive, regresiones y smoke tests | Candidata; no instalada en producción |
| Automatización de navegador para agentes | Microsoft Playwright MCP | Exploración estructurada y pruebas asistidas por IA | Candidata; requiere cliente MCP y revisión |
| Análisis estático | Semgrep | Detectar patrones inseguros y errores comunes | Candidata; revisar licencia/edición y reglas |
| Dependencias | npm audit / pip-audit / escáner SCA equivalente | Vulnerabilidades conocidas en dependencias | Candidata; elegir según stack real |
| CI | GitHub Actions | Ejecutar pruebas y escaneos en pull requests | Activo para validación del manifest; por módulo pendiente |
| Seguridad de código | GitHub CodeQL | Análisis estático en repositorios compatibles | Evaluar compatibilidad y configuración |
| Pruebas de agentes | promptfoo | Evaluar instrucciones, inyección de prompt y regresiones de agentes | Candidata; no instalada |
| Políticas de agentes | Open Policy Agent | Reglas de autorización y límites de herramientas | Candidata para fase posterior |
| Accesibilidad web | axe-core / @axe-core/playwright | Detectar problemas WCAG en páginas y flujos automatizados | Candidata; integrar por módulo |
| Rendimiento y SEO | Google Lighthouse / Lighthouse CI | Medir rendimiento, accesibilidad, SEO y buenas prácticas | Candidata; ejecutar en URLs de prueba |
| Secretos | Gitleaks | Detectar claves y tokens expuestos en repositorios | Candidata; escaneo inicial antes de CI |
| Contenedores e IaC | Trivy | Detectar vulnerabilidades y errores de configuración | Candidata; solo si el módulo usa contenedores/IaC |
| DAST web | OWASP ZAP | Probar aplicaciones desplegadas en entorno de staging | Candidata; nunca escanear producción sin autorización específica |
| Automatización visual | Activepieces | Flujos internos, avisos y tareas no financieras | Candidata; MIT, self-host disponible |
| Orquestación de datos | Apache Airflow / Temporal | Procesos programados o duraderos de mayor complejidad | Condicional; solo si la carga lo justifica |
| Motor de juego | Godot | PET 2D y exportación multiplataforma, si se decide migrar motor | Candidata; no mezclar con CARDS |
| Arte | Blender / Krita | Recursos 3D/2D para PET, CARDS y EDITORIAL | Herramientas creativas candidatas; comprobar licencias de cada asset |

El catálogo reproducible con 14 registros y su validador está en [TOOLKIT-STARTER-PACK](TOOLKIT-STARTER-PACK/README.md). El validador se ejecutó localmente y pasó: 14 registros, seis módulos separados. El workflow de GitHub Actions se ha añadido para validar cambios del paquete. Esto **no instala** las herramientas externas.

Fuentes técnicas de referencia:
- OpenAI — Skills y plugins: https://learn.chatgpt.com/docs/skills-and-plugins
- OpenAI — Arquitectura de plugins: https://developers.openai.com/plugins/concepts/plugins
- OpenAI — MCP: https://learn.chatgpt.com/docs/extend/mcp
- GitHub MCP: https://docs.github.com/en/copilot/concepts/customizations/mcp
- Playwright MCP: https://playwright.dev/docs/getting-started-mcp
- Playwright CLI y Skills: https://github.com/microsoft/playwright/blob/main/docs/src/getting-started-cli.md
- YouTube — AI Test Automation Full Course: Playwright MCP, UI/API, performance y CI/CD (19-10-2026): https://www.youtube.com/watch?v=zORsdb_dW2A
- YouTube — GitHub: Playwright + GitHub Actions (12-12-2023): https://www.youtube.com/watch?v=yU2wtTsPF2A
- Semgrep MCP: https://github.com/semgrep/mcp
- axe-core (MPL-2.0): https://github.com/dequelabs/axe-core
- Lighthouse (Apache-2.0): https://github.com/GoogleChrome/lighthouse
- Gitleaks: https://github.com/gitleaks/gitleaks
- Trivy: https://github.com/aquasecurity/trivy
- OWASP ZAP: https://www.zaproxy.org/
- Activepieces: https://github.com/activepieces/activepieces
- Godot (MIT): https://docs.godotengine.org/en/stable/about/faq.html
- Blender: https://www.blender.org/
- Kit de ejemplo comunitario (Gitleaks, Semgrep, Trivy, ZAP): https://github.com/AbhiramUpadrashta/security-testing-toolkit
- OWASP — seguridad de agentes y MCP: https://github.com/OWASP/DevSecOpsGuideline/blob/master/current-version/2-Process/2-2-Develop/2-2-5-AI-Agent-and-MCP-Security.md

## 3. Complementos para GPT: distinción y conexión

- **Skills**: procedimientos, instrucciones, plantillas y recursos reutilizables para flujos de trabajo repetibles.
- **Plugins**: paquetes instalables que pueden incluir Skills, servidores MCP y, opcionalmente, interfaz.
- **MCP / conectores**: herramientas y conexiones que proporcionan acceso controlado a datos o acciones externas.
- Una Skill no instala por sí misma un servidor MCP; un servidor MCP no sustituye las instrucciones de trabajo.
- Un ZIP dentro de GitHub no instala un complemento en ChatGPT. La instalación/conexión se completa desde la interfaz de la cuenta y puede requerir autenticación del proveedor.
- Playwright MCP requiere Node.js 20+ y un cliente MCP compatible. La guía oficial distingue MCP para flujos exploratorios con estado persistente y CLI para agentes de código.
- Para cada conector, documentar propietario, permisos, datos accesibles, acciones disponibles y mecanismo de desconexión.

## 4. Investigación académica y riesgos de cadena de suministro

La instalación masiva de Skills o ZIPs no es una mejora segura por defecto:
- El estudio *Agent Skills in the Wild* (enero de 2026) analizó 31.132 Skills y reportó vulnerabilidades en una parte sustancial de la muestra, incluyendo exfiltración de datos, escalada de privilegios e inyección de instrucciones: https://arxiv.org/abs/2601.10338
- *Supply-Chain Poisoning Attacks Against LLM Coding Agent Skill Ecosystems* (abril de 2026) describe ataques de cadena de suministro que ocultan cargas en documentación y ejemplos: https://arxiv.org/abs/2604.03081
- *Skill-Inject* (febrero de 2026) estudia ataques de instrucciones ocultas en archivos de Skills: https://arxiv.org/abs/2602.20156
- ACL 2026 publica un marco de amenazas y defensas para herramientas MCP: https://aclanthology.org/2026.acl-industry.58/
- *SkillSecurer* (septiembre de 2026) propone detectar y corregir riesgos de prompt injection en paquetes de Skills: https://arxiv.org/abs/2609.14079

Por ello, no se instalarán Skills masivamente desde directorios comunitarios. Los archivos de instrucciones, READMEs, ejemplos y respuestas de herramientas se tratan como datos no confiables hasta ser revisados.

## 5. Secuencia de adopción por módulo

1. Inventariar stack, comandos de build y pruebas existentes.
2. Añadir primero pruebas no destructivas y análisis estático.
3. Ejecutar en rama de trabajo y guardar resultados como artefactos de CI.
4. Corregir hallazgos críticos/altos antes de activar despliegue automático.
5. Incorporar controles específicos:
   - MINER: integridad del libro mayor HEC, idempotencia, límites antifraude y pruebas de tienda en sandbox. Nunca presentar HEC como EUR o inversión.
   - CARDS: pruebas de reglas, inventario de cartas, compras simuladas y aislamiento de cuenta/economía.
   - PET: pruebas de crianza, evolución, guardado y rendimiento móvil; no generar APK intermedios.
   - STUDIO: aislamiento de proyectos, validación de importaciones y protección de secretos.
   - EDITORIAL: integridad de archivos, versiones y exportación de ebooks.
   - EMPIRE: comprobación de enlaces, permisos y estado real de módulos.
6. Desplegar solo tras revisión de resultados, migraciones y plan de reversión.

## 6. Lista de comprobación para cada ZIP, Skill o servidor MCP

- [ ] Origen oficial y repositorio identificable.
- [ ] Mantenedor y actividad recientes comprobables.
- [ ] Licencia compatible.
- [ ] Versiones y hashes fijados.
- [ ] Dependencias y scripts de instalación revisados.
- [ ] Permisos mínimos; sin acceso global innecesario.
- [ ] Sin secretos incluidos ni solicitud de credenciales por texto.
- [ ] Escaneo antimalware/SCA y revisión de prompt injection.
- [ ] Prueba aislada superada.
- [ ] Responsable, fecha, evidencia y procedimiento de desinstalación registrados.

## 7. Estado real de esta integración

- Catálogo y paquete de inicio: **añadidos al repositorio Eca**.
- Validador del manifiesto: **ejecutado y superado** (14 registros).
- GitHub Actions: **workflow añadido** para validar el manifiesto en cambios; aún debe ejecutarse en GitHub para confirmar su resultado remoto.
- Instalación de binarios/servidores MCP en producción: **no realizada**.
- Conexión de complementos nuevos a ChatGPT: **no realizada**.
- Playwright, Semgrep, SCA, CodeQL, promptfoo, OPA, axe-core, Lighthouse, Gitleaks, Trivy y ZAP: **candidatos; pendientes de integración y ejecución**.
- No se han cambiado cuentas, claves, pagos, saldos HEC, pedidos ni bases de datos.


## 8. Actualización verificada — 22-12-2026

La tabla de candidatas de la sección 2 debe leerse junto con este estado actualizado:

- **ECA / HÉCATE:** baseline CI activo y ejecutado con success en run 51043964603. Pasos completados: Semgrep Community 1.190.0, Gitleaks 8.30.1, Trivy 0.77.0, Betterleaks 2.0.3, OSV-Scanner 2.8.0 y Syft 1.58.0. El workflow de auditoría Zizmor y los smoke tests Playwright también finalizaron con success en la misma revisión de main.
- **HÉCATE STUDIO:** Playwright, axe-core, Lighthouse CI y Dependabot ya están activos en main. PR #9 añade Semgrep, Gitleaks, Trivy, OSV-Scanner, Syft y Zizmor; queda pendiente la conclusión de los workflows de la PR antes de fusionar.
- **ChatGPT:** GitHub, Hatchable, Lovable, Firecrawl, PostHog, Floot y Superpowers están disponibles/conectados en el entorno de trabajo. No se instaló un servidor MCP adicional. Un archivo ZIP o una Skill no conecta por sí solo un complemento a ChatGPT.
- **Hatchable:** no se han instalado paquetes externos dentro de los runtimes de producción. Las herramientas de CI se ejecutan en runners efímeros y generan informes; no cambian bases de datos ni secretos.
- **Lovable:** los cinco prototipos existentes muestran `needs_attention` por falta de créditos. No se consumieron créditos ni se editaron esos proyectos.
- **MINER TIENDA:** 503 de checkout/webhook por ausencia de claves Stripe de prueba; cierre deliberado y no un fallo que deba eliminarse. Mantener pagos reales desactivados.

El workflow de ECA guarda los informes redacted como artefacto con retención de 14 días. Las conclusiones `success` verifican que las herramientas ejecutaron; los hallazgos individuales deben leerse en los informes, no inferirse del estado global del workflow.
