# Estado de producción y preparación para Google Play

## Prototipo Android actual
- Aplicación nativa Kotlin + Jetpack Compose.
- Inicio, Bestiario, Archipiélago, Arena y Refugio.
- 30 criaturas definidas en el catálogo Android, con 15 parejas evolutivas.
- Seis islas con desbloqueo por nivel.
- Nivel máximo 100 y curva de experiencia.
- Evoluciones condicionadas por nivel, material y puntos PvP.
- Guardado automático local en almacenamiento privado Android: nivel, experiencia, puntos PvP, inventario y criaturas vinculadas.
- Motor local determinista de combate 3 contra 3 por turnos.
- Seis habilidades elementales, una activación por criatura; ataque, guardia y cambio.
- Pruebas unitarias de combate añadidas para equipos, turnos, daño, guardia, habilidad única, caída y curación.

## Límites actuales
- La Arena es una prueba local; no hay cuentas, matchmaking, servidor PvP, clasificación ni sincronización online.
- La obtención de criaturas y las recompensas competitivas aún no forman un ciclo completo.
- El paquete de objetos y puntos de prueba del Refugio es una herramienta temporal de desarrollo, no una recompensa de producción.
- El arte, efectos, animaciones y audio finales están pendientes.
- El flujo de GitHub Actions está configurado para ejecutar pruebas y generar un APK debug; la compilación debe finalizar correctamente antes de considerar el APK verificado.
- No existe un APK/AAB firmado ni una publicación en Google Play.

## Antes de publicar
- Confirmar que las tareas testDebugUnitTest y assembleDebug terminan correctamente en CI.
- Instalar y probar el APK en un dispositivo Android real.
- Implementar obtención de criaturas, recompensas PvP y selección/gestión de equipos sin ayudas de prueba.
- Implementar backend autoritativo para PvP online; el cliente nunca debe decidir resultados competitivos.
- Generar Android App Bundle (.aab) firmado con una clave de subida custodiada por el propietario.
- No guardar claves, contraseñas ni tokens en Git.
- Completar ficha de tienda, icono, capturas, descripción y clasificación de contenido.
- Publicar política de privacidad y declarar correctamente los datos recopilados.
- Completar formulario de seguridad de datos y clasificación IARC.
- Verificar estabilidad, accesibilidad, permisos mínimos y consumo de batería.
- Revisar políticas vigentes de Google Play antes del envío.

La publicación requiere una cuenta Play Console del titular y su aprobación. El repositorio no contiene firma de producción ni credenciales.
