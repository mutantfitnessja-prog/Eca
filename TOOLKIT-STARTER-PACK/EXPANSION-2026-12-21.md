# HÉCATE EMPIRE — expansión del kit de herramientas
Fecha de evaluación: 2026-12-21  
Estado: catálogo revisado; integración propuesta en rama; no equivale a instalación en producción.

## Política de incorporación
- No ejecutar ZIP/APK desconocidos ni scripts remotos con `curl | sh`.
- Descargar únicamente desde el repositorio o web oficial del proyecto.
- Verificar firma/checksum, versión, licencia, dependencias, permisos y actividad antes de instalar.
- Fijar versiones y guardar SBOM/licencias; probar primero en CI o sandbox.
- Ningún agente puede acceder a secretos, wallets, pagos ni producción sin aprobación explícita por acción.
- Mantener separados los datos, inventarios, usuarios y economías de MINER, CARDS y PET.
- No generar APK intermedios de HÉCATE PET. El APK queda reservado a una compilación final autorizada.

## Herramientas recomendadas por área

### Seguridad y cadena de suministro
| Herramienta | Uso propuesto | Licencia / nota |
|---|---|---|
| zizmor | Auditar workflows GitHub Actions: inyección, permisos y referencias sin fijar | Open source; evaluar reglas y versión |
| pinact | Fijar y verificar acciones a SHA completos | Open source; usar en rama y revisar diffs |
| OpenSSF Scorecard | Puntuar prácticas de seguridad de repositorios | Open source |
| Gitleaks | Detectar secretos expuestos | MIT |
| Trivy | Dependencias, imágenes e IaC | Apache-2.0; usar versiones verificadas |
| Semgrep CE | Análisis estático | Revisar términos de la edición y reglas |
| OWASP ZAP | Pruebas dinámicas DAST | Apache-2.0; exclusivamente staging propio |
| Dependency-Track | Inventario/SBOM y riesgo de componentes | Apache-2.0 |
| Renovate o Dependabot | Actualizaciones controladas de dependencias | Revisar PR; no auto-fusionar cambios mayores |

Referencias: https://docs.github.com/en/actions/reference/security/secure-use  
https://docs.github.com/en/actions/concepts/security/workflow-dependency-lockfiles  
https://docs.zizmor.sh/audits/  
https://scorecard.dev/  
https://owasp.github.io/DevSecOpsGuideline/

### Pruebas web, calidad y accesibilidad
| Herramienta | Uso propuesto | Licencia / nota |
|---|---|---|
| Playwright | Pruebas UI, API y regresión en Chromium/Firefox/WebKit | Apache-2.0 |
| axe-core | Comprobaciones automáticas de accesibilidad | MPL-2.0 |
| Lighthouse CI | Rendimiento, accesibilidad, SEO y presupuestos | Apache-2.0 |
| Vitest | Pruebas unitarias JavaScript/TypeScript | MIT |
| pytest | Pruebas Python y API | MIT |

### Automatización e IA
| Herramienta | Uso propuesto | Licencia / nota |
|---|---|---|
| Activepieces | Automatizaciones visuales y conectores | MIT; primera opción para evaluar |
| n8n | Flujos e integraciones de IA | Source-available/fair-code; NO clasificar como OSI open source |
| Temporal | Procesos duraderos y reintentos fiables | MIT; evaluar complejidad operativa |
| Apache Airflow | Pipelines programados de datos | Apache-2.0; no usar para automatización simple |
| FastMCP | Crear servidores MCP propios para exponer herramientas a agentes | Revisar versión/licencia |
| OpenAI Agents SDK | Orquestación de agentes y herramientas | Revisar docs y términos vigentes |

Los servidores MCP deben usar mínimo privilegio, credenciales fuera de URLs, allowlists y confirmación humana para acciones sensibles. No importar skills ni servidores MCP de terceros sin revisar su código.

Referencias: https://github.com/PrefectHQ/fastmcp  
https://github.com/openai/openai-agents-python  
https://github.com/activepieces/activepieces  
https://github.com/n8n-io/n8n

### Juegos, diseño y contenidos
| Herramienta | Destino HÉCATE | Licencia / nota |
|---|---|---|
| Godot | PET 2D; prototipos y herramientas de juego | MIT |
| GDevelop | Prototipos 2D y exportación | Revisar licencia y condiciones de exportación actuales |
| Krita | Ilustración de cartas y cubiertas | GPL |
| Blender | Recursos 3D y renders promocionales; no introducir 3D jugable en CARDS | GPL |
| Kenney assets | Prototipos y placeholders | Verificar licencia de cada paquete; conservar atribución cuando aplique |

CARDS permanece juego de cartas 2D. PET sigue como producto independiente de crianza. No incorporar assets de terceros sin revisar licencia comercial.

### Android y publicación
- Mantener pruebas unitarias/backend y validadores de catálogo en CI.
- Usar Android SDK/Gradle con versiones fijadas y caché segura.
- Añadir análisis de manifiestos, permisos, dependencias y firma de APK en el pipeline de lanzamiento.
- No publicar ni firmar artefactos de producción desde PRs no confiables.

## Aplicación por división
- EMPIRE: dashboard de salud, enlaces, permisos y estado de cada proyecto.
- MINER: ledger inmutable, idempotencia, reconciliación y sandbox de contratos; HEC se mantiene como crédito virtual interno.
- CARDS: pruebas de reglas PvP, inventario, packs y transacciones idempotentes; economía separada.
- PET: pruebas de guardado, crianza, evoluciones, rendimiento móvil; sin APK intermedio.
- STUDIO: sandbox de importación ZIP, validación de rutas, límites de tamaño, antivirus y protección contra path traversal/zip bombs.
- EDITORIAL: conservar originales, versionar manuscritos, validar EPUB y comprobar derechos de assets.

## Próxima secuencia de integración
1. Ejecutar zizmor y Scorecard sobre el repositorio coordinador.
2. Añadir comprobaciones de accesibilidad axe-core y Lighthouse CI a los frontends.
3. Preparar un flujo Activepieces en entorno de prueba, sin secretos de producción.
4. Generar SBOM y evaluación de dependencias; estudiar Dependency-Track.
5. Crear importador ZIP seguro para STUDIO con pruebas de archivos maliciosos.
6. Aplicar los mismos controles a cada repositorio real una vez accesible.

## Recursos de formación
- GitHub Actions para principiantes (canal oficial GitHub): https://www.youtube.com/watch?v=BQrohJ3PT7I
- n8n self-hosting y asistente IA (canal oficial n8n): https://www.youtube.com/watch?v=t5RBVTby9EU
- OWASP Web Security Testing Guide: https://owasp.org/www-project-web-security-testing-guide/
- OWASP DevSecOps Guideline: https://owasp.github.io/DevSecOpsGuideline/

## Límites de esta entrega
Este documento registra herramientas y una ruta de integración. No afirma que los programas estén instalados, que se hayan descargado ZIPs, que las pruebas se hayan ejecutado ni que los proyectos alojados fuera de este repositorio hayan sido modificados. Cada instalación requiere entorno y repositorio destino disponibles.
