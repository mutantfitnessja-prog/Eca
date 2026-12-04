# HÉCATE PET — sprint de 50 mejoras

Alcance: endurecer el juego real sin ampliar el catálogo de criaturas y sin introducir combate PvE/IA para jugadores. El único modo de combate publicable sigue siendo PvP entre personas reales.

## Entregadas en este sprint (33 verificaciones/mejoras documentadas)

1. **Elo con límite inferior coherente:** el cambio de rating del perdedor no puede superar su rating disponible; el cálculo y la liquidación coinciden cuando el rating llega a cero.
2. **Índices de matchmaking:** índice compuesto para ordenar la cola por entrada y jugador.
3. **Índices de partidas por participante:** consultas de partidas recientes por jugador aceleradas para ambos lados.
4. **Índice de acciones por partida:** prepara consultas de auditoría e idempotencia por match.
5. **Índices de liquidaciones por ganador/perdedor y fecha:** optimiza el cálculo de misiones diarias/semanales.
6. **Prueba de regresión Elo:** cubre el caso de rating cero y comprueba el valor persistido.
7. **Prueba de esquema:** verifica que los índices requeridos se crean al inicializar SQLite.
8. **Idempotencia vinculada al contenido:** una clave de acción repetida solo devuelve el resultado previo si jugador, partida y payload coinciden exactamente; se rechaza reutilizarla para otra acción.
9. **Migración compatible de SQLite:** las bases de datos existentes reciben la columna de huella de solicitud sin borrar partidas ni acciones previas; los registros antiguos sin huella no se aceptan como reintentos verificables.
10. **Regresión de JWT:** pruebas para tokens caducados, emisor incorrecto, firma inválida y cabeceras Bearer malformadas.
11. **Resistencia a reintentos de acceso y cola:** pruebas de unicidad de nombre sin distinguir mayúsculas y de idempotencia del ticket de matchmaking.
12. **Concurrencia de turnos PvP:** dos acciones simultáneas con la misma revisión solo pueden confirmar una transición; la otra recibe conflicto y no duplica el registro.
13. **Concurrencia de matchmaking:** dos solicitudes simultáneas de la misma cuenta conservan un único ticket y una sola fila de cola.
14. **Recuperación de partida:** prueba de persistencia del estado activo, revisión y replay idempotente al reabrir la base de datos tras reinicializar la aplicación.
15. **Recuperación de cola:** prueba de persistencia del ticket de matchmaking al reinicializar la aplicación con la misma base de datos.
16. **Ventana justa de reconexión mutua:** si ambos jugadores superan el límite de desconexión, el primer regreso abre una nueva ventana para los dos; sus heartbeats no pueden convertir por sí solos ese regreso en una victoria automática.
17. **Regreso del segundo participante:** prueba que el rival puede reconectar dentro de la ventana renovada y que la partida sigue activa sin liquidar estadísticas.
18. **Liquidación concurrente por desconexión:** dos heartbeats simultáneos al vencer el plazo solo generan una fila de resultado y aplican una vez las estadísticas de ambos jugadores.
19. **Victoria por eliminación completa:** se añade una prueba de integración que juega turnos PvP hasta derrotar a las tres criaturas rivales y verifica fin de partida, ganador y estadísticas liquidadas.
20. **Feedback animado de combate:** la interfaz Android anima la transición de HP y muestra durante un instante el daño recibido o la curación, diferenciados por color; los valores siguen procediendo del snapshot confirmado por el servidor.
21. **Feedback de acciones PvP:** ataque, habilidad elemental, defensa, cambio y rendición muestran señales breves con colores diferenciados solo después de recibir confirmación del servidor.
22. **Marcador de Arena:** la pantalla de combate destaca en dos paneles al luchador activo propio y al rival, con nombre y HP sincronizados con el snapshot del servidor.
23. **Saldo inmediato del pase:** el endpoint de reclamación devuelve el identificador de temporada y el nuevo saldo de monedas tras completar la transacción, evitando que el cliente tenga que inferir la recompensa.
24. **Historial PvP paginado:** añade `limit` y `offset`, orden estable por fecha e identificador, y metadatos `hasMore`/`nextOffset` para recorrer resultados sin cargar todo el historial.
25. **Clasificación PvP paginada:** permite recorrer el ranking por `limit` y `offset`, conserva posiciones globales entre páginas y desempata de forma estable por rating, fecha de alta e identificador.
26. **Filtros del historial PvP:** permite consultar todos los combates, solo victorias o solo derrotas; valida el filtro en servidor y conserva la paginación.
27. **Pruebas de clasificación e historial:** cubre posiciones globales entre páginas, offsets inválidos, filtros WIN/LOSS, aislamiento entre cuentas y metadatos de paginación.
28. **Puesto global en perfil PvP:** calcula el rango con los mismos desempates del ranking y añade pruebas de consistencia frente a la clasificación pública y de aislamiento de partidas.
29. **Cancelación segura de cola:** prueba que la cuenta autenticada puede retirar su ticket repetidamente sin borrar ni cancelar una partida que ya fue emparejada.
30. **Bloqueo transaccional del equipo:** serializa cambios de equipo con matchmaking y prueba que no se modifica durante cola ni partida activa.
31. **Expiración de tickets abandonados:** elimina entradas de cola caducadas al consultar estado o iniciar matchmaking y añade pruebas con reloj controlado.
32. **Lectura del equipo PvP:** incorpora un endpoint autenticado para recuperar el equipo guardado y distingue cuentas sin equipo configurado; incluye prueba de ida y vuelta.
33. **Protección de economía:** prueba que el catálogo expresa precios en céntimos EUR, los productos no afectan al PvP y los pagos/checkout siguen desactivados.

## Pendientes de implementación y validación

### Seguridad y cuentas
12. Añadir limitación de intentos de inicio de sesión y registro por cuenta e IP en infraestructura de producción.
13. Añadir flujo seguro de recuperación de contraseña.
14. Añadir revocación de sesiones y rotación de tokens.
15. Añadir registro de sesiones activas y cierre remoto.
16. Añadir política de nombres reservados y moderación de nombres.
17. Añadir validación de contraseñas comprometidas mediante proveedor seguro, sin registrar contraseñas.

### Integridad del PvP
22. Añadir prueba de abandono y reconexión en ambos sentidos.
23. Añadir reconciliación de partidas activas después de reiniciar el servidor.
24. Añadir límites temporales de turno validados por el servidor.
25. Añadir validación exhaustiva de transiciones de estado de partida.
26. Añadir auditoría inmutable de acciones y liquidaciones.
28. Añadir pruebas de que una tercera cuenta no puede leer ni alterar una partida.
29. Añadir pruebas de liquidación exactamente una vez ante reintentos y fallos.

### Matchmaking y competición
30. Añadir emparejamiento por rangos de rating con expansión gradual del rango.
31. Añadir protección contra emparejamientos repetidos entre las mismas cuentas.
32. Añadir cola regional y medición de latencia antes de habilitar varias regiones.
33. Añadir cancelación segura de cola y expiración de tickets abandonados.
34. Añadir temporadas competitivas con fechas y reglas configurables.
35. Añadir clasificación con paginación y desempates deterministas.
36. Añadir historial paginado de partidas con filtros de resultado.
37. Añadir detección de patrones de colusión y partidas anómalas.

### Android y experiencia de juego
38. Conectar estados de carga, error, cola y reconexión a una máquina de estados única.
39. Añadir polling con backoff exponencial y cancelación al salir de Arena.
40. Persistir de forma segura el identificador de partida activa para recuperar la sesión tras cerrar la app.
41. Añadir feedback visual de acción pendiente, confirmada y rechazada.
42. Añadir animaciones de ataque, habilidad, guardia y cambio de criatura.
43. Añadir accesibilidad: escalado de texto, contraste y descripciones de controles.
44. Añadir pruebas UI de login, selección de equipo, cola y combate.
45. Añadir pruebas de red lenta, desconexión, timeout y HTTP 401.
46. Añadir telemetría de fallos sin tokens, contraseñas ni datos sensibles.

### Operaciones, economía y publicación
47. Migrar SQLite de desarrollo a PostgreSQL administrado antes de producción.
48. Añadir migraciones versionadas de base de datos y prueba de actualización desde una copia previa.
49. Añadir backups automáticos cifrados y ensayo de restauración.
50. Añadir métricas, alertas, trazas y logs estructurados con redacción de datos sensibles.
51. Añadir webhook de pagos con verificación de firma, estado, importe, moneda e idempotencia; mantener pagos desactivados hasta validarlo.
52. Añadir política de reembolso/revocación de derechos y conciliación con proveedor de pagos.
53. Ejecutar pruebas de carga, seguridad y partidas completas entre dos dispositivos antes de activar el PvP público.
54. Preparar firma de release, ficha de tienda, privacidad, clasificación de edad y pruebas cerradas de Google Play.

## Puertas de calidad

- No activar pagos mientras `paymentsEnabled` sea `false` y no exista webhook verificado.
- No publicar PvP hasta demostrar partidas completas entre dos dispositivos con backend desplegado y persistente.
- No declarar una prueba superada sin un resultado CI verde del commit correspondiente.
- No generar ni publicar APK/AAB de release antes de completar las puertas de calidad.
- El simulador local, si existe para pruebas internas, no se presenta como modo de juego contra IA.
