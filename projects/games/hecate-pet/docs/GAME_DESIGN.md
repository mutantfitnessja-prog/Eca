# Hécate Pet — diseño base v0.1

## Pilares
1. Exploración de un archipiélago de fantasía oscura.
2. Colección y vínculo con criaturas originales.
3. Progresión hasta nivel 100.
4. Combate únicamente jugador contra jugador (PvP).
5. Evolución condicionada por objetos concretos y puntos PvP.

## Progresión
- Niveles: 1–100.
- La experiencia desbloquea niveles, pero no concede evoluciones automáticamente.
- Cada evolución define nivel mínimo, objeto requerido y coste de puntos PvP.
- El catálogo se implementará mediante datos, no clases individuales, para escalar por encima de 500 criaturas.

## PvP competitivo
- No habrá combate PvE como sistema alternativo del producto final.
- El servidor será autoridad sobre emparejamiento, turnos, cálculo de daño, recompensas y clasificación.
- El cliente Android solo mostrará estado y enviará acciones validadas.
- Se diseñarán temporadas, protección contra desconexiones y medidas anti-trampas antes de activar partidas clasificatorias.

## Prototipo de combate local
- La Arena actual es un banco de pruebas individual con rival controlado por una política de IA determinista; no es un modo PvE definitivo ni concede puntos PvP.
- Cada guardián forma un equipo de tres criaturas distintas a partir de sus criaturas vinculadas.
- La selección mantiene siempre tres plazas ocupadas: al añadir una criatura con el equipo completo, sustituye la selección más antigua; al retirar una, se incorpora automáticamente otra disponible.
- El motor alterna turnos, valida el lado activo, aplica guardias, habilidades de un solo uso, cambios y derrota total.
- Las pruebas unitarias cubren decisiones del rival y reglas de formación. La IA local sirve únicamente para validar el motor hasta que exista el servidor PvP.

## Hito visual y jugable 30 — bloqueo de empaquetado\nNo generar APK ni AAB hasta que exista una primera versión 2D o 3D jugable en movimiento. Debe incluir cámara, entorno con profundidad, criaturas con animaciones idle/desplazamiento/ataque, respuesta a impactos, controles táctiles, efectos de habilidades y pruebas de rendimiento en Android real.\n\n## Próximas fases
1. Prototipo visual 2D/3D en movimiento: escena, cámara, locomoción y animaciones.\n2. Controles táctiles y bucle jugable de exploración/combate.\n3. Efectos de ataque, impactos y estados de victoria/derrota.\n4. Pruebas de rendimiento y jugabilidad en Android real.\n5. Completar selección de equipo, balance y validaciones del motor.
2. Modelo de criaturas, inventario, experiencia y requisitos de evolución.
3. Backend de cuentas, guardado en nube y perfiles.
4. PvP online validado en servidor con matchmaking, reconexión y clasificación.
5. Ampliar el catálogo original de forma equilibrada hacia el objetivo de más de 500 criaturas.
6. Cliente web compartiendo API y datos.
