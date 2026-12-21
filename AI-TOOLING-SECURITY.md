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
| Pruebas web | Playwright Test / Playwright CLI + Skill | Flujos de usuario, responsive, regresiones y smoke tests; CLI + Skill es preferible para agentes de código que necesitan menor sobrecarga | Candidata; no instalada en producción |
| Automatización de navegador para agentes | Microsoft Playwright MCP | Exploración estructurada y pruebas asistidas por IA con estado persistente | Candidata; requiere cliente MCP y revisión |
| Análisis estático | Semgrep | Detectar patrones inseguros y errores comunes | Candidata; requiere ejecución sobre cada fuente |
| Dependencias | npm audit / pip-audit / escáner SCA equivalente | Vulnerabilidades conocidas en dependencias | Candidata; elegir según stack real |
| CI | GitHub Actions | Ejecutar pruebas y escaneos en pull requests | Disponible en GitHub; workflow por módulo pendiente |
| Seguridad de código | GitHub CodeQL | Análisis estático en repositorios compatibles | Evaluar compatibilidad y configuración |
| Pruebas de agentes | promptfoo | Evaluar instrucciones, inyección de prompt y regresiones de agentes | Candidata; no instalada |
| Políticas de agentes | Open Policy Agent | Reglas de autorización y límites de herramientas | Candidata para fase posterior |
| Accesibilidad web | axe-core / @axe-core/playwright | Detectar problemas WCAG en páginas y flujos automatizados | Candidata; integrar por módulo |
| Rendimiento y SEO | Google Lighthouse / Lighthouse CI | Medir rendimiento, accesibilidad, SEO y buenas prácticas; detectar regresiones | Candidata; ejecutar en URLs de prueba |
| Secretos | Gitleaks | Detectar claves y tokens expuestos en repositorios | Candidata; escaneo inicial antes de CI |
| Contenedores e IaC | Trivy | Detectar vulnerabilidades y errores de configuración | Candidata; solo si el módulo usa contenedores/IaC |
| DAST web | OWASP ZAP | Probar aplicaciones desplegadas en entorno de staging | Candidata; nunca escanear producción sin autorización específica |

Fuentes técnicas de referencia:
- OpenAI Skills: https://developers.openai.com/plugins/concepts/skills
- GitHub MCP: https://docs.github.com/en/copilot/concepts/customizations/mcp
- Playwright MCP: https://github.com/microsoft/playwright-mcp
- Playwright CLI y Skills: https://github.com/microsoft/playwright/blob/main/docs/src/getting-started-cli.md
- Tutorial Microsoft Developer (YouTube): https://www.youtube.com/watch?v=XhVJWYAH3o0
- Curso Microsoft Developer (YouTube): https://www.youtube.com/watch?v=CFFcWs2FRBo
- Semgrep MCP: https://github.com/semgrep/mcp
- axe-core (MPL-2.0): https://github.com/dequelabs/axe-core
- Lighthouse (Apache-2.0): https://github.com/GoogleChrome/lighthouse
- Gitleaks: https://github.com/gitleaks/gitleaks
- Trivy: https://github.com/aquasecurity/trivy
- OWASP ZAP: https://www.zaproxy.org/
- Kit de ejemplo combinado (Gitleaks, Semgrep, Trivy, ZAP): https://github.com/AbhiramUpadrashta/security-testing-toolkit
- OWASP — seguridad de agentes y MCP: https://github.com/OWASP/DevSecOpsGuideline/blob/master/current-version/2-Process/2-2-Develop/2-2-5-AI-Agent-and-MCP-Security.md

## 3. Complementos para GPT: distinción y conexión

- **Skills**: procedimientos, instrucciones, plantillas y recursos reutilizables que enseñan cómo ejecutar un flujo de trabajo.
- **MCP / conectores**: herramientas y conexiones que proporcionan acceso controlado a datos o acciones externas.
- Una Skill no instala por sí misma un servidor MCP; un servidor MCP no sustituye las instrucciones de trabajo.
- Las conexiones de ChatGPT requieren autorización explícita desde la interfaz de la cuenta. Un archivo ZIP dentro de GitHub no instala un complemento en ChatGPT.
- Para cada conector, documentar propietario, permisos, datos accesibles, acciones disponibles y mecanismo de desconexión.

## 4. Secuencia de adopción por módulo

1. Inventariar stack, comandos de build y pruebas existentes.
2. Añadir primero pruebas no destructivas y análisis estático.
3. Ejecutar en rama de trabajo y guardar resultados como artefactos de CI.
4. Corregir hallazgos críticos/altos antes de activar despliegue automático.
5. Incorporar controles específicos de módulo:
   - MINER: integridad del libro mayor HEC, idempotencia, límites antifraude y pruebas de tienda en sandbox. Nunca presentar HEC como EUR o inversión.
   - CARDS: pruebas de reglas, inventario de cartas, compras simuladas y aislamiento de cuenta/economía.
   - PET: pruebas de crianza, evolución, guardado y rendimiento móvil; no generar APK intermedios.
   - STUDIO: aislamiento de proyectos, validación de importaciones y protección de secretos.
   - EDITORIAL: integridad de archivos, versiones y exportación de ebooks.
   - EMPIRE: comprobación de enlaces, permisos y estado real de módulos.
6. Desplegar solo tras revisión de resultados, migraciones y plan de reversión.

## 5. Lista de comprobación para cada ZIP, Skill o servidor MCP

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

## 6. Evaluación adicional de ZIP y kits de herramientas

Se ha localizado un kit comunitario que combina Gitleaks, Semgrep, Trivy y OWASP ZAP en un informe. Se registra como referencia para inspección, no como paquete aprobado ni instalado: antes de ejecutar sus scripts hay que revisar cada archivo, versiones, licencias, acciones externas y permisos. Es preferible reproducir únicamente los componentes necesarios con versiones fijadas que ejecutar un ZIP desconocido.

La investigación académica de SkillSecurer (arXiv:2609.14079, septiembre de 2026) estudia inyecciones de prompt en paquetes de Agent Skills y reporta vulnerabilidades latentes en una parte de las Skills analizadas. Por ello, no se instalarán Skills masivamente desde directorios comunitarios sin auditoría.

## 7. Estado real de esta integración

- Registro de herramientas y criterios: documentado en este archivo.
- Instalación de binarios/servidores MCP en producción: **no realizada**.
- Conexión de complementos nuevos a la cuenta ChatGPT: **no realizada**.
- Playwright, Semgrep, SCA, CodeQL, promptfoo, OPA, axe-core, Lighthouse, Gitleaks, Trivy y ZAP: **candidatos; pendientes de integración y ejecución**.
- No se han cambiado cuentas, claves, pagos, saldos HEC, pedidos ni bases de datos.
