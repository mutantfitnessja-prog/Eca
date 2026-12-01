# Contenido y producción — Hécate Pet

## Catálogo Android actual
- 100 criaturas originales integradas en `StarterCatalog`, organizadas en 50 parejas de evolución.
- Seis afinidades: sombra, luna, fuego, hielo, naturaleza y tormenta.
- Seis islas integradas con nivel recomendado y desbloqueo por nivel del guardián.
- El Bestiario debe mostrar las 100 fichas y distingue criaturas vinculadas de las aún no descubiertas.
- El perfil nuevo comienza con seis criaturas vinculadas. Las otras aparecen como entradas por descubrir; el reclutamiento consume fragmentos según rareza (3 comunes, 5 raras, 8 épicas y 12 legendarias); la integración completa de recompensas de expedición debe verificarse.

Estas cifras son contenido de prototipo integrado, no el catálogo comercial final. El alcance inicial acordado es de 100 criaturas; cualquier ampliación se decidirá después de validar el balance.

## Reglas implementadas en el dominio
- Nivel máximo 100.
- Curva de experiencia determinista.
- Evolución comprobada con nivel, objeto, puntos PvP y destino de evolución.
- Las islas muestran su estado bloqueado/desbloqueado según el nivel del jugador.
- Datos separados de la interfaz para facilitar balance y futura sincronización con servidor.

## Hito de producción obligatorio: nivel 30\nNo generar APK ni AAB antes de completar este hito. La CI ejecutará pruebas unitarias, pero no empaquetará aplicaciones.\n\nCriterios de salida del nivel 30:\n- Escena 2D o 3D con cámara y profundidad visual.\n- Criaturas animadas en idle, desplazamiento y ataque; reacción visible al impacto y a la victoria.\n- Controles táctiles responsivos para explorar e interactuar.\n- Combate jugable con efectos, feedback claro y transiciones fluidas.\n- Rendimiento y legibilidad comprobados en un dispositivo Android real.\n\n## Orden de producción
1. Construir el prototipo visual 2D/3D en movimiento: escena, cámara, locomoción y animaciones de criaturas.\n2. Implementar controles táctiles y un bucle jugable de exploración y combate.\n3. Añadir efectos de habilidades, impactos, estados y transiciones de victoria/derrota.\n4. Validar rendimiento, legibilidad y respuesta en Android real.\n5. Completar y equilibrar fichas de habilidades, estadísticas y lore de las 100 criaturas.
6. Validar estadísticas y ventajas elementales mediante simulación y pruebas automatizadas.
7. Implementar captura/obtención de criaturas, inventario persistente y recompensas verificadas.
8. Diseñar navegación visual del mapa con rutas, puntos de interés y progreso por isla.
9. Crear backend autoritativo y persistencia de cuentas.
10. Implementar PvP asíncrono y después partidas en tiempo real si las pruebas lo justifican.
11. Mantener el catálogo inicial en 100 criaturas y ampliar solo tras validar métricas de juego.

No generar criaturas de relleno para alcanzar una cifra: cada una necesita identidad, rol, estadísticas, habilidades y evolución coherentes.

## Pendiente de verificación
La compilación Gradle y las pruebas en dispositivo aún no se han ejecutado en esta sesión. El PvP online, la persistencia, la captura real, el arte final y las animaciones siguen pendientes.
