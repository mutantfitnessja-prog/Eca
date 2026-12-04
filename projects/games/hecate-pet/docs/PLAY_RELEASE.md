# HÉCATE PET — preparación de beta para Google Play

## Identidad de compilación
- Paquete Android: `com.hecate.pet`.
- Versión candidata actual del módulo Android: `0.2.0-beta01` (`versionCode 2`).
- Android nativo: Kotlin + Jetpack Compose.
- SDK objetivo configurado: 36; mínimo: 26.

## Estado funcional del cliente Android
- Catálogo local documentado de 150 criaturas, seis islas y progresión hasta nivel 100.
- Inventario, fragmentos, evolución condicionada y guardado local.
- Cartas tácticas, cuatro mazos de inicio y campo de prácticas local.
- El simulador contra IA es una herramienta interna de pruebas; no es el modo final de combate para jugadores.
- Retratos vectoriales y animaciones idle de prototipo; falta arte definitivo y validación visual en dispositivos.

## Estado del backend PvP
- Existe una API FastAPI MVP con autenticación, equipos de tres criaturas, cola humana, partidas 3 contra 3, acciones validadas por servidor, heartbeat/reconexión, perfil, historial, clasificación y liquidación idempotente.
- El backend también contiene inventario, derechos de compra, misiones y pase de batalla.
- Hay pruebas automatizadas para autorización, turnos, idempotencia, equipos, resultados y reconexión.
- **Pendiente:** conectar el cliente Android a la API, desplegar el backend con persistencia y secretos de producción, y probar partidas entre dos dispositivos reales.
- El MVP de servidor no equivale a un servicio público disponible ni demuestra preparación para producción.

## Límites que deben quedar claros en la beta
- El cliente Android todavía no ofrece una experiencia PvP online completa integrada.
- La Arena local contra IA no concede puntos competitivos reales y no debe presentarse como PvP.
- Los retratos actuales son arte de prototipo, no ilustraciones finales.
- No hay una versión firmada ni publicada en Google Play.

## Compilación candidata
El repositorio contiene pruebas automatizadas para el cliente y el backend. Antes de generar un APK/AAB de distribución hay que ejecutar el workflow completo y confirmar el resultado del commit concreto. El empaquetado de release permanece pausado hasta alcanzar el hito visual/jugable 30, integrar el PvP online y validar el prototipo en dispositivos. Un estado de CI vacío o no disponible no se considera prueba de éxito.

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
