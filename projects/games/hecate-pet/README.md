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
- Catálogo local de 12 criaturas de muestra y seis líneas evolutivas.
- Seis islas con niveles recomendados.
- Modelo de progreso y curva de experiencia hasta nivel 100.
- Comprobación de requisitos de evolución: nivel, objeto, puntos PvP y criatura destino.
- Pantalla de prototipo que presenta criaturas, islas y progreso local.

**No es todavía una versión publicable:** PvP online, cuentas, sincronización, arte final, pruebas automatizadas, firma y revisión de Play Console siguen pendientes.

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
