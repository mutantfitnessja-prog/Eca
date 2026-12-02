# HÉCATE PET — plan de 50 bloques de mejora

Este plan separa mejoras aplicadas de trabajo pendiente. Solo se marca como aplicado lo que ya está escrito en la rama; los bloques pendientes no se presentan como funciones existentes.

## Bloques 1–11 — aplicados en esta tanda

1. **Reglas de objetivo:** daño normal y perforante solo pueden apuntar a rivales.
2. **Reglas de apoyo:** curación y escudo solo pueden apuntar a aliados.
3. **Catálogo seguro:** el motor rechaza registros cuyo ID de clave no coincide con el ID interno.
4. **IA tolerante a errores:** el rival ignora cartas con identificadores mal registrados en lugar de intentar ejecutarlas.
5. **IA determinista:** los empates de decisión se resuelven con coste e ID estable de carta.
6. **Fin de partida:** la IA no selecciona nuevas acciones cuando el combate ya ha terminado.
7. **Constructor robusto:** no permite añadir cartas con ID vacío ni editar entradas vacías heredadas.
8. **Auditoría de afinidades:** el catálogo valida las seis afinidades admitidas.
9. **Auditoría de balance:** el catálogo comprueba coste, potencia y versión de balance dentro de los límites.
10. **HUD de Arena:** se muestran barras separadas de salud y escudo para los tres aliados y los tres rivales; corregido el texto de estado del archivo de cartas.
11. **Recompensas aplicadas:** al terminar un entrenamiento local se pueden reclamar XP y monedas blandas que se guardan en la mochila; nunca se conceden puntos PvP. El saldo respeta el límite de inventario.

## Bloques 12–20 — combate y legibilidad

12. Añadir registro estructurado de eventos con tipo, origen, objetivo y valor aplicado.
13. Añadir animación de impacto al recibir daño.
14. Añadir efecto visual independiente al consumir escudo.
15. Añadir efecto visual de curación con color y cifra flotante.
16. Añadir transición de turno y aviso de energía recuperada.
17. Mostrar claramente robo, descarte y reciclaje del mazo.
18. Añadir confirmación táctil breve al seleccionar y jugar una carta.
19. Añadir vista ampliada de carta con texto de reglas completo.
20. Añadir resumen de daño, curación y escudo al final del duelo.
21. Ejecutar simulaciones automáticas de los cuatro mazos de referencia para detectar estrategias dominantes.

## Bloques 22–31 — criaturas y progresión

21. Conectar las cartas disponibles a la colección realmente desbloqueada.
22. Guardar la colección y el mazo activo con versión de esquema.
23. Migrar guardados antiguos sin perder cartas ni progreso.
24. Validar que el mazo activo solo use cartas poseídas.
25. Integrar recompensas de práctica en el perfil local, sin conceder puntos PvP.
26. Evitar reclamar dos veces una recompensa de una misma partida.
27. Añadir historial local de resultados y estadísticas de combate.
28. Añadir progreso de maestría por criatura mediante uso en combate.
29. Conectar materiales, objetos y evolución con el inventario persistente.
30. Añadir pruebas de progresión hasta nivel 100 y de evolución con requisitos completos.

## Bloques 32–41 — preparación de PvP real

31. Definir contratos API versionados para cuentas, colección y mazos.
32. Implementar autenticación segura y recuperación de sesión.
33. Crear almacenamiento de perfiles en servidor.
34. Crear validación autoritativa del mazo en servidor.
35. Mover la resolución competitiva al servidor; el cliente solo envía intenciones.
36. Añadir matchmaking por rango y latencia.
37. Añadir reconexión y recuperación de partidas interrumpidas.
38. Añadir protección contra repetición de acciones y manipulación del cliente.
39. Guardar replay verificable de partidas y eventos.
40. Crear temporadas, clasificación y recompensas competitivas equilibradas.

## Bloques 42–51 — presentación y lanzamiento

41. Construir escena 2D con cámara, profundidad y navegación entre islas.
42. Añadir animaciones idle, desplazamiento y ataque para criaturas.
43. Añadir reacción al impacto, derrota y victoria.
44. Crear efectos visuales de habilidades y partículas con límites de rendimiento.
45. Diseñar mapas de islas con puntos de interés y desbloqueos visibles.
46. Añadir sonido ambiente, música y efectos con controles de volumen.
47. Optimizar memoria, batería y rendimiento en Android de gama media.
48. Validar accesibilidad, escalado de texto, contraste y controles táctiles.
49. Ejecutar pruebas en dispositivos Android reales y corregir regresiones.
50. Generar APK/AAB solo al superar el hito visual jugable 30 y todas las comprobaciones de calidad.

## Regla de aceptación

Cada bloque pendiente requiere implementación, pruebas automáticas cuando corresponda y revisión de integración. PvP online, economía real y lanzamiento no se activarán hasta disponer de servidor seguro y pruebas suficientes.
