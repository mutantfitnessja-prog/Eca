# Hécate Pet

Juego Android nativo (Kotlin + Jetpack Compose), preparado para evolucionar a cliente web con un backend compartido.

## Visión de producto
- Mundo oscuro de islas.
- Mascotas/personajes coleccionables; catálogo ampliado de 150 criaturas, ampliable en futuras temporadas.
- Nivel máximo: 100.
- Combate exclusivamente PvP.
- Evoluciones mediante objetos y puntos PvP.
- Diseño adaptable, accesible y optimizado para móvil.

## Estado de desarrollo — prototipo visual y jugable (objetivo: nivel 30)
- Proyecto Android y pantalla inicial Compose.
- Catálogo Kotlin local de 150 criaturas originales, con identificadores únicos y parejas evolutivas verificadas, distribuidas en seis afinidades y seis islas.
- Seed JSON separado de 30 criaturas de muestra: está marcado explícitamente como muestra y no se carga en la app; no debe confundirse con el catálogo Kotlin de 150.
- Retratos 2D dibujados en tiempo real con siluetas, rasgos y paletas elementales para el bestiario.
- Animación idle de las criaturas con flotación y balanceo sutil.
- Guardado automático local de nivel, experiencia, puntos PvP, inventario y criaturas vinculadas.
- Simulador técnico local 3 contra 3 contra una IA determinista, conservado únicamente como banco interno de pruebas del motor; no es un modo de juego final. El único modo de combate previsto para jugadores es PvP entre personas.
- Catálogo de 90 cartas tácticas añadido al dominio: 20 asalto, 20 guardia, 18 vínculo, 18 ritual y 14 reliquias.
- Cuatro mazos de inicio legales de 20 cartas (agresión, control, defensa y sinergia), con pruebas unitarias de integridad y composición.
- Motor de cartas local con mano inicial de 5, energía inicial 3, máximo de energía 6 y mano máxima 7.
- Biblioteca de cartas Compose con búsqueda, filtros por disciplina/rareza, vista previa y selección de cuatro mazos de inicio.
- Campo de prácticas local conectado al motor: inicio de duelo, mano jugable, energía, selección manual de objetivos, efectos, ataque determinista de los rivales al cerrar turno y cierre de partida.
- CI ejecuta pruebas unitarias. La generación de APK y AAB queda pausada hasta alcanzar el hito 30 y validar el prototipo visual/jugable en dispositivos.
- Seis islas con niveles recomendados y expediciones diarias con recompensas locales.
- Reclutamiento con coste de fragmentos escalado por rareza: 3 comunes, 5 raras, 8 épicas y 12 legendarias.
- Modelo de progreso y curva de experiencia hasta nivel 100.
- Comprobación de requisitos de evolución: nivel, objeto, puntos PvP y criatura destino.
- Refugio con entrenamiento diario y misión diaria persistidos por fecha.

**Estado:** prototipo en desarrollo activo. No se producirán nuevas APK ni AAB hasta alcanzar el nivel 30 de desarrollo y disponer de una experiencia 2D o 3D en movimiento validada. La ilustración 2D actual es arte vectorial de prototipo, no ilustración final. El simulador local contra IA es solo una herramienta interna de pruebas, no una modalidad de combate para jugadores; el PvP online real aún no está implementado ni concede puntos competitivos reales. Las cartas ya tienen biblioteca visual de 90 cartas, filtros por disciplina y rareza, análisis de curva de energía y equilibrio táctico por mazo, cuatro mazos de inicio rotados para incluir cartas de las expansiones y registro de combate local en Compose. Este campo sigue siendo una prueba contra objetivos controlados localmente: no es PvP online ni un sustituto de la Arena competitiva. El AAB de release aún necesita firma y validación en dispositivos antes de Google Play.

## Estructura
- `app/`: aplicación Android.
- `app/src/main/java/com/hecate/pet/domain/`: modelos, catálogo y progresión.
- `docs/GAME_DESIGN.md`: reglas iniciales y sistemas.
- `docs/PVP_ONLINE_CONTRACT.md`: contrato de API, seguridad, idempotencia, reconexión y criterios de aceptación del PvP online.
- `docs/CONTENT_ROADMAP.md`: contenido y expansión.
- `docs/PLAY_RELEASE.md`: requisitos de preparación para Google Play.

## Compilar
Abrir esta carpeta como proyecto Gradle en Android Studio con Android SDK instalado. Ejecutar la sincronización Gradle y compilar el módulo `:app`.

## Seguridad y juego online
El cliente nunca decide resultados competitivos ni guarda secretos. El PvP online requerirá API autenticada, validación de acciones en servidor, protección contra repetición y persistencia remota. No se incluyen claves ni credenciales en el repositorio.
