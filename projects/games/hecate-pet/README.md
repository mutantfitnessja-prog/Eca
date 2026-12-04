# Hécate Pet

Juego Android nativo (Kotlin + Jetpack Compose), preparado para evolucionar a cliente web con un backend compartido.

## Visión de producto
- Mundo oscuro de islas.
- Mascotas/personajes coleccionables; catálogo ampliado de 150 criaturas, ampliable en futuras temporadas.
- Nivel máximo: 100.
- Combate exclusivamente PvP entre personas reales.
- Evoluciones mediante objetos y puntos PvP.
- Diseño adaptable, accesible y optimizado para móvil.

## Estado de desarrollo — beta funcional 0.3.0-beta03
- Proyecto Android y pantalla inicial Compose.
- Catálogo Kotlin local de 150 criaturas originales, con identificadores únicos y parejas evolutivas verificadas, distribuidas en seis afinidades y seis islas.
- Seed JSON separado de 30 criaturas de muestra: está marcado explícitamente como muestra y no se carga en la app; no debe confundirse con el catálogo Kotlin de 150.
- Retratos vectoriales 2D dibujados en tiempo real con siluetas por familia, rasgos y paletas elementales para el bestiario.
- Animación idle de las criaturas con flotación y balanceo sutil.
- Guardado automático local de nivel, experiencia, puntos PvP, inventario y criaturas vinculadas.
- El motor de combate local se conserva únicamente para pruebas internas automatizadas; no existe un modo de combate contra IA disponible para jugadores.
- Catálogo de 90 cartas tácticas añadido al dominio: 20 asalto, 20 guardia, 18 vínculo, 18 ritual y 14 reliquias.
- Cuatro mazos de inicio legales de 20 cartas (agresión, control, defensa y sinergia), con pruebas unitarias de integridad y composición.
- Motor y reglas de cartas disponibles para validación interna; el duelo de cartas no se ofrece como combate jugable hasta su integración PvP en servidor.
- Biblioteca de cartas Compose con búsqueda, filtros por disciplina/rareza, vista previa y selección de cuatro mazos de inicio.
- Biblioteca de cartas con búsqueda, filtros y vista previa, más un duelo de práctica local jugable contra un guardián fijo; es una simulación individual, no PvP online ni concede recompensas competitivas. La Arena de criaturas sigue siendo exclusivamente PvP entre personas reales.
- Pantalla Tienda integrada en navegación Android con catálogo, precios visibles y bloqueo explícito de compra mientras `paymentsEnabled` siga desactivado; no simula cobros.
- Bestiario con vista previa animada de la forma evolucionada y requisitos de evolución desglosados (nivel, puntos PvP y material) antes de consumir recursos.
- Retratos de criaturas con aura elemental pulsante, flotación y balanceo sutil en Compose; HUD con barras de vida animadas, feedback de daño/curación y cambios de estado.
- Seis islas con niveles recomendados y expediciones diarias con recompensas locales.
- Reclutamiento con coste de fragmentos escalado por rareza: 3 comunes, 5 raras, 8 épicas y 12 legendarias.
- Modelo de progreso y curva de experiencia hasta nivel 100.
- Comprobación de requisitos de evolución: nivel, objeto, puntos PvP y criatura destino.
- Refugio con entrenamiento diario y misión diaria persistidos por fecha.

## Backend PvP online — MVP de servidor
- API FastAPI con registro/login, tokens JWT, equipos de tres criaturas, cola entre personas, partidas 3 contra 3, acciones validadas por servidor, heartbeat/reconexión, perfil, historial, clasificación y liquidación idempotente.
- Persistencia SQLite y catálogo de servidor de 150 criaturas.
- Inventario, derechos de compra, misiones y pase de batalla con validación en servidor.
- Endpoint `/health/ready` para comprobar la conexión a la base de datos y la configuración mínima de autenticación.
- Pruebas automatizadas del flujo PvP, autorización, acciones, recompensas, reconexión, inventario y pase de batalla.

## Cliente Android ↔ PvP
- La pantalla activa `PvpOnlinePanel` utiliza `PvpApiClient` para registro/login, identidad, equipo, cola humana, estado de partida, acciones, heartbeat y reconexión.
- Sesión y URL se guardan mediante preferencias cifradas con Android Keystore; la app limpia la sesión al recibir HTTP 401.
- La Arena restaura el estado de cola al volver a abrirse, permite cancelar la búsqueda y cerrar sesión, y reutiliza el UUID de una acción si el resultado de red es incierto.
- La URL del backend se configura en la app; el servidor remoto exige HTTPS. No se incluyen secretos JWT en el APK.
- Inicio muestra estado beta y explica qué partes funcionan localmente y qué requiere servidor.
- `HecatePvpApi` es un transporte adicional; la pantalla de Arena usa `PvpApiClient`.

**Estado:** el cliente Android ya incluye la integración funcional de la Arena online en código, pero no hay evidencia todavía de partidas completas entre dos dispositivos reales ni de despliegue de staging/producción. La ejecución de GitHub Actions #1212 (commit `4f0d1259dd85d9db17bdeafc05c8dca54feaff16`, 4 de diciembre de 2026) finalizó correctamente: validación de catálogo/contrato, pruebas del backend PvP, pruebas unitarias Android, compilación del APK debug y subida del artefacto `hecate-pet-beta-debug` completadas. El APK debug incorpora el identificador `com.hecate.pet.beta` para instalar la beta en paralelo sin sustituir la instalación estable ni sus datos. La compilación correcta no sustituye la comprobación de instalación y ejecución en un móvil físico. El backend PvP sigue siendo un MVP y necesita despliegue persistente, secretos de producción, pruebas de carga/concurrencia y validación operativa. La tienda expone catálogo, inventario e historial, pero `paymentsEnabled` permanece en `false`: falta integrar un proveedor, verificar sus webhooks y configurar credenciales de producción. La ilustración 2D actual es arte vectorial de prototipo, no ilustración final. Los motores locales de criaturas y cartas quedan fuera del flujo de juego publicado; el único combate disponible en la interfaz es Arena Online contra otra persona real. El AAB de release sigue pausado hasta completar pruebas reales, tienda y pagos seguros, firma y comprobaciones de Google Play.

## Estructura
- `app/`: aplicación Android.
- `app/src/main/java/com/hecate/pet/domain/`: modelos, catálogo y progresión.
- `app/src/main/java/com/hecate/pet/network/`: cliente HTTP del backend PvP.
- `server/`: API PvP y servicios de juego.
- `docs/GAME_DESIGN.md`: reglas iniciales y sistemas.
- `docs/PVP_ONLINE_CONTRACT.md`: contrato de API, seguridad, idempotencia, reconexión y criterios de aceptación.
- `docs/ANDROID_PVP_INTEGRATION.md`: configuración y estado de la conexión Android.
- `docs/CONTENT_ROADMAP.md`: contenido y expansión.
- `docs/PLAY_RELEASE.md`: requisitos de preparación para Google Play.
- `docs/IMPROVEMENT_SPRINT_50.md`: seguimiento de 50 mejoras de calidad, seguridad, PvP y publicación.

## Compilar y probar la beta
Abrir esta carpeta como proyecto Gradle en Android Studio con Android SDK instalado. Para habilitar Arena, define `HECATE_PVP_BASE_URL` en `~/.gradle/gradle.properties` con la URL HTTPS de un backend desplegado. Ejecutar `gradle testDebugUnitTest assembleDebug` desde esta carpeta. GitHub Actions también publica un artefacto temporal `hecate-pet-beta-debug` cuando todas las pruebas pasan. Instalar el APK debug en un dispositivo Android para comprobar colección y progresión local; para Arena hacen falta dos cuentas y dos dispositivos conectados al mismo backend.

## Seguridad y juego online
El cliente nunca decide resultados competitivos ni guarda secretos. El backend valida las acciones y calcula resultados/recompensas. Para producción faltan despliegue persistente, secretos de producción, controles operativos, pruebas de carga/concurrencia y validación de partidas entre dos dispositivos. No se incluyen claves ni credenciales en el repositorio.
