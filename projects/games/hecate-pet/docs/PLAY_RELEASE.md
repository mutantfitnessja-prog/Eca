# HÉCATE PET — preparación de beta para Google Play

## Identidad de compilación
- Paquete Android: `com.hecate.pet`.
- Versión candidata: `0.2.0-beta01` (`versionCode 2`).
- Android nativo: Kotlin + Jetpack Compose.
- SDK objetivo configurado: 36; mínimo: 26.

## Estado funcional comprobado en el repositorio
- Catálogo local de 100 criaturas con identificadores únicos.
- Seis islas, desbloqueos por nivel, expediciones y guardianes.
- Progresión hasta nivel 100, inventario, fragmentos y evolución condicionada.
- Guardado local privado y recompensas diarias protegidas contra reclamaciones repetidas.
- Combate local 3 contra 3 por turnos contra IA.
- Pruebas unitarias ejecutadas en CI.

## Límites que deben quedar claros en la beta
- No hay cuentas, matchmaking, servidor, clasificación ni PvP online.
- La Arena es local contra IA; no concede puntos competitivos reales.
- Los retratos son arte vectorial de prototipo generado por la app, no ilustraciones finales.
- No hay backend ni sincronización entre dispositivos.
- No existe todavía una versión firmada o publicada en Google Play.

## Compilación candidata
El workflow de GitHub Actions ejecuta las pruebas en cada push. Al ejecutarlo manualmente desde Actions, genera:
- APK debug para instalación y pruebas internas.
- Android App Bundle release (`.aab`) como candidato técnico de Play.

El AAB generado por este workflow **no está firmado**. No se puede subir a Play Console hasta configurar una clave de subida y la firma de release de forma segura mediante GitHub Actions Secrets. Nunca se debe subir el keystore ni contraseñas al repositorio.

## Requisitos pendientes antes de una prueba cerrada/abierta en Google Play
1. Configurar y custodiar la clave de subida; firmar el AAB de release.
2. Instalar y probar en dispositivos reales; revisar bloqueos, consumo, accesibilidad y guardado.
3. Preparar icono definitivo, capturas, descripción, ficha y clasificación de contenido.
4. Publicar una política de privacidad accesible y completar Seguridad de datos según el comportamiento real de la app.
5. Revisar requisitos de cuenta de desarrollador, verificación y testing que muestre Play Console.
6. Subir el AAB firmado a una pista de pruebas y completar los pasos que exija Play Console.

La publicación y la creación de la pista de pruebas requieren acceso autorizado a la cuenta Play Console del titular. El repositorio no contiene credenciales de Play Console ni una clave de subida.
