# HÉCATE PET — Especificación de jugabilidad

Estado: especificación de diseño para implementación. No representa funciones ya implementadas ni probadas.

## Alcance de la primera versión jugable

- Juego centrado en colección, evolución, construcción de equipos y PvP.
- Batallas principales exclusivamente entre jugadores; no se implementan combates PvE.
- Equipo activo de 3 criaturas y hasta 3 criaturas de reserva.
- Nivel máximo de criatura: 100.
- Android nativo con Kotlin/Jetpack Compose; arquitectura preparada para una versión web posterior.
- El servidor será la autoridad para cuentas, emparejamiento, resultados competitivos y recompensas online.

## Bucle principal

1. Abrir el juego y cargar el perfil.
2. Consultar colección, inventario, misiones y recompensas.
3. Elegir tres criaturas y configurar el equipo.
4. Entrar en cola PvP o en un duelo amistoso.
5. Completar el combate por turnos.
6. Recibir resultado y recompensas validadas.
7. Gastar recursos en entrenamiento o evolución.
8. Guardar progreso y volver al menú.

## Reglas iniciales de combate 3 contra 3

- Cada jugador selecciona una acción cuando le corresponde el turno.
- El orden inicial se determina por velocidad; los empates se resuelven de forma determinista.
- Las acciones válidas son ataque, habilidad, defensa y cambio a una criatura de reserva.
- Cada habilidad declara coste de energía, objetivo, potencia, duración y efectos.
- El servidor valida turno, energía, objetivo, enfriamiento y estado de la partida antes de aceptar una acción.
- El combate termina cuando las tres criaturas de un equipo quedan derrotadas o se alcanza una condición de abandono validada.
- La desconexión no concede automáticamente una victoria inmediata: se aplica un periodo de reconexión y después una resolución registrada.

### Fórmula provisional de daño

`daño = max(1, ataque × multiplicador - defensa × 0.5)`

Esta fórmula es un punto de partida para simulaciones, no un balance definitivo. Los modificadores elementales y los estados se aplican mediante reglas explícitas y testeables.

## Progresión y evolución

- Nivel máximo: 100.
- La experiencia y los costes de recursos se configuran mediante tablas de datos versionadas.
- Cada evolución define criatura de origen, nivel mínimo, objetos, fragmentos y, cuando corresponda, puntos PvP.
- El cliente muestra requisitos; el servidor comprueba y consume los materiales.
- Una evolución fallida por error de red no debe consumir recursos.
- Las estadísticas finales se calculan desde datos del catálogo, nivel y evolución; no se aceptan valores enviados libremente por el cliente.

## Persistencia mínima

Guardar por cuenta:
- perfil y ajustes;
- colección y progreso individual de cada criatura;
- inventario y monedas;
- equipos guardados;
- mazos y cartas, si el módulo de cartas está habilitado;
- misiones y recompensas reclamadas;
- historial y clasificación PvP.

Toda operación económica debe ser transaccional e idempotente para impedir duplicados por reintentos.

## Seguridad y juego limpio

- Nunca confiar en el reloj, daño, recompensas o resultado calculados exclusivamente por el cliente.
- Identificar cada partida y cada acción con IDs únicos.
- Rechazar acciones fuera de turno, repetidas o incompatibles con el estado.
- Registrar eventos relevantes para auditoría y soporte.
- Aplicar límites de frecuencia a login, cola, acciones y reclamaciones.
- No guardar secretos ni tokens en el repositorio.

## Criterios de aceptación de la primera versión

1. Crear y recuperar un perfil de prueba.
2. Cargar una colección desde datos locales versionados.
3. Construir y guardar un equipo 3v3.
4. Ejecutar una partida local de prueba completa con turnos válidos.
5. Comprobar costes de energía y efectos de habilidades.
6. Persistir colección, inventario y equipo al cerrar y volver a abrir.
7. Rechazar una acción fuera de turno y una recompensa duplicada.
8. Ejecutar pruebas automatizadas para daño, turnos, estados y evolución.

## Fuera del alcance de esta primera entrega

- Publicación en Google Play.
- PvP online público y matchmaking de producción.
- Mercado entre jugadores.
- Torneos y clanes.
- Catálogo completo de 500 criaturas con arte final.
- Sincronización multiplataforma de producción.

Estos elementos requieren implementación, pruebas y revisión independientes antes de anunciarse como disponibles.
