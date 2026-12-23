# HÉCATE — resultado del baseline de seguridad
Fecha: 23-12-2026
Commit analizado: `26a48dc036cbf58933b499a1003d59116aebb8d3`
Workflow: `HECATE tooling security baseline` #71
Artifact: `hecate-security-baseline-51321127805`

## Resultado del pipeline
Todos los pasos terminaron correctamente:
- Semgrep Community 1.190.0: 0 resultados, 0 errores.
- Gitleaks: 0 hallazgos.
- Trivy filesystem 0.77.0: 0 vulnerabilidades, 0 misconfiguraciones y 0 secretos en el resultado de dependencias Python escaneado.
- Betterleaks 2.0.3: 19 alertas de baja confianza, todas con valor literal `REDACTED`; 17 en pruebas de API PvP de PET, una en pruebas de política del gateway y una en pruebas de seguridad de CARDS. Se clasifican como probables falsos positivos de fixtures de prueba, no como credenciales confirmadas. No se imprimen valores sensibles.
- OSV-Scanner 2.8.0: 0 resultados.
- Syft 1.58.0: generó inventario SPDX 2.3.

## Interpretación y límites
- El baseline no encontró secretos confirmados ni vulnerabilidades en los resultados reportados.
- Las 19 alertas Betterleaks deben conservarse visibles hasta revisar los fixtures y, si procede, añadir supresiones específicas documentadas. No se debe desactivar la regla global.
- El SBOM enumera componentes; por sí solo no certifica que todo el software esté libre de vulnerabilidades.
- El escaneo cubre el árbol del repositorio y las dependencias detectadas por los scanners; no sustituye pruebas dinámicas, revisión de configuración de Hatchable, pentest ni auditoría de producción.
- No se cambiaron claves, fixtures, dependencias, configuración ni despliegues como parte de esta revisión.

## Siguiente acción segura
Revisar los fixtures señalados y decidir si se mantienen como valores ficticios explícitamente redactados o si se sustituyen por constantes de prueba inequívocas. Repetir el baseline después de cualquier cambio.
