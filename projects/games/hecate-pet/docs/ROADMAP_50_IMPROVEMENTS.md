# HÉCATE PET — plan de 50 bloques de mejora

Este plan separa mejoras aplicadas de trabajo pendiente. Solo se marca como aplicado lo que ya está escrito en la rama; los bloques pendientes no se presentan como funciones existentes.

## Bloques 1–18 — aplicados

1. **Reglas de objetivo:** daño normal y perforante solo pueden apuntar a rivales.
2. **Reglas de apoyo:** curación y escudo solo pueden apuntar a aliados.
3. **Catálogo seguro:** el motor rechaza registros cuya clave no coincide con el ID interno.
4. **IA tolerante a errores:** ignora cartas con identificadores mal registrados.
5. **IA determinista:** resuelve empates por coste e ID estable de carta.
6. **Fin de partida:** la IA no selecciona acciones cuando el combate ya ha terminado.
7. **Constructor robusto:** rechaza identificadores vacíos y entradas vacías heredadas.
8. **Auditoría de afinidades:** valida las seis afinidades admitidas.
9. **Auditoría de balance:** valida coste, potencia y versión de balance.
10. **HUD de Arena:** barras separadas de salud y escudo para los seis combatientes; estado del archivo de cartas corregido.
11. **Recompensas aplicadas:** al finalizar un entrenamiento se pueden reclamar XP y monedas blandas guardadas en la mochila; nunca se conceden puntos PvP y se respeta el límite de inventario.
12. **Feedback de combate:** el mensaje y registro identifican el efecto y potencia aplicada; los objetivos aliados muestran también su barra de escudo y la mochila nombra las monedas lunares.
13. **Registro estructurado:** cada jugada emite evento con carta, efecto, equipo y objetivo, potencia real, salud y escudo antes/después y estado de derrota; la Arena presenta esos datos.
14. **Impacto animado:** el objetivo afectado recibe un pulso animado breve, vinculado al evento real de combate, tanto en el equipo aliado como en el rival.

## Bloques 15–22 — combate y legibilidad

15. Añadir efecto visual independiente al consumir escudo.
14. Añadir animación de impacto al recibir daño.
15. Añadir efecto visual independiente al consumir escudo.
16. Añadir efecto visual de curación con color y cifra flotante.
17. Añadir transición de turno y aviso de energía recuperada.
18. Mostrar claramente robo, descarte y reciclaje del mazo.
19. Añadir confirmación táctil breve al seleccionar y jugar una carta.
20. Añadir vista ampliada de carta con texto de reglas completo.
21. Añadir resumen de daño, curación y escudo al final del duelo.
22. Ejecutar simulaciones automáticas de los cuatro mazos de referencia para detectar estrategias dominantes.

## Bloques 23–32 — criaturas y progresión

23. Conectar las cartas disponibles a la colección realmente desbloqueada.
24. Guardar la colección y el mazo activo con versión de esquema.
25. Migrar guardados antiguos sin perder cartas ni progreso.
26. Validar que el mazo activo solo use cartas poseídas.
27. Añadir recibos de recompensa e historial local para auditar créditos.
28. Evitar reclamar dos veces una recompensa de una misma partida.
29. Añadir historial local de resultados y estadísticas de combate.
30. Añadir progreso de maestría por criatura mediante uso en combate.
31. Conectar materiales, objetos y evolución con el inventario persistente.
32. Añadir pruebas de progresión hasta nivel 100 y de evolución con requisitos completos.

## Bloques 33–42 — preparación de PvP real

33. Definir contratos API versionados para cuentas, colección y mazos.
34. Implementar autenticación segura y recuperación de sesión.
35. Crear almacenamiento de perfiles en servidor.
36. Crear validación autoritativa del mazo en servidor.
37. Mover la resolución competitiva al servidor; el cliente solo envía intenciones.
38. Añadir matchmaking por rango y latencia.
39. Añadir reconexión y recuperación de partidas interrumpidas.
40. Añadir protección contra repetición de acciones y manipulación del cliente.
41. Guardar replay verificable de partidas y eventos.
42. Crear temporadas, clasificación y recompensas competitivas equilibradas.

## Bloques 43–50 — presentación y lanzamiento

43. Construir escena 2D con cámara, profundidad y navegación entre islas.
44. Añadir animaciones idle, desplazamiento y ataque para criaturas.
45. Añadir reacción al impacto, derrota y victoria.
46. Crear efectos visuales de habilidades y partículas con límites de rendimiento.
47. Diseñar mapas de islas con puntos de interés y desbloqueos visibles.
48. Añadir sonido ambiente, música y efectos con controles de volumen.
49. Optimizar rendimiento en Android de gama media y validar accesibilidad, escalado de texto, contraste y controles táctiles.
50. Completar pruebas en dispositivos Android reales y generar APK/AAB solo después de superar el hito visual jugable 30.

## Regla de aceptación

Cada bloque pendiente requiere implementación, pruebas automáticas cuando corresponda y revisión de integración. PvP online, economía real y lanzamiento no se activarán hasta disponer de servidor seguro y pruebas suficientes.
