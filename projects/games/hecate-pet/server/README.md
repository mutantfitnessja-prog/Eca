# HÉCATE PET — PvP backend MVP

Primer servicio ejecutable de PvP entre personas reales. Incluye registro e inicio de sesión, JWT, cola emparejada de dos jugadores, snapshot privado y turnos autoritativos con BASIC_ATTACK, GUARD y SURRENDER.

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

## Estado y límites conocidos

- La cola empareja exclusivamente dos cuentas registradas; no genera bots.
- El servidor valida identidad, pertenencia a partida, turno, revisión e idempotencia.
- El prototipo usa tres luchadores de prueba por equipo con 100 HP; todavía no está conectado al catálogo real ni a las estadísticas/skills de las criaturas.
- Solo están implementados ataque básico, guardia y rendición. Cartas, habilidades elementales, cambio de criatura, rating competitivo, recompensas y reconexión quedan bloqueados hasta su implementación.
- SQLite es para desarrollo y pruebas de un único servicio; antes de producción se necesita PostgreSQL, migraciones, rate limiting, observabilidad, política de abuso y despliegue TLS.
- No hay dominio público ni conexión desde Android todavía.

## Pruebas

```bash
pytest -q
```

La CI ejecuta estas pruebas junto con las pruebas Android y validación de catálogo/contrato.