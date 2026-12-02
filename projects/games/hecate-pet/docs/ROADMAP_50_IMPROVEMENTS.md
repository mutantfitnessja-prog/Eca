# HÉCATE PET — plan de 50 bloques de mejora

Este plan separa mejoras aplicadas de trabajo pendiente. Solo se marca como aplicado lo que ya está escrito en la rama; los bloques pendientes no se presentan como funciones existentes.

## Bloques 1–12 — aplicados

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

## Bloques 13–21 — combate y legibilidad

13. Añadir registro estructurado de eventos con tipo, origen, objetivo y valor aplicado.
14. Añadir animación de impacto al recibir daño.
15. Añadir efecto visual independiente al consumir escudo.
16. Añadir efecto visual de curación con color y cifra flotante.
17. Añadir transición de turno y aviso de energía recuperada.
18. Mostrar claramente robo, descarte y reciclaje del mazo.
19. Añadir confirmación táctil breve al seleccionar y jugar una carta.
20. Añadir vista ampliada de carta con texto de reglas completo.
21. Añadir resumen de daño, curación y escudo al final del duelo.
22. Ejecutar simulaciones automáticas de los cuatro mazos de referencia para detectar estrategias dominantes.

## Bloques 22–31 — criaturas y progresión

22. Conectar las cartas disponibles a la colección realmente desbloqueada.
23. Guardar la colección y el mazo activo con versión de esquema.
24. Migrar guardados antiguos sin perder cartas ni progreso.
25. Validar que el mazo activo solo use cartas poseídas.
26. Añadir recibos de recompensa e historial local para auditar créditos.
27. Evitar reclamar dos veces una recompensa de una misma partida.
28. Añadir historial local de resultados y estadísticas de combate.
29. Añadir progreso de maestría por criatura mediante uso en combate.
30. Conectar materiales, objetos y evolución con el inventario persistente.
31. Añadir pruebas de progresión hasta nivel 100 y de evolución con requisitos completos.

## Bloques 32–41 — preparación de PvP real

32. Definir contratos API versionados para cuentas, colección y mazos.
33. Implementar autenticación segura y recuperación de sesión.
34. Crear almacenamiento de perfiles en servidor.
35. Crear validación autoritativa del mazo en servidor.
36. Mover la resolución competitiva al servidor; el cliente solo envía intenciones.
37. Añadir matchmaking por rango y latencia.
38. Añadir reconexión y recuperación de partidas interrumpidas.
39. Añadir protección contra repetición de acciones y manipulación del cliente.
40. Guardar replay verificable de partidas y eventos.
41. Crear temporadas, clasificación y recompensas competitivas equilibradas.

## Bloques 42–50 — presentación y lanzamiento

42. Construir escena 2D con cámara, profundidad y navegación entre islas.
43. Añadir animaciones idle, desplazamiento y ataque para criaturas.
44. Añadir reacción al impacto, derrota y victoria.
45. Crear efectos visuales de habilidades y partículas con límites de rendimiento.
46. Diseñar mapas de islas con puntos de interés y desbloqueos visibles.
47. Añadir sonido ambiente, música y efectos con controles de volumen.
48. Optimizar memoria, batería y rendimiento en Android de gama media.
49. Validar accesibilidad, escalado de texto, contraste y controles táctiles.
50. Completar pruebas en dispositivos Android reales y generar APK/AAB solo después de superar el hito visual jugable 30.

## Regla de aceptación

Cada bloque pendiente requiere implementación, pruebas automáticas cuando corresponda y revisión de integración. PvP online, economía real y lanzamiento no se activarán hasta disponer de servidor seguro y pruebas suficientes.
