# HÉCATE PET — runbook de staging PvP (MVP SQLite)

Estado: guía operativa; **no significa que exista un servidor desplegado**.

## Objetivo y límites

Preparar una primera prueba cerrada de Arena con dos dispositivos reales sin perder datos. El backend actual usa `sqlite3` directamente y por defecto escribe en `/tmp/hecate-pvp.sqlite3`. No acepta PostgreSQL cambiando una URL: no se debe configurar una URL PostgreSQL en `HECATE_PVP_DB`.

Para esta etapa, usar una sola instancia de API y un volumen persistente dedicado. SQLite en un volumen persistente es únicamente una solución de staging de baja concurrencia; no es la arquitectura recomendada para producción ni para varias réplicas.

## Requisitos del alojamiento

- Contenedor/VM Linux con almacenamiento persistente montado, por ejemplo en `/var/lib/hecate-pet`.
- Una sola instancia y un solo proceso Uvicorn (sin múltiples workers ni réplicas).
- Proxy HTTPS administrado delante de Uvicorn; no exponer el puerto de la API directamente a Internet.
- Firewall: permitir entrada pública solo al proxy HTTPS; restringir SSH y administración.
- Reinicios y despliegues deben conservar el volumen.
- Espacio, uso de disco, reinicios y errores de API monitorizados.

## Variables obligatorias

Configurar en el gestor de secretos/variables del alojamiento, nunca en Git, APK, imágenes Docker públicas ni mensajes:

- `HECATE_PVP_DB=/var/lib/hecate-pet/hecate-pvp.sqlite3`
- `HECATE_PVP_JWT_SECRET`: secreto aleatorio criptográficamente seguro de al menos 32 bytes. No reutilizar el valor de desarrollo.
- `HECATE_PVP_BASE_URL` en Android: URL pública HTTPS del staging, sin barra final.

Crear el directorio de datos con propietario del usuario no privilegiado que ejecuta la API y permisos restrictivos (directorio 0700, fichero 0600 cuando sea posible). No montar el código ni el directorio de datos como escribibles por usuarios no confiables.

## Secuencia de despliegue

1. Ejecutar las pruebas backend y Android en CI desde el commit candidato. No considerar un check ausente como aprobado.
2. Construir una imagen desde un commit fijado; instalar únicamente `server/requirements.txt`.
3. Montar el volumen persistente en `/var/lib/hecate-pet` y comprobar que sobrevive a reinicios y reemplazo del contenedor.
4. Inyectar las dos variables secretas anteriores desde el gestor de secretos. No incluir secretos en argumentos de shell, logs ni archivos versionados.
5. Arrancar un único proceso Uvicorn ligado a la red privada/local del contenedor.
6. Configurar el proxy TLS con certificado válido y límites de tamaño/tiempo razonables. Forzar HTTPS y no habilitar CORS indiscriminado.
7. Verificar `GET /health` y `GET /health/ready` desde el proxy HTTPS. La respuesta ready solo comprueba acceso a DB y longitud del secreto JWT; **no** prueba backups, TLS, integridad, carga ni disponibilidad de producción.
8. Configurar la URL HTTPS en el build beta de Android. No incluir el secreto JWT en el APK.
9. Ejecutar la prueba de aceptación con dos cuentas independientes y dos móviles.

## Prueba de aceptación obligatoria

- Registrar e iniciar sesión con dos cuentas distintas.
- Configurar tres criaturas válidas por cuenta.
- Encolar ambos usuarios y verificar emparejamiento exclusivamente humano.
- Completar un combate 3 contra 3 con acciones legales y turnos alternos.
- Desconectar y reconectar un cliente dentro de la ventana prevista; confirmar que recupera el mismo match.
- Reintentar una acción con el mismo `actionId`; confirmar que no duplica el efecto.
- Finalizar la partida; comprobar historial, rating y puntos PvP de ambos perfiles.
- Reiniciar el proceso API y verificar que cuentas, historial y resultados siguen presentes.
- Confirmar que un tercero no puede leer ni actuar en partidas ajenas.

Registrar fecha, commit, modelo de móviles, resultados y logs saneados (sin tokens ni contraseñas). Si falla cualquier paso, no abrir el acceso público.

## Copias de seguridad y recuperación

SQLite requiere tratar conjuntamente el fichero y sus archivos WAL/SHM. No copiar únicamente el fichero principal mientras la base está activa. Para una copia coherente, detener temporalmente la API y ejecutar un checkpoint WAL antes de copiar la base; almacenar el backup cifrado fuera del host y comprobar periódicamente una restauración en un entorno aislado. Definir retención y alertas de fallo antes de invitar testers.

## Bloqueos antes de producción

- Migrar desde SQLite a PostgreSQL mediante una capa de persistencia explícita y migraciones versionadas; no hacer un cambio superficial de variable.
- Probar transacciones de cola, turnos y settlement bajo concurrencia y múltiples instancias.
- Añadir rate limiting distribuido, auditoría operativa, métricas, alertas, rotación de secretos y pruebas de restauración.
- Revisar privacidad, protección de cuentas, abuso/anti-cheat y capacidad.
- No habilitar pagos: los webhooks y la verificación de proveedor deben estar implementados y probados por separado.

## Comandos de comprobación

Desde la raíz del proyecto, ejecutar los comandos definidos por el repositorio/CI. Como mínimo, comprobar el backend con pytest desde el entorno que instala `server/requirements.txt` y ejecutar las pruebas unitarias Android antes de generar la beta. No publicar APK/AAB como release solo por superar la compilación.

---
Documento de preparación. La infraestructura, el dominio, el certificado, el secreto, el volumen y los dispositivos de prueba deben ser proporcionados y autorizados por el titular; este documento no crea esos recursos.
