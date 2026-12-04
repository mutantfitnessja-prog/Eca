# HÉCATE PET — 50 mejoras de producto y calidad

Este registro separa cambios implementados de trabajo pendiente. No implica que el juego esté terminado ni que las tareas pendientes estén ejecutadas. No se añadirán criaturas nuevas en esta fase: el foco es construir y pulir los sistemas existentes.

## PvP online y fiabilidad

- [x] 01. Validar que la URL del servidor no contenga credenciales, query, fragmento ni rutas inesperadas.
- [x] 02. Invalidar la sesión anterior antes de intentar iniciar sesión con otra cuenta.
- [x] 03. Validar UUID y revisión antes de enviar una acción competitiva.
- [x] 04. Reutilizar el identificador de acción si falla el transporte y el resultado es incierto.
- [x] 05. Añadir cancelación visible de la búsqueda de rival y cierre de sesión desde Arena.
- [x] 06. Sustituir almacenamiento de token en preferencias ordinarias por almacenamiento cifrado con Android Keystore.
- [x] 07. Restaurar el estado de cola/partida al reabrir la pantalla con sesión persistida.
- [x] 08. Añadir backoff exponencial con jitter para fallos de red.
- [x] 09. Tratar HTTP 401 como sesión caducada, limpiar credenciales y solicitar nuevo acceso; conservar otros errores para reintento.
- [x] 10. Añadir pantalla de resultado con rating, puntos y recompensas devueltas por el servidor.
- [x] 11. Mostrar latencia de la última respuesta y estado de conexión sin exponer datos internos.
- [x] 12. Proteger acciones PvP contra doble envío mientras una petición está en curso.
- [ ] 13. Probar reconexión con cambio de red y reanudación de Android.
- [x] 14. Verificar que un jugador no pueda consultar partidas ajenas (403 probado para cuentas no participantes).
- [ ] 15. Ejecutar partidas completas entre dos dispositivos reales.

## Combate, cartas y equilibrio

- [x] 16. Hacer que la Arena competitiva sea exclusivamente jugador contra jugador real.
- [x] 17. Retirar los guardianes como encuentros de combate jugables; conservar sus elementos narrativos o de exploración.
- [x] 18. Mantener el simulador local fuera del flujo de juego publicado y solo como herramienta de QA.
- [ ] 19. Conectar cartas y mazos al contrato PvP autoritativo antes de presentarlos como competitivos.
- [ ] 20. Definir coste, velocidad y restricciones de cada acción en el servidor.
- [ ] 21. Añadir validación de cambio de criatura y objetivos en interfaz según el snapshot.
- [ ] 22. Mostrar animación de ataque solo después de confirmar el evento del servidor.
- [ ] 23. Añadir registro cronológico de eventos de partida.
- [ ] 24. Añadir estados accesibles para KO, guardia, habilidad usada y turno.
- [ ] 25. Crear pruebas de regresión para todas las acciones y límites de turno.

## Interfaz, accesibilidad y rendimiento

- [ ] 26. Unificar estilos de botones, paneles, campos y mensajes.
- [ ] 27. Añadir estados vacíos, carga, error y reintento en cada pantalla online.
- [ ] 28. Mejorar escalado de interfaz para móviles pequeños y tablets.
- [ ] 29. Revisar contraste de textos secundarios y barras de vida.
- [ ] 30. Añadir descripciones accesibles a iconos y controles.
- [ ] 31. Reducir recomposiciones innecesarias en listas de criaturas y cartas.
- [ ] 32. Optimizar animaciones para dispositivos Android de gama baja.
- [ ] 33. Añadir opción para reducir movimiento y efectos visuales.
- [ ] 34. Mejorar feedback háptico y sonoro con controles de volumen.
- [ ] 35. Añadir confirmación antes de rendirse o abandonar una partida.

## Progresión, tienda y pase

- [ ] 36. Sincronizar inventario y recompensas competitivas exclusivamente con el backend.
- [ ] 37. Mostrar catálogo de tienda con precios recibidos del servidor.
- [ ] 38. Mantener compras deshabilitadas hasta integrar y verificar un proveedor de pagos.
- [ ] 39. Implementar webhook firmado y protección contra repetición de transacciones.
- [ ] 40. Habilitar el pase premium solo cuando la compra y su concesión estén verificadas.
- [ ] 41. Mostrar historial de compras y concesiones del inventario.
- [ ] 42. Asegurar que los objetos de pago no otorguen ventajas competitivas injustas.
- [ ] 43. Mostrar progreso y reclamación de misiones calculados por servidor.
- [ ] 44. Añadir temporadas con fechas, reglas y recompensas configurables en backend.
- [ ] 45. Probar duplicados, reembolsos y revocaciones de compras.

## Infraestructura, seguridad y publicación

- [ ] 46. Desplegar API con HTTPS, base de datos persistente, copias de seguridad y secretos fuera del repositorio.
- [ ] 47. Añadir límites de frecuencia, detección de abuso y métricas de servidor.
- [ ] 48. Ejecutar pruebas de carga, concurrencia y recuperación de base de datos.
- [ ] 49. Configurar CI para pruebas backend y compilación Android reproducible.
- [ ] 50. Completar pruebas cerradas, firma de release, ficha de tienda y checklist de Google Play.

## Estado de esta tanda

Dieciséis mejoras están registradas como implementadas en commits recientes. Las restantes siguen pendientes hasta contar con evidencia de código, pruebas o despliegue. No se ha generado APK ni se ha habilitado el cobro real.
