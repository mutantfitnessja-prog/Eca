# Hécate Pet

Juego Android nativo (Kotlin + Jetpack Compose), preparado para evolucionar a cliente web con un backend compartido.

## Visión de producto
- Mundo oscuro de islas.
- Mascotas/personajes coleccionables; catálogo escalable con objetivo de más de 500.
- Nivel máximo: 100.
- Combate exclusivamente PvP.
- Evoluciones mediante objetos y puntos PvP.
- Diseño adaptable, accesible y optimizado para móvil.

## Estado de desarrollo — 0.2.0
- Proyecto Android y pantalla inicial Compose.
- Catálogo local de 30 criaturas originales en seis afinidades y seis islas.
- Retratos 2D dibujados en tiempo real con siluetas, rasgos y paletas elementales para el bestiario.
- Animación idle de las criaturas con flotación y balanceo sutil.
- Guardado automático local en Android de nivel, experiencia, puntos PvP, inventario y criaturas vinculadas mediante almacenamiento privado de la app.
- Arena local de prueba 3 contra 3 por turnos con habilidades, guardia y cambios.
- Flujo CI para ejecutar pruebas y compilar un APK debug descargable desde GitHub Actions.
- Seis islas con niveles recomendados.
- Modelo de progreso y curva de experiencia hasta nivel 100.
- Comprobación de requisitos de evolución: nivel, objeto, puntos PvP y criatura destino.
- Pantalla de prototipo que presenta criaturas, islas y progreso local.

**Estado:** prototipo Android en desarrollo. El progreso y el equipo se guardan automáticamente en el almacenamiento privado del dispositivo. La ilustración 2D actual es arte vectorial de prototipo dibujado por la app, no ilustración final. El combate sigue siendo local y no representa PvP online. La compilación automática se ha configurado, pero todavía debe completarse correctamente para confirmar el APK.

## Estructura
- `app/`: aplicación Android.
- `app/src/main/java/com/hecate/pet/domain/`: modelos, catálogo y progresión.
- `docs/GAME_DESIGN.md`: reglas iniciales y sistemas.
- `docs/CONTENT_ROADMAP.md`: contenido y expansión del catálogo.
- `docs/PLAY_RELEASE.md`: requisitos de preparación para Google Play.

## Compilar
Abrir esta carpeta como proyecto Gradle en Android Studio con Android SDK instalado. Ejecutar la sincronización Gradle y compilar el módulo `:app`.

## Seguridad y juego online
El cliente nunca decide resultados competitivos ni guarda secretos. El PvP online requerirá API autenticada, validación de acciones en servidor, protección contra repetición y persistencia remota. No se incluyen claves ni credenciales en el repositorio.
