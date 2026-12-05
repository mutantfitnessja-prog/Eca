# Integración Android ↔ PvP online

## Cliente HTTP incorporado

El módulo Android contiene `com.hecate.pet.network.HecatePvpApi`, un cliente Kotlin basado en `HttpURLConnection` y corrutinas. Implementa:
- Registro e inicio de sesión.
- Consulta del perfil competitivo.
- Guardado de equipo de tres criaturas distintas.
- Entrada, consulta y salida de la cola humana.
- Recuperación del snapshot de una partida.
- Envío de acciones `BASIC_ATTACK`, `ELEMENTAL_SKILL`, `GUARD`, `SWITCH` y `SURRENDER`, con `actionId` UUID y `expectedRevision`.
- Heartbeat y reconexión de partidas mediante los endpoints del servidor.

Los reintentos de una acción deben reutilizar exactamente el mismo `actionId`; generar uno nuevo tras un timeout podría convertir un reintento en una acción distinta.

Las acciones competitivas siguen siendo responsabilidad del servidor. Este cliente no calcula daño, rating, puntos ni recompensas.

## Configuración del endpoint

No se incluye una URL ficticia ni se habilita HTTP sin cifrar. Configura una URL HTTPS real del backend mediante una propiedad Gradle local:

```properties
HECATE_PVP_BASE_URL=https://tu-dominio-real
```

Guarda esa propiedad en `~/.gradle/gradle.properties` o en un `gradle.properties` local no versionado. No pongas tokens, contraseñas ni secretos JWT en el APK. El secreto JWT pertenece exclusivamente al servidor.

Si la propiedad está vacía, el cliente falla con un mensaje explícito al intentar conectarse; la app no debe fingir que el PvP está conectado.

## Contrato de llamadas

```kotlin
val api = HecatePvpApi()
val session = api.login(username, password)
api.saveTeam(session.accessToken, listOf(creatureA, creatureB, creatureC))
val queue = api.joinQueue(session.accessToken)
```

Las funciones son suspend y deben invocarse desde un ámbito de corrutinas. El cliente guarda el token y la URL mediante EncryptedSharedPreferences, cifradas con una clave Android Keystore. El archivo seguro usa un nombre distinto al almacenamiento anterior sin cifrar; las sesiones antiguas no se migran. La expiración del JWT sigue dependiendo del servidor: ante un 401, la interfaz debe cerrar sesión y pedir autenticación de nuevo.

## Pendiente antes de habilitar Arena

1. Añadir UI de registro/login y estados de carga/error.
2. Mantener el token de sesión en memoria y cerrar sesión al caducar o recibir 401.
3. Conectar selección de tres criaturas al endpoint de equipo.
4. Implementar polling con backoff de `/v1/pvp/queue/status` y cancelación de cola.
5. Conectar la pantalla Arena a snapshot, acciones, revisión, heartbeat y reconexión (el transporte ya está disponible).
6. Implementar polling con cancelación y backoff para el estado de la partida.
7. Crear pruebas de integración con un backend de staging y dos cuentas/dispositivos.
8. No mostrar la Arena como PvP funcional hasta validar una partida completa entre dos personas.

## Seguridad de red

- Solo HTTPS; no se añade excepción de tráfico cleartext.
- El cliente no incorpora el secreto de firma JWT.
- Token y URL se guardan en preferencias cifradas con Android Keystore; no se importan tokens de la antigua preferencia sin cifrar.
- Las credenciales se envían únicamente al endpoint HTTPS configurado.
- Los errores HTTP se convierten en `ApiException` con código y detalle del servidor.
- La autorización de cada partida se vuelve a comprobar en el servidor.

Este documento registra la capa de transporte añadida; no afirma que la pantalla Arena esté conectada ni que exista un servidor público desplegado.


## Actualización de estado — 5 de diciembre de 2026

La lista de pendientes anterior está parcialmente superada por la integración posterior. El README actual confirma que la pantalla `PvpOnlinePanel` utiliza `PvpApiClient` para registro/login, identidad, selección/equipo, cola humana, estado de partida, acciones, heartbeat y reconexión. La sesión y la URL se guardan mediante preferencias cifradas con Android Keystore; la Arena restaura la cola al reabrir, permite cancelarla y cerrar sesión, y reutiliza el UUID de acción si la respuesta de red es incierta.

No se debe interpretar esta integración como validación de producción. Pendiente de demostrar: backend de staging con HTTPS y persistencia, dos cuentas en dos dispositivos, partida completa de principio a fin, reconexión real, manejo de timeout/401, concurrencia y carga. La URL debe ser un endpoint real configurado localmente; no inventar ni publicar una URL. Pagos y compras reales continúan desactivados hasta completar la integración verificada del proveedor y sus webhooks.
