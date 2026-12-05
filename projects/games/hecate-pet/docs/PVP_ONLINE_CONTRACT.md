# HÉCATE PET — contrato técnico del PvP online

Estado: **backend PvP humano MVP implementado en servidor y cubierto por pruebas automatizadas; integración con el cliente Android, despliegue público y validación de producción siguen pendientes.** Esta especificación define los invariantes y los criterios para completar esa integración.

## Invariantes del producto

- El único combate disponible para jugadores será PvP entre dos personas reales.
- Cada partida tendrá dos participantes autenticados y dos equipos de exactamente tres criaturas.
- No se crearán colas contra bots, rivales IA, guardianes ni jefes controlados por el sistema.
- La identidad del jugador se obtiene de la sesión autenticada. Nunca se acepta un `playerId` enviado por el cliente como prueba de identidad.
- El servidor es la única autoridad para turnos, estadísticas, daño, estados, victoria, rating, puntos PvP, experiencia y recompensas.
- El cliente propone acciones y representa el estado confirmado; no decide resultados ni concede recursos.

## Estado real de implementación

Ya existe una API FastAPI con persistencia SQLite para registro e inicio de sesión, equipos PvP de tres criaturas, cola humana, creación de partidas, lectura autorizada del estado, acciones validadas por servidor, reconexión/heartbeat, liquidación de resultados, clasificación e historial. También existen endpoints de inventario, compras verificadas, misiones y pase de batalla. El catálogo del servidor contiene 150 criaturas.

La comprobación `GET /health/ready` verifica la conexión a la base de datos y que el secreto JWT tenga al menos 32 caracteres. Las pruebas del servidor comprueban, entre otros casos, emparejamiento entre dos cuentas, rechazo de terceros, control de turnos, idempotencia de acciones, validación de equipos, recompensas y reconexión.

**No equivale a producción:** la API todavía debe integrarse con el cliente Android, desplegarse en infraestructura persistente y segura, configurarse con secretos reales, someterse a pruebas de concurrencia/carga y verificarse desde dos dispositivos conectados. El estado de CI debe comprobarse en el commit de release; una respuesta vacía de checks no se considera aprobación.

## Flujo de partida

1. **Autenticación:** el cliente obtiene una sesión y un token de acceso. El backend valida firma, emisor y caducidad.
2. **Cola:** `POST /v1/pvp/queue`. El servidor crea o devuelve un ticket activo idempotente para ese jugador.
3. **Emparejamiento:** solo perfiles elegibles con equipos válidos; el servidor impide que un jugador ocupe ambos puestos o tenga dos partidas clasificadas activas.
4. **Preparación:** el servidor crea el match, fija los dos equipos y devuelve un snapshot inicial.
5. **Acción:** `POST /v1/pvp/matches/{matchId}/actions`. El servidor valida autenticación, pertenencia, turno, revisión, identificador único de acción, coste, objetivo y legalidad.
6. **Resolución:** la regla de combate se ejecuta en servidor con datos oficiales. El estado se persiste antes de confirmar la acción.
7. **Resultado:** al terminar, el servidor calcula rating y recompensas una sola vez y registra el settlement.
8. **Reconexión:** `GET /v1/pvp/matches/{matchId}` devuelve el snapshot autorizado más reciente y la revisión actual.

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
- `actionId` es obligatorio y único. Reintentar el mismo ID devuelve el resultado ya confirmado y no vuelve a aplicar daño.
- `expectedRevision` debe coincidir con la revisión actual; si está obsoleta, el servidor rechaza la acción.
- `type` pertenece a una lista cerrada de acciones admitidas.
- Los slots se validan contra el equipo y el estado actual. No se aceptan estadísticas, daño, ganador, rating ni recompensas enviados por el cliente.
- Cada acción aceptada incrementa la revisión exactamente una vez.
- Las acciones rechazadas no consumen turnos ni modifican el estado.

## Reglas de integridad y seguridad

- Equipos se reconstruyen desde la colección persistida del jugador; el cliente solo envía identificadores.
- El servidor valida propiedad y pertenencia al catálogo oficial.
- Se rechazan IDs repetidos, criaturas no oficiales, turnos adelantados, objetivos inválidos y acciones fuera de secuencia.
- El servidor no confía en relojes, contadores ni timestamps del dispositivo.
- El settlement tiene clave única por `matchId`; una repetición no vuelve a conceder recompensas.
- Antes de producción aún deben añadirse/validarse rate limits, métricas y auditoría operativa, políticas de backup/restore y pruebas de concurrencia.

## Desconexión y abandono

Política inicial implementada para el MVP:
- Ventana de reconexión: 90 segundos.
- La presencia y el heartbeat se registran en servidor.
- La reconexión recupera el estado de la partida existente y no crea otra partida.
- La expiración de la ventana aplica la regla de desconexión del MVP y liquida el resultado una sola vez.

## Persistencia mínima actual

- **Player:** cuenta, rating, estadísticas y puntos PvP.
- **PlayerTeam:** tres criaturas seleccionadas.
- **Queue:** jugador y hora de entrada.
- **Match:** dos jugadores, equipos bloqueados, turno, revisión, estado y presencia.
- **MatchAction:** acción idempotente y resultado confirmado.
- **Settlement:** resultado y recompensas con clave única por partida.
- **Inventory / Entitlements / BattlePass / Missions:** inventario, derechos de compra, progreso y reclamaciones.

## Endpoints principales

| Método | Ruta | Uso |
|---|---|---|
| GET | `/health` | Estado básico del servicio |
| GET | `/health/ready` | Disponibilidad de DB y configuración JWT |
| POST | `/v1/auth/register` | Crear cuenta |
| POST | `/v1/auth/login` | Iniciar sesión |
| GET | `/v1/auth/me` | Identidad autenticada |
| GET | `/v1/catalog/creatures` | Catálogo oficial |
| PUT | `/v1/pvp/team` | Guardar equipo de tres criaturas |
| POST | `/v1/pvp/queue` | Entrar en cola humana |
| GET | `/v1/pvp/matches/{matchId}` | Snapshot autorizado |
| POST | `/v1/pvp/matches/{matchId}/actions` | Enviar acción |
| POST | `/v1/pvp/matches/{matchId}/heartbeat` | Actualizar presencia |
| POST | `/v1/pvp/matches/{matchId}/reconnect` | Reanudar sesión |
| GET | `/v1/pvp/profile` | Perfil competitivo |
| GET | `/v1/pvp/history` | Historial propio |
| GET | `/v1/pvp/leaderboard` | Clasificación pública |

Todas las rutas privadas exigen autenticación y autorización por pertenencia. No debe existir endpoint público para declarar ganador o aplicar recompensas.

## Criterios de aceptación antes de abrir PvP

- Dos cuentas reales pueden emparejarse y solo ellas pueden leer el estado privado de la partida.
- Una tercera cuenta no puede entrar, observar el snapshot ni enviar acciones.
- Repetir una acción con el mismo `actionId` no cambia el estado ni las recompensas por segunda vez.
- Una revisión obsoleta, un turno incorrecto o un objetivo inválido se rechazan sin mutación.
- Manipular el APK, estadísticas o payloads no altera el cálculo del servidor.
- La desconexión y reconexión recuperan el estado confirmado sin duplicar acciones.
- El settlement se aplica una sola vez incluso si el cliente reintenta o pierde la respuesta.
- La app Android debe completar una partida entre dos dispositivos contra el backend desplegado.
- Pruebas automatizadas de concurrencia, abuso, carga, recuperación y partidas completas pasan antes de activar clasificatorias.

## Decisión de arquitectura

El cliente Android ya incluye una primera capa de transporte HTTPS para registro/login, perfil, equipos, cola y snapshot. La UI todavía no consume ese cliente, y aún faltan acciones de combate, polling, heartbeat y reconexión desde la app. El backend Python es la autoridad para las partidas online. Antes de abrir PvP competitivo hay que completar la integración de UI, desplegar el backend y demostrar partidas reales entre dos dispositivos. El simulador local contra IA solo puede usarse como banco interno de pruebas, nunca como modo de combate para jugadores.


## Actualización de estado — 5 de diciembre de 2026

Esta nota sustituye las frases de estado anteriores que describían la integración Android como pendiente. El README del proyecto registra que la pantalla Arena ya usa `PvpApiClient` para autenticación, identidad, equipo, cola humana, estado de partida, acciones, heartbeat y reconexión. La app conserva sesión/URL con almacenamiento cifrado respaldado por Android Keystore y restaura el estado de cola.

La integración en código **no demuestra todavía** que el servicio esté desplegado ni que dos dispositivos hayan completado una partida real. Siguen siendo puertas obligatorias: staging HTTPS persistente, dos cuentas y dos dispositivos, prueba completa de victoria/derrota y reconexión, pruebas de carga/concurrencia, auditoría y backups. No abrir PvP público antes de superar esas pruebas. Los pagos permanecen desactivados.
