# HÉCATE CARDS — auditoría de integración y plan de producción
Fecha de revisión: 2026-12-22

## Alcance y fuentes
Revisión de la PR #14, rama `hecate-cards/production-foundation`, comparación con `main`, README, ROADMAP, documentación del servidor y workflow de validación. Esta nota registra evidencia consultada; no afirma que el producto esté desplegado.

## Estado comprobado
- PR #14: abierta, en borrador, marcada por GitHub como mergeable.
- Rama revisada: `hecate-cards/production-foundation`.
- Último commit observado durante esta revisión: `3b0552474df772c77caeae9a99d072330408e63d`.
- Comparación reportada por GitHub: 58 commits por delante y 33 por detrás de `main`; estado `diverged`.
- Workflow HÉCATE CARDS asociado al commit: completado con conclusión `success` el 2026-12-10. El workflow valida catálogo semilla, tests Python y sintaxis JSON. No equivale a una prueba de despliegue.
- Catálogo fundador observado: cinco cartas semilla, no 120.
- Backend documentado: FastAPI, motor determinista, persistencia SQLAlchemy y primitivas de seguridad. Las pruebas de persistencia usan SQLite; no prueban concurrencia real PostgreSQL.
- No se acredita cliente Godot terminado, PvP WebSocket operativo, registro completo, pagos, panel de administración ni despliegue público.

## Riesgo prioritario: ramas divergentes
No fusionar PR #14 ni hacer rebase/force-push automático. Primero:
1. Obtener la lista completa de commits exclusivos de ambas ramas.
2. Generar y revisar el diff actualizado contra la punta actual de `main`.
3. Resolver conflictos en una rama de integración nueva, preservando el historial y sin borrar cambios.
4. Ejecutar el workflow completo y pruebas adicionales después de la reconciliación.
5. Solicitar revisión humana del diff final antes de fusionar.

## Hallazgos y acciones
### P0 — Integración segura
- Confirmar punta actual de `main` y de la rama de producción.
- Analizar los 33 commits de divergencia y posibles cambios solapados.
- Mantener PR #14 como borrador hasta completar revisión.

### P1 — Calidad del producto
- Ampliar el catálogo desde cinco semillas hacia el set fundador de 120, con IDs únicos, validación de esquema, balance y procedencia/licencia de cada ilustración.
- Completar reglas pendientes: cementerio, renacimiento, sacrificio, fatiga, empate, desconexión y cierre de partida.
- Añadir simulaciones deterministas de partidas completas y pruebas de balance.

### P1 — Cliente jugable
- Construir cliente 2D con menú, colección, filtros, constructor de mazos de 30 cartas, tablero y controles táctiles.
- Mantener identidad visual obsidiana/violeta/oro y separación total de HÉCATE PET.

### P1 — Backend de producción
- Implementar registro, verificación de correo, recuperación y persistencia/rotación de refresh tokens.
- Probar migraciones, bloqueos de fila, concurrencia, idempotencia y recuperación sobre PostgreSQL real.
- Añadir límites de tasa, observabilidad, backups y restauración probada.

### P2 — PvP, economía y lanzamiento
- Implementar WSS, matchmaking, reconexión, rating y moderación.
- Crear libro contable inmutable y transacciones atómicas para recompensas y compras.
- Integrar pagos solo tras decidir canales y cumplir políticas de Google Play para bienes digitales.
- Completar privacidad, términos, soporte, beta y exportaciones reproducibles web/Android.

## Regla de aceptación
Ningún hito se marca como terminado por documentación o por un workflow antiguo. Debe existir código integrado, pruebas ejecutadas sobre el commit candidato y evidencia revisada. No almacenar secretos en Git.

## Separación de proyectos
HÉCATE CARDS conserva código, datos, marca, economía y ciclo de versiones propios. No incorporar recursos, criaturas, progresión ni economía de HÉCATE PET o HÉCATE MINER.
