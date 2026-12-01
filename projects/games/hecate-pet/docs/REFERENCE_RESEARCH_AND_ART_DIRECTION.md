# HÉCATE PET — investigación de referencias y dirección artística

Fecha: 2026-12-01

## Objetivo
Crear un RPG original de colección, vínculo y evolución de criaturas, con islas oscuras y combate exclusivamente PvP. Las referencias sirven para estudiar patrones de diseño y tecnología; no se copian personajes, nombres, mapas, código no compatible, sonidos, modelos, animaciones ni interfaces protegidas.

## Referencias estudiadas

| Referencia | Qué estudiar | Límite / decisión |
|---|---|---|
| World of Warcraft / Warcraft Rumble | Siluetas reconocibles, poses exageradas, ataques legibles en pantalla móvil, anticipación e impacto, personalidad en animaciones de victoria y evolución | Inspiración de lenguaje visual; crear anatomías, vestuario, efectos y animaciones originales |
| GuardianMonsters | Estructura de criaturas, inventario, habilidades, mapas y animaciones de batalla. Código Apache-2.0; arte CC BY-3.0 | No incorporar arte sin atribución y comprobación de cada recurso y dependencia |
| Godosters | Plantilla Godot para coleccionismo, datos editables y motor de combate. Licencia MIT | Proyecto joven/en desarrollo; evaluar estabilidad antes de adoptarlo como base |
| Project Boki | Crianza, personalidad de criaturas, islas flotantes y PvP | GPL-3.0; no copiar código si se pretende mantener el juego cerrado/comercial sin asumir sus obligaciones |
| Freedom Hunter | Referencia técnica para multijugador y exportación Android con Godot | Proyecto limitado; estudiar arquitectura, no asumir que está listo para producción |
| libGDX | Alternativa madura para Android y navegador, licencia Apache-2.0 | Evaluar si se decide conservar el ecosistema Kotlin/Java |

## Dirección artística propia

- Género visual: fantasía gótica oscura, agresiva y elegante; no gore explícito.
- Paleta: negro obsidiana, violeta profundo, plata lunar, oro envejecido y acentos elementales.
- Criaturas: siluetas asimétricas, cuernos, placas óseas, pelaje desgarrado, ojos luminosos y materiales diferenciados.
- Evolución: cada etapa cambia claramente la silueta, postura, armadura natural, aura y animación de entrada.
- Efectos: partículas de ceniza, humo volumétrico ligero, runas, grietas de energía y estelas elementales.
- UI: paneles de piedra oscura y metal envejecido, tipografía legible en móvil y botones táctiles grandes.

## Paquete mínimo de animaciones por criatura

1. Idle: respiración, mirada y movimiento secundario.
2. Move: locomoción en 4/8 direcciones según cámara.
3. Attack wind-up: anticipación legible.
4. Attack: golpe principal con silueta clara.
5. Impact: reacción breve del objetivo.
6. Skill: animación distintiva más VFX elemental.
7. Hit / stagger: daño recibido y desequilibrio.
8. Victory: pose de dominio.
9. Defeat: caída o retirada no gráfica.
10. Evolution: transformación en fases, destello y pose final.

Regla de legibilidad móvil: el jugador debe reconocer criatura y acción en una mirada; priorizar silueta, poses exageradas, movimiento amplio y contraste de color. No llenar la pantalla de partículas que oculten el combate.

## Decisión técnica recomendada

La pantalla Compose actual sirve como prototipo de menús y reglas, pero no es una base adecuada para animación de criaturas en tiempo real. Para el juego visual recomendamos evaluar una migración del cliente de juego a Godot 4, conservando los modelos de dominio y las reglas de progresión como especificación. Godot permite un cliente Android y una futura exportación web desde una misma base. Antes de migrar se debe crear una escena de prueba con una criatura, esqueleto, idle, ataque y efecto elemental, y medir rendimiento en un Android real.

Godosters puede acelerar el prototipo de combate y datos, pero está en desarrollo y no debe asumirse listo para producción. GuardianMonsters es una referencia útil de inventario/animación, aunque su tecnología es libGDX y su arte tiene licencia separada. Project Boki se estudia como diseño, no como base de código por su GPL-3.0.

## Plan de prototipo visual

- Prototipo 1: Lobo Umbrío, criatura original, vista 3/4, silueta grande y placas negras.
- Animaciones iniciales: idle, carrera, mordida con anticipación, impacto, aullido de victoria y transformación a Alfa de la Penumbra.
- VFX: arco violeta oscuro, humo y fragmentos de sombra; mantener el centro de la acción despejado.
- Entrega técnica: escena reproducible en Godot, archivos fuente editables y lista de licencias de todos los recursos.
- No incorporar APK de terceros. Para aprender, usar repositorios fuente y builds de demostración verificables; nunca instalar APK desconocidos en el dispositivo del usuario.

## Licencias y atribución

Antes de incorporar cualquier archivo externo, registrar origen, autor, licencia, versión, cambios realizados y atribución requerida en `THIRD_PARTY_NOTICES.md`. No usar recursos sin licencia clara. No descargar ni redistribuir APK comerciales de otros juegos.
