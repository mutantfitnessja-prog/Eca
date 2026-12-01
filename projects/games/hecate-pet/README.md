# Hécate Pet

Juego Android nativo (Kotlin + Jetpack Compose), preparado para evolucionar a cliente web con un backend compartido.

## Visión de producto
- Mundo oscuro de islas.
- Mascotas/personajes coleccionables; catálogo escalable con objetivo de más de 500.
- Nivel máximo: 100.
- Combate exclusivamente PvP.
- Evoluciones mediante objetos y puntos PvP.
- Diseño adaptable, accesible y optimizado para móvil.

## Estado
**Prototipo técnico inicial. No es todavía una versión publicable ni contiene PvP online real.**

## Estructura
- `app/`: aplicación Android.
- `docs/GAME_DESIGN.md`: reglas iniciales y sistemas.
- `docs/PLAY_RELEASE.md`: requisitos de preparación para Google Play.

## Compilar
Abrir esta carpeta como proyecto Gradle en Android Studio con Android SDK instalado. Ejecutar la configuración Gradle y compilar el módulo `:app`.

## Seguridad y juego online
El cliente nunca decide resultados competitivos ni guarda secretos. El PvP online requerirá API autenticada, validación de turnos en servidor, protección contra repetición y persistencia remota. No se incluyen claves ni credenciales en el repositorio.
