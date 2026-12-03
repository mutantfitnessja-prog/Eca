# HÉCATE PET — contrato técnico del PvP online

Estado: especificación de implementación; **no significa que el backend exista**.

## Invariantes del producto

- El único combate disponible para jugadores será PvP entre dos personas reales.
- Cada partida tendrá dos participantes autenticados y dos equipos de exactamente tres criaturas.
- No se crearán colas contra bots, rivales IA, guardianes ni jefes controlados por el sistema.
- La identidad del jugador se obtiene de la sesión autenticada. Nunca se acepta un `playerId` enviado por el cliente como prueba de identidad.
- El servidor es la única autoridad para turnos, estadísticas, daño, estados, victoria, rating, puntos PvP, experiencia y recompensas.
- El cliente propone acciones y representa el estado confirmado; no decide resultados ni concede recursos.

## Flujo de partida

1. **Autenticación:** el cliente obtiene una sesión y un token de acceso. El backend valida firma, emisor, audiencia, caducidad y revocación.
2. **Cola:** `POST /v1/pvp/queue`. El servidor crea o devuelve un ticket activo idempotente para ese jugador.
3. **Emparejamiento:** solo perfiles elegibles, región compatible y rating dentro de la ventana vigente. Un jugador no puede ocupar ambos puestos ni tener dos partidas clasificadas activas.
4. **Preparación:** el servidor crea el match, fija los dos equipos y los mazos válidos, asigna quién comienza y devuelve un snapshot inicial.
5. **Acción:** `POST /v1/pvp/matches/{matchId}/actions`. El servidor valida autenticación, pertenencia, turno, revisión, identificador único de acción, coste, cooldown, objetivo y legalidad.
6. **Resolución:** la regla de combate se ejecuta en servidor con datos oficiales. El estado se persiste en una transacción antes de confirmar la acción.
7. **Resultado:** al terminar, el servidor calcula rating y recompensas una sola vez y registra el settlement.
8. **Reconexión:** `GET /v1/pvp/matches/{matchId}` devuelve el snapshot autorizado más reciente y la revisión actual. No se repite una acción ya confirmada.

## Contrato de acciones

Ejemplo de solicitud:

```json
{
  "actionId": "UUID generado por el cliente",
  "expectedRevision": 12,
  "type": "BASIC_ATTACK",
  "targetSlot": 0
}
```

Reglas:
- `actionId` es obligatorio y único dentro de la partida. Reintentar el mismo ID devuelve el resultado ya confirmado y no vuelve a aplicar daño.
- `expectedRevision` debe coincidir con la revisión actual; si está obsoleta, el servidor rechaza la acción y devuelve la revisión vigente.
- `type` pertenece a una lista cerrada de acciones admitidas.
- Los slots se validan contra el equipo y el estado actual. No se aceptan nombres, estadísticas, daño, ganador, rating ni recompensas enviados por el cliente.
- Cada acción aceptada incrementa la revisión exactamente una vez.
- Las acciones rechazadas no consumen energía, turnos ni cooldowns.

## Reglas de integridad y seguridad

- Equipos y mazos se reconstruyen desde la colección persistida del jugador; el cliente solo envía identificadores.
- El servidor valida propiedad, evolución desbloqueada, objetos, puntos PvP y límites de composición.
- Se rechazan IDs repetidos, criaturas no oficiales, estadísticas alteradas, turnos adelantados, objetivos inválidos y acciones fuera de secuencia.
- Límites de tamaño de petición, rate limit por cuenta/IP, protección anti-replay, logs de auditoría y métricas de abuso.
- No se confía en relojes, contadores ni timestamps del dispositivo.
- La escritura del nuevo estado y el evento de acción aceptada deben ser atómicos.
- El settlement tiene clave única por `matchId`; una repetición no vuelve a conceder monedas, experiencia, puntos PvP ni rating.
- Un empate, abandono, desconexión o timeout debe tener una regla de resultado explícita y aplicada por servidor. Nunca se decide por el cliente.

## Desconexión y abandono

Política inicial propuesta para pruebas, pendiente de balance:
- Ventana de reconexión: 90 segundos.
- Durante la ventana, el turno queda sujeto al temporizador de servidor; el jugador puede reanudar desde el snapshot confirmado.
- Una reconexión no crea otra partida ni duplica el turno.
- Si expira la ventana, el servidor aplica la regla de abandono configurada y cierra la partida una sola vez.
- Las sanciones por desconexiones repetidas requieren métricas y revisión antes de activarse.

## Persistencia mínima

- **Player:** cuenta, colección, inventario, progresión, rating y región.
- **QueueTicket:** jugador, estado, creación, región, rating observado y caducidad.
- **Match:** dos jugadores, equipos bloqueados, mazos bloqueados, turno, temporizador, revisión, estado y resultado.
- **MatchAction:** matchId, actionId, jugador autenticado, revisión anterior/nueva, acción normalizada y resultado.
- **Settlement:** matchId único, resultado, variación de rating y recompensas aplicadas.
- **AuditEvent:** cambios sensibles, rechazos, anomalías y operaciones administrativas.

## Endpoints mínimos

| Método | Ruta | Uso |
|---|---|---|
| POST | `/v1/pvp/queue` | Entrar en cola |
| DELETE | `/v1/pvp/queue` | Cancelar ticket propio |
| GET | `/v1/pvp/queue` | Consultar estado propio |
| GET | `/v1/pvp/matches/{matchId}` | Snapshot autorizado |
| POST | `/v1/pvp/matches/{matchId}/actions` | Enviar acción |
| POST | `/v1/pvp/matches/{matchId}/reconnect` | Reanudar sesión |
| GET | `/v1/pvp/leaderboard` | Consultar clasificación pública |

Todas las rutas privadas exigen autenticación y autorización por pertenencia. No debe existir endpoint público para declarar ganador o aplicar recompensas.

## Criterios de aceptación antes de abrir PvP

- Dos cuentas reales pueden emparejarse y solo ellas pueden leer el estado privado de la partida.
- Una tercera cuenta no puede entrar, observar el snapshot ni enviar acciones.
- Repetir una acción con el mismo `actionId` no cambia el estado ni las recompensas por segunda vez.
- Una revisión obsoleta, un turno incorrecto o un objetivo inválido se rechazan sin mutación.
- Manipular el APK, estadísticas o payloads no altera el cálculo del servidor.
- La desconexión y reconexión recuperan el estado confirmado sin duplicar acciones.
- El settlement se aplica una sola vez incluso si el cliente reintenta o pierde la respuesta.
- Pruebas automatizadas de concurrencia, abuso, carga, recuperación y partidas completas pasan antes de activar clasificatorias.

## Decisión de arquitectura

El motor Kotlin actual sirve como referencia de reglas y pruebas locales, pero no es un servidor. Antes de usarlo competitivamente hay que portar o compartir las reglas en un backend autoritativo, versionar el catálogo y demostrar paridad mediante vectores de prueba. La elección concreta de proveedor/infraestructura queda abierta hasta definir presupuesto, operación y requisitos de escala.
