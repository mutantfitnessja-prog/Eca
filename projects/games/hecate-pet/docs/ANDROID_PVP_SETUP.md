# HÉCATE PET — conexión PvP desde Android

## Estado

La pantalla Arena incluye conexión real, identidad autenticada, matchmaking y combate online 3v3. La vista privada separa tu equipo del rival, sincroniza snapshots cada tres segundos, envía heartbeat y habilita ataque, habilidad elemental, defensa, cambio de criatura y rendición solo en tu turno. El servidor valida cada acción y conserva la autoridad del resultado.

El transporte está implementado en `app/src/main/java/com/hecate/pet/PvpApiClient.kt`. La interfaz está en `PvpOnlinePanel.kt`. Las llamadas de red se ejecutan fuera del hilo principal y conservan el token de sesión en almacenamiento privado de la aplicación.

## Servidor local en Termux

En el mismo teléfono Android, inicia el servidor desde el repositorio:

```sh
cd projects/games/hecate-pet/server
python -m venv .venv
. .venv/bin/activate
pip install -r requirements.txt
export HECATE_PVP_JWT_SECRET="$(python -c 'import secrets; print(secrets.token_urlsafe(48))')"
export HECATE_PVP_DB="$PWD/hecate-pvp.sqlite3"
uvicorn app.main:app --host 127.0.0.1 --port 8000
```

En Arena Online, configura `http://127.0.0.1:8000`. Esta dirección HTTP solo se acepta para loopback local. Para un servidor remoto, usa una URL HTTPS válida; no se permite HTTP remoto.

## Primer acceso

1. Introduce la dirección del servidor.
2. Pulsa **Comprobar servidor PvP**: verifica que la API responde, la base de datos está accesible y el secreto JWT está configurado.
3. Crea una cuenta con usuario de 3–24 caracteres y contraseña de al menos 10.
4. Inicia sesión.
5. Selecciona exactamente tres criaturas y pulsa **Guardar equipo 3v3**.
6. Pulsa **Buscar rival** desde dos cuentas distintas.
7. La pantalla mantiene heartbeat durante una partida y permite reconectar al volver a abrir la conexión.

## Límites actuales

- La integración Android cubre autenticación, selección de equipo, cola, identidad autenticada, sincronización del snapshot, heartbeat y reconexión. Los heartbeat actualizan presencia sin modificar la revisión de combate, evitando invalidar acciones por una actualización de conexión.
- Los controles de combate online envían acciones con UUID y revisión esperada; el servidor conserva la autoridad del daño, turno y liquidación.
- El simulador local que aparece debajo está etiquetado como entrenamiento técnico y no es el modo competitivo final.
- No hay dominio público, servidor de producción, TLS gestionado, PostgreSQL ni publicación en tiendas configurados.
- No se deben introducir secretos del servidor en el repositorio ni en la aplicación Android.
