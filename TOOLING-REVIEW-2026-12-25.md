# HÉCATE — revisión ampliada de herramientas y complementos
Fecha: 25-12-2026
Rama: `tooling-review-2026-12-25`
Base: `01cf0ff33d8d0de5cf685706be54c5b84e80f7f6`

## Resumen ejecutivo
Esta revisión amplía el catálogo existente sin instalar software no verificado ni cambiar runtimes. La integración vigente ya incluye CI efímero para Playwright, axe-core, Lighthouse CI, Semgrep, Gitleaks, Trivy, OSV-Scanner, Syft, Zizmor y otras comprobaciones registradas. La siguiente mejora no es duplicar esos escáneres: es consolidar conectores, pruebas, trazabilidad y permisos por módulo.

## Hallazgos nuevos de investigación
1. **Flowise: excluir de nuevas instalaciones.** El repositorio oficial está archivado desde el 13-08-2026 y el anuncio del mantenedor fija el fin de operaciones. El código histórico puede servir para estudiar o mantener una instalación antigua, pero no es una base recomendada para un nuevo sistema de agentes.
   - https://github.com/FlowiseAI/Flowise
   - https://github.com/FlowiseAI/Flowise/discussions/6727
2. **MCPHub: candidato para laboratorio, no instalar en producción todavía.** Su repositorio declara licencia Apache-2.0 y describe un gateway MCP autoalojado con rutas, credenciales acotadas, autenticación, visibilidad por usuario, logs y health monitoring. Antes de usarlo con HÉCATE deben revisarse releases, SBOM, imágenes, autenticación, aislamiento y exposición de red; nunca conectarlo con credenciales productivas en la primera prueba.
   - https://github.com/samanhappy/mcphub
3. **Activepieces: candidato para automatizaciones internas.** El núcleo es MIT, pero las carpetas/funciones Enterprise y Cloud usan licencia comercial. Es una opción de laboratorio para avisos, comprobaciones y tareas sin pagos; revisar los límites exactos de la edición elegida antes de desplegar.
   - https://github.com/activepieces/activepieces
   - https://github.com/activepieces/activepieces/blob/main/docs/about/license.mdx
4. **Complementos de ChatGPT:** el directorio de Plugins es el punto para descubrir paquetes; pueden incluir Skills, apps y plantillas. La disponibilidad depende del plan, región y permisos del espacio de trabajo; la conexión puede requerir autenticación del proveedor. Un ZIP de GitHub no instala ni conecta por sí mismo una app a ChatGPT.
   - https://chatgpt.com/plugins
   - https://help.openai.com/en/articles/20001256-plugins-in-chatgpt
   - https://learn.chatgpt.com/docs/extend/mcp

## Decisiones para HÉCATE
- No adoptar Flowise para nuevas implementaciones por estar archivado.
- Mantener Activepieces como candidato de automatización interna, sin conectar pagos, wallets ni datos de clientes.
- Evaluar MCPHub únicamente en entorno aislado, con datos ficticios y credenciales de mínimo privilegio.
- Mantener el inventario existente de seguridad/QA y evitar duplicar Playwright, axe-core, Lighthouse, Semgrep, Gitleaks, Trivy, OSV-Scanner, Syft, Zizmor y Dependabot.
- No importar ni ejecutar paquetes comunitarios de Skills/MCP en bloque. Revisar origen, mantenedor, licencia, hashes, dependencias, scripts, permisos, prompt injection y procedimiento de desinstalación.
- Las mejoras compartidas se documentan como patrones, pero cada módulo mantiene su runtime, base de datos, cuentas, secretos y economía.

## Automatizaciones seguras a priorizar
1. Informe diario de fallos de CI por repositorio, sin leer secretos.
2. Comprobación de enlaces y disponibilidad pública de páginas autorizadas.
3. Revisión semanal de Dependabot/CVE/SBOM con resultados por módulo.
4. Pruebas Playwright y accesibilidad en staging.
5. Validación EPUBCheck en una copia de exportación, preservando originales.
6. Resumen de tareas y bloqueos sin publicar ni modificar datos comerciales.

## Fuera de alcance automático
No instalar APK/ZIP sin revisión; no desplegar en producción; no activar pagos; no cambiar precios, pedidos, HEC, recompensas, cuentas, permisos o secretos; no publicar; no hacer migraciones ni fusionar repositorios divergentes sin pruebas y revisión.

## Estado
- Investigación web y revisión documental completadas.
- Este archivo es una mejora documental en una rama separada.
- No se han instalado binarios, APK, servidores MCP ni aplicaciones externas.
- No se han alterado bases de datos, pagos, secretos, permisos, saldos ni despliegues.
- Próximo paso: revisar el PR y ejecutar el workflow de validación documental antes de integrar a main.
