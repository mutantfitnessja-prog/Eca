# Contenido y producción — Hécate Pet

## Catálogo Android actual
- 30 criaturas originales integradas en `StarterCatalog`, organizadas en 15 parejas de evolución.
- Seis afinidades: sombra, luna, fuego, hielo, naturaleza y tormenta.
- Seis islas integradas con nivel recomendado y desbloqueo por nivel del guardián.
- El Bestiario muestra las 30 fichas y distingue criaturas vinculadas de las aún no descubiertas.
- El perfil nuevo comienza con seis criaturas vinculadas. Las otras aparecen como entradas por descubrir; todavía no existe un sistema real de captura/recompensas.

Estas cifras son contenido de prototipo integrado, no el catálogo comercial final. La meta de producción sigue siendo superar las 500 criaturas originales.

## Reglas implementadas en el dominio
- Nivel máximo 100.
- Curva de experiencia determinista.
- Evolución comprobada con nivel, objeto, puntos PvP y destino de evolución.
- Las islas muestran su estado bloqueado/desbloqueado según el nivel del jugador.
- Datos separados de la interfaz para facilitar balance y futura sincronización con servidor.

## Orden de producción
1. Completar fichas de habilidades, estadísticas y lore de las primeras 30 criaturas.
2. Validar estadísticas y ventajas elementales mediante simulación y pruebas automatizadas.
3. Implementar captura/obtención de criaturas, inventario persistente y recompensas verificadas.
4. Diseñar navegación visual del mapa con rutas, puntos de interés y progreso por isla.
5. Crear backend autoritativo y persistencia de cuentas.
6. Implementar PvP asíncrono y después partidas en tiempo real si las pruebas lo justifican.
7. Expandir el catálogo en lotes revisados hasta superar 500 criaturas.

No generar criaturas de relleno para alcanzar una cifra: cada una necesita identidad, rol, estadísticas, habilidades y evolución coherentes.

## Pendiente de verificación
La compilación Gradle y las pruebas en dispositivo aún no se han ejecutado en esta sesión. El PvP online, la persistencia, la captura real, el arte final y las animaciones siguen pendientes.
