# HÉCATE PET — preparación de beta para Google Play

## Identidad de compilación
- Paquete Android: `com.hecate.pet`.
- Versión candidata actual del módulo Android: `0.3.0-beta03` (`versionCode 4`).
- Android nativo: Kotlin + Jetpack Compose.
- APK beta debug: `applicationId` efectivo `com.hecate.pet.beta` (sufijo `.beta` aplicado al build debug); puede instalarse en paralelo con el paquete estable `com.hecate.pet`.
- SDK objetivo configurado: 36; mínimo: 26.

## Estado funcional del cliente Android
- Catálogo local de 150 criaturas, 75 pares evolutivos, seis islas y progresión hasta nivel 100.
- Inventario, fragmentos, evolución condicionada y guardado local.
- Cartas tácticas, cuatro mazos de inicio, colección y editor/selector de mazos. El duelo de cartas está bloqueado hasta completar PvP real entre dos jugadores.
- Los motores locales de combate se reservan a pruebas automatizadas internas; la interfaz de jugadores no ofrece rivales IA ni PvE.
- Retratos vectoriales generados en Compose con siluetas por familia, paletas elementales, aura, flotación y balanceo; aún requieren revisión de arte y rendimiento en dispositivos.

## Estado del backend PvP
- Existe una API FastAPI MVP con autenticación, equipos de tres criaturas, cola humana, partidas 3 contra 3, acciones validadas por servidor, heartbeat/reconexión, perfil, historial, clasificación y liquidación idempotente.
- El backend también contiene inventario, derechos de compra, misiones y pase de batalla.
- Hay pruebas automatizadas para autorización, turnos, idempotencia, equipos, resultados y reconexión.
- El cliente Android integra `PvpApiClient` para autenticación, cola humana, partidas, acciones y reconexión.
- **Pendiente:** desplegar el backend con persistencia y secretos de staging, configurar su URL HTTPS y probar partidas completas entre dos dispositivos reales.
- El MVP de servidor no equivale a un servicio público disponible ni demuestra preparación para producción.

## Límites que deben quedar claros en la beta
- La experiencia local permite colección, expediciones y progresión; Arena requiere un backend PvP accesible por HTTPS y dos personas conectadas. Los mazos se preparan en la biblioteca, pero el duelo de cartas no se activa hasta que exista contrato PvP de cartas.
- No hay modo de combate contra IA para jugadores; Arena es exclusivamente PvP entre personas reales.
- Los retratos actuales son arte de prototipo, no ilustraciones finales.
- No hay una versión firmada ni publicada en Google Play.

## Compilación candidata
El workflow Android ejecuta validación de catálogos, pruebas backend, pruebas unitarias Android y genera un APK debug de beta como artefacto temporal tras superar los pasos anteriores. Este APK no está firmado para distribución ni demuestra que el PvP esté operativo: la prueba real necesita staging HTTPS y dos dispositivos. Un estado de CI vacío o no disponible no se considera prueba de éxito.

Cuando se habilite el empaquetado, el AAB de release deberá firmarse con una clave de subida custodiada mediante GitHub Actions Secrets. Nunca se debe subir el keystore ni contraseñas al repositorio.

## Requisitos pendientes antes de una prueba cerrada/abierta en Google Play
1. Completar la integración Android con el backend desplegado y configurar HTTPS, secretos y persistencia remota.
2. Probar partidas completas entre dos dispositivos, incluyendo reconexión, abandono, errores de red y recuperación.
3. Ejecutar pruebas de concurrencia, carga, abuso y recuperación de base de datos.
4. Configurar y custodiar la clave de subida; firmar el AAB de release.
5. Instalar y probar en dispositivos reales; revisar bloqueos, consumo, accesibilidad y guardado.
6. Preparar icono definitivo, capturas, descripción, ficha y clasificación de contenido.
7. Publicar una política de privacidad accesible y completar Seguridad de datos según el comportamiento real de la app.
8. Revisar requisitos de cuenta de desarrollador, verificación y testing que muestre Play Console.
9. Subir el AAB firmado a una pista de pruebas y completar los pasos que exija Play Console.

La publicación y la creación de la pista de pruebas requieren acceso autorizado a la cuenta Play Console del titular. El repositorio no contiene credenciales de Play Console ni una clave de subida.
