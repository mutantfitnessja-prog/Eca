# HÉCATE PET — PvP backend MVP

Primer servicio ejecutable de PvP entre personas reales. Incluye registro e inicio de sesión, JWT, cola emparejada de dos jugadores, snapshot privado y turnos autoritativos con BASIC_ATTACK, ELEMENTAL_SKILL, GUARD, SWITCH y SURRENDER.

## Ejecutar en local

Requiere Python 3.12+.

```bash
cd projects/games/hecate-pet/server
python -m venv .venv
. .venv/bin/activate
pip install -r requirements.txt
export HECATE_PVP_JWT_SECRET="$(python -c 'import secrets; print(secrets.token_urlsafe(48))')"
export HECATE_PVP_DB="$PWD/hecate-pvp.sqlite3"
uvicorn app.main:app --host 127.0.0.1 --port 8000
```

La clave JWT debe ser secreta, aleatoria y de al menos 32 caracteres. No se debe subir a Git ni usar el servidor de desarrollo directamente en producción.

## Cliente web de PvP

Se incluye `../storefront/online.html`, un cliente de navegador para registro/inicio de sesión, selección de tres criaturas del catálogo oficial, cola de emparejamiento, sincronización de turnos y acciones validadas por servidor. Sirve la carpeta `storefront` en desarrollo en `http://127.0.0.1:8081` y abre `/online.html`. La URL del backend se introduce en la pantalla.

Configura los orígenes permitidos antes de desplegar:
```bash
export HECATE_CORS_ORIGINS="https://tu-dominio-del-juego.example"
```
Se admiten varios orígenes separados por comas. No uses `*` en producción. El cliente guarda el token solo en `sessionStorage`; aun así, publícalo únicamente bajo HTTPS y con un dominio de confianza. El backend debe tener JWT secreto, base de datos persistente y despliegue TLS. El cliente no hace matchmaking local ni simula rivales.

## Estado y límites conocidos

- La cola empareja exclusivamente dos cuentas registradas; no genera bots.
- El servidor valida identidad, pertenencia a partida, turno, revisión e idempotencia.
- El servidor carga las 100 criaturas y seis islas exportadas desde StarterCatalog.kt. Cada jugador debe elegir tres IDs oficiales; el servidor calcula HP y potencia a partir del catálogo y rechaza IDs falsos o repetidos.
- Acciones activas: ataque básico, habilidad elemental (una vez por criatura), guardia (30 puntos de mitigación en la próxima recepción) y cambio de criatura; rendición termina el duelo. El daño elemental aplica la misma matriz de afinidades del motor Android. Endpoints: GET /v1/catalog/creatures y PUT /v1/pvp/team.
- Al finalizar un duelo se aplica una liquidación atómica: Elo K=32, +25 puntos PvP al ganador y +5 al perdedor; cada partida solo puede liquidarse una vez. Perfil, historial y clasificación exponen estadísticas competitivas.
- Heartbeat y reconexión: POST /v1/pvp/matches/{matchId}/heartbeat renueva la presencia; POST /v1/pvp/matches/{matchId}/reconnect restaura el snapshot persistido. Si un jugador permanece más de 90 segundos sin actividad mientras el rival mantiene presencia reciente, el servidor cierra la partida a favor del jugador conectado y liquida el resultado. Si ambos estuvieron desconectados, el primero que regresa no obtiene una victoria automática.
- Historial privado de tienda: `GET /v1/store/history` devuelve las transacciones/justificantes de la cuenta autenticada, con producto, proveedor, estado, importe de catálogo y fechas; requiere JWT y no permite consultar historiales ajenos. `GET /v1/store/inventory` devuelve los objetos y cantidades guardados por cuenta; requiere JWT y no permite consultar inventarios ajenos. `fulfill_verified_store_purchase(...)` es una función interna para entregar cosméticos/moneda después de que un webhook futuro haya verificado la firma y el estado del pago; aplica una sola entrega por ID de transacción, vincula la transacción a jugador/producto/proveedor y actualiza inventario y justificante en una transacción SQLite. No existe endpoint de autoasignación ni webhook de pago conectado todavía. El pase prémium se rechaza expresamente hasta implementar su progreso y derechos prémium; `paymentsEnabled` sigue siendo `false`.
- Misiones diarias y semanales: `GET /v1/missions` calcula progreso exclusivamente desde liquidaciones PvP guardadas por servidor (día UTC y semana ISO); `POST /v1/missions/claim` concede monedas una sola vez por cuenta, misión y periodo con transacción atómica. No acepta progreso ni recompensas enviados por el cliente. La pantalla Android «Misiones» consume ambos endpoints, muestra progreso y bloquea el botón de reclamación hasta que la misión esté completada.
- Pase de temporada: `GET /v1/battle-pass/{seasonId}` consulta XP y recompensas reclamadas; `POST /v1/battle-pass/claim` reclama niveles FREE de forma atómica e idempotente. El XP solo se genera al liquidar duelos PvP (+100 ganador, +60 perdedor) y usa `HECATE_CURRENT_SEASON` (por defecto `eclipse-1`). Las recompensas no conceden puntos PvP; el carril PREMIUM permanece bloqueado hasta integrar y verificar pagos.
- SQLite es para desarrollo y pruebas de un único servicio; antes de producción se necesita PostgreSQL, migraciones, rate limiting, observabilidad, política de abuso y despliegue TLS.
- La aplicación Android ya incluye cliente de autenticación, selección de equipo, cola, sincronización de snapshots, heartbeat, reconexión y acciones de combate online. El panel requiere configurar manualmente la URL del servicio.
- No hay dominio público ni despliegue de producción. SQLite sigue siendo solo para desarrollo y pruebas.

## Pruebas

```bash
pytest -q
```

La CI ejecuta estas pruebas junto con las pruebas Android y validación de catálogo/contrato.