# HÉCATE PET — plan de integración de recursos CC0

Rama de trabajo: `assets/cc0-visual-upgrade`

## Objetivo visual

Mantener la identidad propia de HÉCATE PET: fantasía oscura, negro volcánico, violeta lunar y oro envejecido. Los paquetes externos se usan como materia prima visual, no como sustituto de la identidad del juego. Aplicar una corrección de color y un tratamiento común (sombras violeta, brillos oro, contornos y partículas) para unificar los recursos.

## Recursos seleccionados

| Uso en HÉCATE PET | Recurso | Licencia declarada | Integración prevista |
|---|---|---|---|
| Criaturas de combate y jefes | [Fantasy Creatures Bundle — PulsarCP](https://pulsarcp.itch.io/fantasy-creatures) | CC0, comercial, sin atribución obligatoria | Dragón para jefe ígneo; gólem para guardián de isla; zorro espiritual para mascota/evolución; medusa abisal para criatura acuática. Elegir variantes Void, Shadow, Gold y Aether. |
| HUD, botones y paneles | [Kenney UI Pack](https://kenney.nl/assets/ui-pack) | CC0 | Paneles, botones, barras de vida/energía, selectores y controles táctiles. Aplicar tintado violeta/oro en runtime. |
| Terreno y utilería RPG | [Kenney Roguelike/RPG Pack](https://kenney.nl/assets/roguelike-rpg) | Confirmar licencia CC0 en la ficha individual antes de incorporar | Prototipos de islas, caminos, interiores y objetos; no mezclar tiles con otra perspectiva sin adaptación. |
| Recursos alternativos | [Foozle — colección de assets](https://foozlecc.itch.io/) | El autor indica dominio público para la colección; verificar la ficha de cada pack | Solo incorporar packs cuya página individual confirme licencia compatible y que encajen con la perspectiva elegida. |
| Exploración de recursos adicionales | [itch.io — Fantasy + CC0](https://itch.io/game-assets/new-and-popular/free/tag-cc0/tag-fantasy) | Filtrar por CC0 y revisar cada ficha | Efectos, fondos, iconos, música y objetos faltantes. |

## Reglas de licencia y calidad

1. Descargar desde la página original del autor; no usar re-subidas de terceros.
2. Guardar junto a cada paquete su LICENSE/README original, URL, autor, fecha de descarga y hash SHA-256.
3. Confirmar que cada archivo del paquete está cubierto por CC0; no asumir que todo el contenido de una colección comparte licencia.
4. No incorporar fuentes, marcas, personajes ni material de terceros que no esté cubierto por la licencia.
5. Conservar los originales intactos en `assets/third_party/<pack-id>/`; generar copias optimizadas en `assets/game/`.
6. Comprimir texturas, limitar tamaños para móviles y usar spritesheets/atlas cuando sea posible.
7. Si el recurso no encaja con la estética o perspectiva del juego, no incluirlo solo por ser gratuito.

## Mapa de integración

- `assets/third_party/`: paquetes originales y licencias.
- `assets/game/creatures/`: spritesheets y atlas normalizados.
- `assets/game/ui/`: paneles, botones e iconos adaptados.
- `assets/game/islands/`: tilesets y elementos de escenario.
- `assets/game/vfx/`: impactos, magia, aura, partículas y transiciones.
- `assets/game/audio/`: efectos y música con licencia verificada.
- `docs/THIRD_PARTY_ASSETS.md`: inventario, autores, licencias y hashes.

## Integración técnica

- Mantener un atlas por familia de animaciones y un manifiesto JSON con nombre, dimensiones, FPS, loop y punto de apoyo.
- Animaciones mínimas para criaturas: idle, ataque, daño y caída; reutilizar animaciones extra cuando existan.
- El renderizador debe cargar los atlas desde rutas locales empaquetadas, sin depender de CDN ni de conexión para jugar.
- HUD: usar paneles con bordes de 9 cortes (9-slice) cuando el formato lo permita; preservar esquinas y no estirar el arte.
- Añadir fallback visual propio si falta un archivo para evitar pantallas vacías.
- Comprobar memoria, tiempos de carga y fluidez en Android de gama media.

## Estado de esta rama

- [x] Investigación de fuentes y licencias declaradas.
- [x] Selección inicial de paquetes y asignación a sistemas del juego.
- [x] Plan de estructura e integración documentado.
- [ ] Descarga de los archivos binarios originales.
- [ ] Verificación de licencias incluidas y hashes.
- [ ] Conversión de atlas, optimización y tintado HÉCATE.
- [ ] Integración en pantallas y combate.
- [ ] Prueba visual y rendimiento Android/web.

**Importante:** este documento prepara la integración y evita licencias dudosas; no afirma que los archivos gráficos ya estén descargados o incorporados al ejecutable.
