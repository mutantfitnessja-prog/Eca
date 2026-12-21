# HÉCATE — Starter Pack de herramientas verificables

Este paquete es una **base de evaluación e integración**, no un instalador automático. No contiene binarios ni ejecuta código de terceros. Está diseñado para que cada módulo adopte herramientas solo después de comprobar el stack real, la licencia, la versión, el hash y los resultados de pruebas.

## Herramientas recomendadas por función

| Función | Proyecto | Licencia / nota | Integración |
|---|---|---|---|
| Playwright Test + CLI | EMPIRE, MINER, CARDS, PET, STUDIO | Apache-2.0; automatización UI/API | Añadir como dependencia de desarrollo por módulo y ejecutar en staging |
| Playwright MCP | ChatGPT/Codex y QA | Servidor MCP oficial; requiere Node.js 20+ y cliente MCP | Conectar solo desde el cliente autorizado; fijar versión |
| axe-core | Todos los módulos web | MPL-2.0 | Auditoría automatizada de accesibilidad más revisión manual |
| Lighthouse CI | EMPIRE, MINER, páginas comerciales | Apache-2.0 | Métricas de rendimiento, accesibilidad y SEO |
| Gitleaks | Repositorios | MIT | Escaneo de secretos en commits y CI |
| Trivy | Contenedores, dependencias e IaC | Apache-2.0 | Solo si el proyecto realmente usa esos artefactos |
| Semgrep CE | Código fuente | Verificar licencia/edición y reglas antes de adopción | Análisis estático en rama aislada |
| OWASP ZAP | Staging | Apache-2.0 | DAST con alcance limitado; nunca contra producción sin autorización |
| Activepieces | Automatización empresarial | MIT; self-host | Evaluar para tareas y avisos; no conectarlo a pagos inicialmente |
| Apache Airflow / Temporal | Procesos programados complejos | Apache-2.0 / MIT | Solo si la carga justifica operar un orquestador |
| Godot | PET (si se decide motor nativo) | MIT | Candidato para juego 2D; no convertir PET en CARDS |
| Blender / Krita | CARDS, PET, EDITORIAL | GPL; comprobar licencias de assets | Herramientas de creación visual; no son dependencias runtime |

## Arquitectura común sin fusionar datos

- EMPIRE: índice y estado de módulos.
- Cada módulo mantiene autenticación, permisos, DB, economía y despliegue separados.
- MINER: HEC sigue siendo crédito virtual interno; no se convierte en euros ni inversión.
- CARDS y PET: no comparten inventarios, progreso ni monedas.
- STUDIO: no debe ejecutar código arbitrario en el servidor principal; usar sandbox/worker.
- EDITORIAL: conservar originales, versiones, licencias y exportaciones.

## Puesta en marcha segura

1. Ejecutar `python3 scripts/validate_manifest.py`.
2. Revisar la licencia y versión de cada herramienta en su fuente oficial.
3. Probar primero en rama/entorno desechable.
4. Guardar logs y resultados, sin credenciales ni datos personales.
5. Fijar dependencias y GitHub Actions a SHA completo.
6. Promover a staging solo si pasan pruebas; producción requiere revisión de migraciones y rollback.

## Lo que este ZIP no hace

No instala binarios, no conecta complementos a ChatGPT, no despliega módulos, no cambia bases de datos y no habilita ventas. Es una caja de herramientas de arranque auditable.
