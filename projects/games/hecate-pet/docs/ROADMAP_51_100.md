# HÉCATE PET — siguientes 50 bloques (51–100)

Este segundo paquete amplía el plan inicial. Son objetivos de implementación; solo se marcan como aplicados los cambios ya presentes en la rama.

## Bloques 51–60 — colección y guardado
51. Guardado táctico versionado con colección, mazo, recibos, historial y maestría.
52. Migración automática a la versión de esquema vigente.
53. Catálogo de cartas poseídas separado del catálogo global.
54. Desbloqueo idempotente de cartas.
55. Validación del mazo activo contra propiedad real.
56. Limpieza de IDs desconocidos y duplicados heredados.
57. Historial de partidas acotado y sin registros repetidos.
58. Recibos locales de recompensa por identificador único de partida.
59. Protección contra doble reclamación de XP y monedas.
60. Pruebas de migración, propiedad, mazo e idempotencia.

## Bloques 61–70 — criaturas y maestría
61. Registro de uso de criaturas en combate.
62. Maestría individual con experiencia y nivel.
63. Límites de maestría y datos inválidos.
64. Bonificaciones cosméticas por hitos de maestría.
65. Pantalla de perfil de criatura con estadísticas.
66. Registro de evolución y forma anterior.
67. Requisitos de evolución centralizados.
68. Historial de materiales consumidos.
69. Misiones de entrenamiento por afinidad.
70. Pruebas de progresión y migración de criaturas.

## Bloques 71–80 — economía y contenido
71. Catálogo de recompensas separado por rareza.
72. Tablas de botín deterministas para pruebas.
73. Misiones diarias locales con fecha y zona horaria controladas.
74. Misiones semanales y rachas sin pérdida accidental.
75. Límites diarios de recompensas blandas.
76. Tienda de prueba sin pagos reales.
77. Precios y costes centralizados y versionados.
78. Confirmación antes de gastar moneda.
79. Registro de transacciones locales.
80. Pruebas de economía, límites y repetición de recompensas.

## Bloques 81–90 — calidad de juego
81. Tutorial interactivo de primera batalla.
82. Consejos contextuales para construir mazos.
83. Accesibilidad de color y contraste.
84. Escalado de texto y controles táctiles.
85. Ajustes de animación reducida.
86. Pausa y recuperación segura de estado.
87. Guardado automático al salir de arena.
88. Registro técnico de errores sin datos personales.
89. Pruebas de rendimiento en mazos y simulaciones.
90. Pruebas de regresión de navegación entre pantallas.

## Bloques 91–100 — online y lanzamiento responsable
91. Contrato API de colección y mazos.
92. Identidad de jugador y sesión segura.
93. Persistencia remota con control de versiones.
94. Sincronización offline/online con resolución de conflictos.
95. Servicio autoritativo de partidas PvP.
96. Matchmaking, abandono y reconexión.
97. Replays verificables y auditoría antitrampas.
98. Moderación, bloqueo y reporte de jugadores.
99. Prueba cerrada con métricas de estabilidad y privacidad.
100. Hito de lanzamiento: QA en dispositivos reales, revisión de tienda y APK/AAB solo tras cumplir los criterios visuales y técnicos.

## Criterios de aceptación
- No conceder puntos PvP ni moneda premium en entrenamiento local.
- El cliente nunca decide resultados de PvP competitivo.
- Los recibos locales reducen duplicados, pero no sustituyen la idempotencia del servidor.
- No anunciar funciones online hasta desplegar y probar el backend autoritativo.
- No generar APK/AAB antes de superar el hito visual jugable 30.


## Estado de implementación — 2 de diciembre de 2026

### Completados en la rama
- **51–60:** guardado versionado, migración, colección separada del catálogo, desbloqueos, validación de mazo poseído, saneamiento, historial, recibos, protección de doble recompensa y pruebas.
- **61–63:** maestría por criatura, XP/nivel, límites y pruebas.
- **64:** distintivos cosméticos de maestría por hitos (Novato, Vinculado, Despertado, Ascendente y Leyenda).
- **65:** ficha de Bestiario con maestría, XP, duelos y distintivo.
- **66–67:** historial versionado de evoluciones validadas, integración con el despertar desde Bestiario y pruebas de codec/reglas.
- Integración adicional: tienda de cartas con monedas lunares, Forja limitada a propiedad real, mazo activo persistente e historial de partidas en Archivo Táctico.

### Pendiente de validar
- La última tanda de cambios está en GitHub Actions. No se marcará como validada hasta que terminen las pruebas unitarias y Android.
- Los bloques 68–100 siguen pendientes.
