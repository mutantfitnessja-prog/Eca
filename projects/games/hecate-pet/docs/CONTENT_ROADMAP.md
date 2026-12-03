# Contenido y producción — Hécate Pet

## Catálogo Android actual
- 100 criaturas originales integradas en `StarterCatalog`, organizadas en 50 parejas de evolución.
- Seis afinidades: sombra, luna, fuego, hielo, naturaleza y tormenta.
- Seis islas integradas con nivel recomendado y desbloqueo por nivel del guardián.
- El Bestiario muestra las 100 fichas y distingue criaturas vinculadas de las aún no descubiertas.
- El perfil nuevo comienza con seis criaturas vinculadas. Las otras aparecen por descubrir; el reclutamiento consume fragmentos según rareza (3 comunes, 5 raras, 8 épicas y 12 legendarias).

Estas cifras son contenido de prototipo integrado, no el catálogo comercial final. El alcance inicial acordado es de 100 criaturas; cualquier ampliación se decidirá después de validar el balance.

## Reglas implementadas en el dominio
- Nivel máximo 100 y curva de experiencia determinista.
- Evolución comprobada con nivel, objeto, puntos PvP y destino.
- Seis islas con desbloqueo por nivel.
- Datos separados de la interfaz para facilitar balance y futura sincronización con servidor.

## Hito de producción obligatorio: nivel 30
No generar APK ni AAB hasta completar este hito. La CI ejecutará pruebas unitarias, pero no empaquetará aplicaciones.

Criterios de salida:
- Escena 2D o 3D con cámara y profundidad visual.
- Criaturas animadas en idle, desplazamiento y ataque; reacción visible al impacto y a la victoria.
- Controles táctiles responsivos.
- Combate jugable con efectos, feedback claro y transiciones fluidas.
- Rendimiento y legibilidad comprobados en un dispositivo Android real.

## Orden de producción
1. Construir el prototipo visual 2D/3D en movimiento.
2. Implementar controles táctiles y un bucle jugable de exploración y combate.
3. Añadir efectos de habilidades, impactos, estados y transiciones.
4. Validar rendimiento, legibilidad y respuesta en Android real.
5. Equilibrar habilidades, estadísticas y lore de las 100 criaturas.
6. Validar estadísticas y ventajas elementales mediante simulación.
7. Verificar captura, inventario persistente y recompensas.
8. Diseñar navegación visual del mapa y progreso por isla.
9. Crear backend autoritativo y persistencia de cuentas.
10. Implementar PvP online con matchmaking, reconexión y clasificación.

## Cartas tácticas PvP — biblioteca y práctica local integradas
### Integrado en el dominio Android
- Catálogo original de 40 cartas: 10 de asalto, 10 de guardia, 8 de vínculo, 8 de ritual y 4 reliquias.
- IDs estables, rareza, familia, coste, objetivo, efecto y descripción en español.
- Cuatro mazos de inicio: agresión, control, defensa y sinergia; cada uno contiene 20 cartas legales.
- Pruebas unitarias de cantidad, unicidad de IDs, distribución por familia, reglas de objetivos y validación de los cuatro mazos.
- El motor existente conserva mazo de 20, mano inicial de 5, robo por turno, máximo de mano 7 y energía inicial 3 con máximo 6.

### Integración actual verificada en el código
- Biblioteca Compose con cuatro mazos iniciales, filtros, búsqueda y vista previa de cartas.
- Campo de prácticas local conectado a `CardBattleEngine`, con selección de mazo, mano, coste de energía, aplicación de efectos, selección manual de objetivos y registro de resultado.
- Al cerrar turno, los rivales locales atacan de forma determinista; el escudo absorbe daño y la derrota cierra la práctica.
- La resolución de IA se limita a la práctica local; `endPracticeTurn` no modifica partidas marcadas como competitivas.
- El acceso desde la biblioteca abre el campo de prácticas y permite volver al archivo arcano.
- La práctica es local y no concede puntos PvP; todavía no representa una partida online ni la integración definitiva con la Arena competitiva.

### Próximo bloque de integración
- Convertir el campo de prácticas en una presentación 3 contra 3 con ilustraciones, animaciones de ataque e indicadores de daño.
- Persistir colección y mazos localmente con versión de esquema y recuperación ante datos inválidos.
- Integrar el sistema de cartas en el flujo competitivo común, sin crear un segundo modo de combate.
- Ejecutar simulaciones de enfrentamientos y validación en Android real.

### Balance y expansión
- Simular enfrentamientos entre los cuatro mazos de prueba y detectar cartas dominantes.
- Ajustar valores antes de crear más contenido.
- Las cartas legendarias necesitan contrajuego legible y alternativas funcionales de menor rareza.
- No permitir bucles infinitos de robo, energía, curación o activación.
- Preparar servicio de colección y mazos en backend antes del PvP online.

## Modelo comercial
- Monetización inicial solo cosmética: aspectos de criatura, marcos, reversos de cartas, efectos de entrada y animaciones de victoria.
- Pase de temporada con ruta gratuita y prémium; la ruta gratuita debe ofrecer progreso y recompensas utilizables.
- Fabricación de cartas y materiales mediante actividad del juego, sin vender cartas exclusivas de poder.
- No vender energía competitiva, estadísticas superiores ni ventajas clasificatorias.
- Mostrar precios, contenido y probabilidades de cualquier recompensa aleatoria antes de comprar.
- Medir retención, equilibrio y satisfacción antes de activar compras reales.

## Pendiente de verificación
La última ejecución registrada de GitHub Actions (2 de diciembre de 2026, ejecución 680) terminó correctamente: `gradle testDebugUnitTest` pasó. Esto acredita las pruebas unitarias en CI, no una instalación ni prueba física en Android. Siguen pendientes el PvP online autoritativo, la persistencia de mazos, el arte final, animaciones de combate, validación en dispositivos y el proceso de firma/publicación.
