# HÉCATE CARDS — hoja de ruta de producción

## Gate 0 — Base documental
- [x] Identidad y separación de HÉCATE PET.
- [x] Cinco facciones y reglas iniciales documentadas.
- [x] Contrato JSON Schema de carta.
- [x] Esquema inicial de cuentas y economía.
- [ ] Revisar dependencias y migraciones con el modelo real de jugadores.

## Gate 1 — Catálogo y reglas
- [ ] Importar el catálogo fundador completo.
- [ ] Detectar IDs y nombres duplicados.
- [ ] Validar facciones, rarezas, costes, estadísticas y efectos.
- [ ] Aprobar ilustraciones y registrar licencia/procedencia.
- [ ] Congelar versión del set fundador.

## Gate 2 — Motor local
- [x] Primer motor determinista único para despliegue, ataques, turnos y concesión.
- [x] Validación de turno, energía, objetivo, mano y espacio para el primer corte jugable.
- [x] Efectos de daño, curación, escudo, sangrado y transformación con resolución determinista.
- [x] Transformación conserva daño recibido, escudo y estados existentes.
- [ ] Cementerio completo, renacimiento y sacrificio.
- [ ] Fatiga, empate, desconexión y final de partida.
- [x] Pruebas unitarias de motor y catálogo ejecutadas en GitHub Actions.
- [ ] Simulaciones de balance y pruebas de partidas completas.

## Gate 3 — Cliente
- [ ] Menú principal.
- [ ] Colección y filtros.
- [ ] Constructor con validación de 30 cartas.
- [ ] Campo de batalla y animaciones ligeras.
- [ ] Accesibilidad, escalado y controles táctiles.

## Gate 4 — Cuentas y persistencia
- [ ] Registro, verificación y recuperación.
- [x] Servicio de hash Argon2id, access JWT breve y refresh tokens opacos con hash.
- [ ] Persistencia y rotación de refresh tokens, verificación de correo y recuperación.
- [ ] Roles y auditoría conectados al servicio de cuentas.
- [ ] Colección sincronizada y copias de seguridad.

## Gate 5 — PvP y administración
- [x] Primera frontera HTTP de acciones con identidad derivada del Bearer token.
- [x] Pruebas API de suplantación, turno incorrecto, idempotencia y vistas públicas.
- [x] Repositorio SQLAlchemy con transacción, bloqueo de fila y registro idempotente de acciones.
- [ ] Validación de concurrencia y recuperación contra PostgreSQL real.
- [ ] WSS, autenticación de producción, rate limits y reconexión.
- [ ] Reconexión, matchmaking y rating.
- [ ] Panel administrativo con permisos de servidor.
- [ ] Historial y herramientas de moderación.

## Gate 6 — Economía y pagos
- [ ] Ledger inmutable y transacciones atómicas.
- [ ] Misiones, sobres y temporadas.
- [ ] Probabilidades visibles donde corresponda.
- [ ] Shopify solo para productos web permitidos.
- [ ] Google Play Billing para bienes digitales in-app salvo excepción autorizada.
- [ ] Reembolsos, revocaciones y conciliación.

## Gate 7 — Lanzamiento
- [ ] Pruebas de seguridad y privacidad.
- [ ] Beta cerrada y telemetría mínima.
- [ ] Política de privacidad, condiciones y soporte.
- [ ] Exportaciones web y Android reproducibles.
- [ ] Restauración de backups probada.
- [ ] Revisión de requisitos de tienda y publicación.

## Regla de salida
Un gate solo se marca como completado cuando el código está integrado, las pruebas se han ejecutado y los resultados se han revisado. La documentación por sí sola no acredita una función operativa.
