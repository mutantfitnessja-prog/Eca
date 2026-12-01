# HÉCATE PET — interfaz móvil

## Dirección visual recuperada
Reconstrucción basada en las decisiones previas del proyecto: interfaz móvil oscura, negro profundo, violeta y oro envejecido; fantasía gótica; navegación directa y tarjetas con bordes finos. El boceto gráfico original no está disponible en el repositorio consultado, por lo que esta implementación conserva la dirección y los módulos recordados, sin afirmar que sea una copia pixel a pixel.

## Estructura principal
- Cabecera de marca HÉCATE PET con símbolo lunar.
- Panel principal «Vínculo lunar» con nivel y criaturas vinculadas.
- Indicadores rápidos de nivel, puntos PvP y colección.
- Accesos a Bestiario, Archipiélago y Arena PvP.
- Navegación inferior persistente: Inicio, Bestiario, Islas, Arena y Refugio.

## Secciones
- **Inicio:** bienvenida, estado del guardián, accesos y fragmento narrativo.
- **Bestiario:** criaturas, afinidad, rareza, poder y requisitos de evolución.
- **Islas:** territorios y niveles recomendados.
- **Arena:** espacio PvP exclusivamente jugador contra jugador. El estado online se identifica como desarrollo pendiente.
- **Refugio:** progreso, mochila, incubadora y altar de evolución. Las recompensas de prueba están identificadas como simuladas.

## Reglas que la interfaz debe respetar
- Nivel máximo 100.
- Evoluciones sujetas a nivel, objeto y puntos PvP.
- No presentar combate PvE.
- No presentar puntos ni recompensas de prueba como economía online.
- Mantener textos en español y diseño legible en pantallas Android.

## Estado
La primera pasada de la interfaz Compose está integrada en `MainActivity.kt`. Es una implementación funcional de navegación y pantallas con los datos locales actuales; todavía no es una build Android verificada ni incorpora ilustración final, backend o PvP online.
