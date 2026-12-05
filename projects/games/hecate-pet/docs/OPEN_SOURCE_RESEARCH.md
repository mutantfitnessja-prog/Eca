# Investigación de juegos y recursos reutilizables para HÉCATE PET

Fecha de revisión: 5 de diciembre de 2026.

Este documento separa patrones de diseño aprovechables de código y arte que no se pueden incorporar sin revisar sus licencias. HÉCATE PET mantiene identidad, criaturas, nombres, interfaz y reglas propias.

## Referencias estudiadas

| Proyecto/recurso | Qué aporta como referencia | Licencia y decisión |
|---|---|---|
| Tuxemon — https://github.com/Tuxemon/Tuxemon | RPG de criaturas con contenido en JSON, mapas editables, técnicas, objetos y herramientas de depuración. Su README publica 393 monstruos, 274 técnicas y 223 objetos. | GPL-3.0. Estudiar ideas y estructura; no copiar código ni integrar recursos del proyecto en el cliente propietario sin una decisión explícita de relicenciar y cumplir GPL. |
| GuardianMonsters — https://github.com/lucidtanooki/guardian_monsters | Referencia Android/libGDX, mapas Tiled, inventario, habilidades, elementos, animaciones y equipos 3 contra 3. | Código Apache-2.0; arte CC-BY-3.0 y componentes de terceros con avisos propios. No importar arte sin atribución y revisión de cada aviso. |
| Kenney — https://kenney.nl/support | Biblioteca de sprites, interfaz, iconos, escenarios y audio apta para prototipos y producción comercial. | Los recursos individuales publicados por Kenney usan CC0; conservar el archivo de licencia del paquete descargado y no usar el logotipo de Kenney como marca del juego. |
| Catálogo CC0 de packs — https://github.com/GeorgeQLe/assets-2d-castle | Referencia de paquetes 2D medievales y de mazmorras organizados con manifiesto y licencia. | El repositorio declara CC0 para sus recursos Kenney. Verificar el archivo de licencia y la procedencia de cada paquete antes de distribuirlo. |

Fuentes:
- Tuxemon: https://github.com/Tuxemon/Tuxemon
- GuardianMonsters: https://github.com/lucidtanooki/guardian_monsters
- Kenney: https://kenney.nl/support
- Catálogo CC0: https://github.com/GeorgeQLe/assets-2d-castle

## Patrones que adoptamos para el diseño propio

1. **Contenido declarativo:** criaturas, habilidades, objetos, evoluciones y cartas deben tener IDs estables y datos versionados, separados de la presentación.
2. **Herramientas de autoría:** validar automáticamente IDs duplicados, referencias de evolución inexistentes, costes negativos, objetivos inválidos y afinidades no reconocidas.
3. **Combate autoritativo:** el cliente presenta animaciones y predice únicamente la interfaz; el servidor decide legalidad, orden, daño, estados, resultado y recompensas.
4. **Registro de eventos:** guardar acciones aceptadas y resultado de cada turno para depuración, soporte y reproducción determinista de errores.
5. **Accesibilidad y lectura:** estados, costes, turnos y daño deben comunicarse con texto/iconos además del color; animaciones no deben ocultar información crítica.
6. **Arte por capas:** separar retrato, silueta, aura, efectos y escenario para poder animar sin duplicar ilustraciones.
7. **Rendimiento Android:** priorizar sprites optimizados, atlas, caché y animaciones ligeras; medir memoria y FPS en dispositivos reales antes de ampliar efectos.

## Límites de integración

- No copiar personajes, nombres, mapas, música, sprites ni textos de juegos comerciales o de proyectos con licencia incompatible.
- GPL-3.0 no es una licencia de dominio público: integrar código GPL en un producto distribuido puede imponer obligaciones de distribución del código correspondiente.
- CC-BY requiere atribución y conservar avisos; Apache-2.0 requiere conservar avisos/licencia y atender sus condiciones.
- CC0 es la vía preferida para recursos externos de prototipo, pero cada paquete debe incluirse con su licencia y procedencia en el repositorio.
- No añadir paquetes grandes ni dependencias de motor a la app nativa sin una prueba de tamaño, rendimiento y compatibilidad.

## Próximas aplicaciones técnicas

- [ ] Crear un manifiesto de recursos con asset_id, ruta, autor, URL de origen, licencia y checksum.
- [ ] Incorporar solo un pequeño paquete CC0 de interfaz/escenario tras comprobar visualmente cada archivo y su licencia.
- [ ] Añadir validador automático de los datos de criaturas, evoluciones y habilidades.
- [ ] Generar fichas y balance desde los mismos datos, evitando duplicar valores en UI y servidor.
- [ ] Añadir pruebas deterministas de turnos, efectos, desconexión y liquidación competitiva.
- [ ] Medir la arena en Android físico y sustituir progresivamente los retratos vectoriales de prototipo por arte original final.

**Estado:** investigación de referencias completada. Este documento no afirma que los recursos externos estén descargados ni integrados en el APK. Las integraciones se marcarán como terminadas únicamente después de incorporar archivos con licencia, pruebas y revisión visual.

## Primer paquete visual seleccionado para la siguiente integración

- **Kenney Roguelike/RPG Pack**: https://kenney.nl/assets/roguelike-rpg-pack
- Uso previsto: prototipo de terreno, interiores, mobiliario y elementos de interfaz de las islas.
- La ficha del paquete declara licencia Creative Commons CC0. La integración queda condicionada a descargar el paquete individual, conservar su archivo de licencia y revisar los PNG antes de incorporarlos.
- Se descarta como requisito el bundle All-in-1 de itch.io: es una descarga agrupada de pago y no hace falta para empezar con paquetes individuales gratuitos.
- No se importarán sprites pixel-art directamente en retratos de criaturas: primero se usarán para escenarios/props, manteniendo el estilo original de HÉCATE en personajes y criaturas.
- La CI ya ejecuta `scripts/validate_asset_manifest.py`; cada recurso externo futuro deberá incluir ID, ruta, URL de origen, licencia, autor, SHA-256 y atribución cuando corresponda.

**Integración visual:** pendiente de incorporar archivos reales del paquete. El manifiesto vacío es intencional y evita afirmar que ya hay assets externos dentro del APK.
