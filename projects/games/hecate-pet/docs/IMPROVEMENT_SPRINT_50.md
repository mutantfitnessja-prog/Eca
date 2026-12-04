# HÉCATE PET — sprint de 50 mejoras

Alcance: endurecer el juego real sin ampliar el catálogo de criaturas y sin introducir combate PvE/IA para jugadores. El único modo de combate publicable sigue siendo PvP entre personas reales.

## Entregadas en este sprint

1. **Elo con límite inferior coherente:** el cambio de rating del perdedor no puede superar su rating disponible; el cálculo y la liquidación coinciden cuando el rating llega a cero.
2. **Índices de matchmaking:** índice compuesto para ordenar la cola por entrada y jugador.
3. **Índices de partidas por participante:** consultas de partidas recientes por jugador aceleradas para ambos lados.
4. **Índice de acciones por partida:** prepara consultas de auditoría e idempotencia por match.
5. **Índices de liquidaciones por ganador/perdedor y fecha:** optimiza el cálculo de misiones diarias/semanales.
6. **Prueba de regresión Elo:** cubre el caso de rating cero y comprueba el valor persistido.
7. **Prueba de esquema:** verifica que los índices requeridos se crean al inicializar SQLite.
8. **Idempotencia vinculada al contenido:** una clave de acción repetida solo devuelve el resultado previo si jugador, partida y payload coinciden exactamente; se rechaza reutilizarla para otra acción.
9. **Migración compatible de SQLite:** las bases de datos existentes reciben la columna de huella de solicitud sin borrar partidas ni acciones previas; los registros antiguos sin huella no se aceptan como reintentos verificables.

## Pendientes de implementación y validación

### Seguridad y cuentas
8. Añadir limitación de intentos de inicio de sesión por cuenta e IP en infraestructura de producción.
9. Añadir flujo seguro de recuperación de contraseña.
10. Añadir revocación de sesiones y rotación de tokens.
11. Añadir registro de sesiones activas y cierre remoto.
12. Añadir política de nombres reservados y moderación de nombres.
13. Añadir validación de contraseñas comprometidas mediante proveedor seguro, sin registrar contraseñas.
14. Añadir pruebas de expiración, firma incorrecta y emisor incorrecto de JWT.
15. Añadir protección antiabuso para registro automatizado.

### Integridad del PvP
16. Añadir prueba de concurrencia para dos solicitudes simultáneas del mismo turno.
17. Añadir prueba de concurrencia para doble emparejamiento de una cuenta.
18. Añadir prueba de abandono y reconexión en ambos sentidos.
19. Añadir reconciliación de partidas activas después de reiniciar el servidor.
20. Añadir límites temporales de turno validados por el servidor.
21. Añadir validación exhaustiva de transiciones de estado de partida.
22. Añadir auditoría inmutable de acciones y liquidaciones.
23. Añadir protección de idempotencia ante reutilización de UUID con payload diferente.
24. Añadir pruebas de que una tercera cuenta no puede leer ni alterar una partida.
25. Añadir pruebas de liquidación exactamente una vez ante reintentos y fallos.

### Matchmaking y competición
26. Añadir emparejamiento por rangos de rating con expansión gradual del rango.
27. Añadir protección contra emparejamientos repetidos entre las mismas cuentas.
28. Añadir cola regional y medición de latencia antes de habilitar varias regiones.
29. Añadir cancelación segura de cola y expiración de tickets abandonados.
30. Añadir temporadas competitivas con fechas y reglas configurables.
31. Añadir clasificación con paginación y desempates deterministas.
32. Añadir historial paginado de partidas con filtros de resultado.
33. Añadir detección de patrones de colusión y partidas anómalas.

### Android y experiencia de juego
34. Conectar estados de carga, error, cola y reconexión a una máquina de estados única.
35. Añadir polling con backoff exponencial y cancelación al salir de Arena.
36. Persistir de forma segura el identificador de partida activa para recuperar la sesión tras cerrar la app.
37. Añadir feedback visual de acción pendiente, confirmada y rechazada.
38. Añadir animaciones de ataque, habilidad, guardia y cambio de criatura.
39. Añadir accesibilidad: escalado de texto, contraste y descripciones de controles.
40. Añadir pruebas UI de login, selección de equipo, cola y combate.
41. Añadir pruebas de red lenta, desconexión, timeout y HTTP 401.
42. Añadir telemetría de fallos sin tokens, contraseñas ni datos sensibles.

### Operaciones, economía y publicación
43. Migrar SQLite de desarrollo a PostgreSQL administrado antes de producción.
44. Añadir migraciones versionadas de base de datos y prueba de actualización desde una copia previa.
45. Añadir backups automáticos cifrados y ensayo de restauración.
46. Añadir métricas, alertas, trazas y logs estructurados con redacción de datos sensibles.
47. Añadir webhook de pagos con verificación de firma, estado, importe, moneda e idempotencia; mantener pagos desactivados hasta validarlo.
48. Añadir política de reembolso/revocación de derechos y conciliación con proveedor de pagos.
49. Ejecutar pruebas de carga, seguridad y partidas completas entre dos dispositivos antes de activar el PvP público.
50. Preparar firma de release, ficha de tienda, privacidad, clasificación de edad y pruebas cerradas de Google Play.

## Puertas de calidad

- No activar pagos mientras `paymentsEnabled` sea `false` y no exista webhook verificado.
- No publicar PvP hasta demostrar partidas completas entre dos dispositivos con backend desplegado y persistente.
- No declarar una prueba superada sin un resultado CI verde del commit correspondiente.
- No generar ni publicar APK/AAB de release antes de completar las puertas de calidad.
- El simulador local, si existe para pruebas internas, no se presenta como modo de juego contra IA.
