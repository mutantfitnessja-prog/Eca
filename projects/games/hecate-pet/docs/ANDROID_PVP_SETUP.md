# HÉCATE PET — conexión PvP desde Android

## Estado

La pantalla Arena incluye un panel de conexión real: crear cuenta, iniciar sesión, guardar un equipo oficial de tres criaturas, entrar en matchmaking, consultar la cola y recuperar una partida. El cliente Android usa el backend autenticado; no simula resultados competitivos localmente.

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
2. Crea una cuenta con usuario de 3–24 caracteres y contraseña de al menos 10.
3. Inicia sesión.
4. Selecciona exactamente tres criaturas y pulsa **Guardar equipo 3v3**.
5. Pulsa **Buscar rival** desde dos cuentas distintas.
6. La pantalla mantiene heartbeat durante una partida y permite reconectar al volver a abrir la conexión.

## Límites actuales

- La integración Android cubre autenticación, selección de equipo, cola, estado, heartbeat y reconexión.
- La interfaz de acciones de combate online (ataque, habilidad, guardia y cambio de criatura) y la representación visual completa del snapshot del servidor todavía están pendientes.
- El simulador local que aparece debajo está etiquetado como entrenamiento técnico y no es el modo competitivo final.
- No hay dominio público, servidor de producción, TLS gestionado, PostgreSQL ni publicación en tiendas configurados.
- No se deben introducir secretos del servidor en el repositorio ni en la aplicación Android.
