# Estado de producción y preparación para Google Play

## Prototipo Android actual
- Aplicación nativa Kotlin + Jetpack Compose.
- Inicio, Bestiario, Archipiélago, Arena y Refugio.
- 30 criaturas definidas en el catálogo Android.
- Seis islas con desbloqueo por nivel.
- Evoluciones condicionadas por nivel, material y puntos PvP.
- Motor local determinista de combate 3 contra 3 por turnos.
- Seis habilidades elementales, una activación por criatura y combate con ataque, guardia y cambio.
- Arena local de prueba por turnos para dos bandos en el mismo dispositivo.
- Pruebas JUnit añadidas para tamaño de equipo, daño/alternancia de turno y uso único de habilidad.

## Límites actuales
- La Arena es una prueba local; no hay cuentas, matchmaking, servidor PvP, clasificación ni sincronización online.
- No hay todavía guardado persistente de progreso.
- La selección de equipos, obtención de criaturas y recompensas aún no forman un ciclo completo.
- El arte, efectos, animaciones y audio finales están pendientes.
- El proyecto no se ha compilado ni probado en dispositivo en esta sesión. Las pruebas están escritas, pero no se ha confirmado su ejecución.
- No existe un APK/AAB firmado ni una publicación en Google Play.

## Antes de publicar
- Ejecutar `./gradlew test` y `./gradlew assembleDebug`; resolver todos los errores.
- Instalar y probar en un dispositivo Android real.
- Implementar persistencia, selección de equipo y progresión sin recompensas de prueba.
- Construir backend autoritativo para PvP online; el cliente nunca debe decidir resultados competitivos.
- Generar Android App Bundle (.aab) firmado con una clave de subida custodiada por el propietario.
- No guardar claves, contraseñas ni tokens en Git.
- Completar ficha de tienda, icono, capturas, descripción y clasificación de contenido.
- Publicar política de privacidad y declarar correctamente los datos recopilados.
- Completar formulario de seguridad de datos y clasificación IARC.
- Verificar estabilidad, accesibilidad, permisos mínimos y consumo de batería.
- Revisar políticas vigentes de Google Play antes del envío.

La publicación requiere una cuenta Play Console del titular y su aprobación. El repositorio no contiene firma de producción ni credenciales.
