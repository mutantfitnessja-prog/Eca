# Hécate Pet

Juego Android nativo (Kotlin + Jetpack Compose), preparado para evolucionar a cliente web con un backend compartido.

## Visión de producto
- Mundo oscuro de islas.
- Mascotas/personajes coleccionables; catálogo escalable con objetivo de más de 500.
- Nivel máximo: 100.
- Combate exclusivamente PvP.
- Evoluciones mediante objetos y puntos PvP.
- Diseño adaptable, accesible y optimizado para móvil.

## Estado de desarrollo — prototipo ampliado
- Proyecto Android y pantalla inicial Compose.
- Catálogo local ampliado a 72 criaturas originales, con identificadores únicos y parejas evolutivas verificadas, distribuidas en seis afinidades y seis islas.
- Retratos 2D dibujados en tiempo real con siluetas, rasgos y paletas elementales para el bestiario.
- Animación idle de las criaturas con flotación y balanceo sutil.
- Guardado automático local en Android de nivel, experiencia, puntos PvP, inventario y criaturas vinculadas mediante almacenamiento privado de la app.
- Arena individual local 3 contra 3 por turnos contra una IA rival determinista; incluye habilidades, guardia, cambios y pruebas unitarias de decisiones.
- Integración continua para ejecutar pruebas unitarias en cada cambio. La generación del APK queda desactivada en pushes y solo se ejecuta manualmente cuando se decida cerrar una tanda de desarrollo.
- Seis islas con niveles recomendados y expediciones diarias que entregan experiencia y fragmentos persistidos en el inventario.
- Motor de descubrimiento por afinidad de isla y rareza (60 % común, 28 % rara, 10 % épica y 2 % legendaria), con exclusión de criaturas ya vinculadas; pendiente de integración completa en el flujo de expediciones.
- Modelo de progreso y curva de experiencia hasta nivel 100.
- Comprobación de requisitos de evolución: nivel, objeto, puntos PvP y criatura destino.
- Refugio con entrenamiento diario (+50 XP) y misión diaria (+35 XP y material de evolución), con reclamaciones persistidas por fecha.
- Pruebas de integridad del catálogo, referencias evolutivas y política de IA rival.

**Estado:** prototipo Android en desarrollo activo. El progreso y el equipo se guardan automáticamente en el almacenamiento privado del dispositivo. La ilustración 2D actual es arte vectorial de prototipo dibujado por la app, no ilustración final. La Arena actual es combate individual contra IA local; no es PvP online ni concede puntos competitivos reales. No se generarán APK durante las tandas largas de desarrollo: primero se completarán los sistemas y sus pruebas, y la compilación se lanzará manualmente al cerrar una versión candidata.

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
