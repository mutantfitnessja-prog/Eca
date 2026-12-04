# HÉCATE PET — dirección de combate, arte y negocio

Estado: especificación aprobada por el propietario el 5 de diciembre de 2026. Esta dirección sustituye cualquier diseño de combate anterior que no encaje con ella.

## 1. Modos de combate

HÉCATE PET solo ofrecerá combate competitivo PvP entre personas reales:

- **Duelo 1v1:** cada jugador registra un equipo de una criatura.
- **Escuadrón 3v3:** cada jugador registra un equipo de tres criaturas.
- No habrá campaña PvE, enemigos controlados por IA, guardián de práctica ni colas contra bots como modos para jugadores. Los simuladores locales solo podrán existir como herramientas de desarrollo no accesibles desde el producto.
- Cada modo tendrá cola, reglas de composición, clasificación y emparejamiento propios. El MMR y las recompensas competitivas se separarán por modo para evitar que jugar uno altere injustamente el rango del otro.
- Las acciones, turnos, temporizadores, reconexiones, abandono y liquidación de resultados serán autoritativos en el servidor.
- La selección de equipo debe validar propiedad, elegibilidad, duplicados y estado de cada criatura.

### Reglas de equipo

| Regla | 1v1 | 3v3 |
|---|---:|---:|
| Criaturas por equipo | 1 | 3 |
| Cola y MMR | Independientes | Independientes |
| Rival | Persona real | Persona real |
| Recompensas | Según resultado y límites diarios/semanales | Según resultado y límites diarios/semanales |

El límite de nivel de las criaturas continúa siendo 100. Las evoluciones requieren materiales y progreso PvP, con reglas visibles antes de consumir recursos.

## 2. Dirección visual: cartas de fantasía premium

- Referencia de lenguaje visual: cartas coleccionables de fantasía de alta calidad, con marcos ornamentales, ilustración protagonista, nombre, afinidad, rareza, estadísticas y habilidades legibles.
- Paleta: obsidiana y negro, violeta lunar, plata y acentos oro.
- KRON debe conservar su identidad visual: lobo oscuro con detalles plateados y ojos violetas.
- Las ilustraciones, símbolos, nombres, marcos y efectos serán originales de HÉCATE PET. La referencia a Magic es únicamente de presentación y calidad; no se copiarán cartas, ilustraciones, logotipos, textos ni diseños protegidos.
- Animación mínima y eficiente: brillo de rareza, pulso de aura, destello de habilidad, sacudida breve de impacto y transición de evolución. Debe existir una preferencia para reducir movimiento y un modo de bajo consumo.
- Prioridad Android: lectura clara en pantalla pequeña, carga progresiva de imágenes y recursos comprimidos.

## 3. Modelo de negocio inspirado en juegos de criaturas coleccionables

La inspiración en Axie se limita al bucle de colección, propiedad dentro del juego, construcción de equipos, progresión y economía de objetos. HÉCATE PET no copiará sus activos, marca, código ni economía.

### Fuentes de ingresos propuestas

1. **Cosméticos directos:** aspectos, marcos de carta, reversos, estelas, emblemas, efectos de entrada y gestos.
2. **Pase de temporada:** ruta gratuita y ruta prémium con recompensas cosméticas y materiales no exclusivos competitivamente.
3. **Criaturas y cartas de colección:** ofertas transparentes con precio y contenido definidos; las criaturas competitivas se podrán obtener también jugando.
4. **Mercado entre jugadores (fase posterior):** solo después de implementar custodia segura, historial de propiedad, prevención de fraude, moderación, comisiones transparentes y revisión legal/fiscal. No se anunciará como disponible antes de probarlo.
5. **Eventos y temporadas:** recompensas por participación y clasificación, sin exigir pagos para competir.

### Juego justo y protección del jugador

- No vender poder competitivo exclusivo ni ventajas que rompan el equilibrio PvP.
- No vender puntos de clasificación ni victorias.
- No habilitar sobres aleatorios de pago en el lanzamiento. Si se estudian en el futuro, requerirán probabilidades visibles, controles de gasto y revisión de normativa y políticas de tienda antes de implementarse.
- No introducir criptomonedas, NFT ni promesas de rentabilidad.
- Mantener precios en EUR y mostrar el coste total antes de confirmar.
- Las compras deben verificarse en servidor y entregarse de forma idempotente; nunca conceder objetos por una simple respuesta del cliente.
- No activar pagos hasta completar Google Play Billing, validación de recibos en servidor, reembolsos/revocaciones y pruebas de extremo a extremo.

## 4. Fases de implementación

1. Separar el modelo de partida y las colas para soportar 1v1 y 3v3, manteniendo migración segura de partidas 3v3 existentes.
2. Añadir pruebas de API para composición, emparejamiento, turnos, desconexión, reconexión, abandono, MMR y recompensas independientes por modo.
3. Actualizar Android: selector 1v1/3v3, equipos con tamaños correctos, cartas premium y pantalla de resultado.
4. Sustituir gradualmente los retratos vectoriales provisionales por ilustraciones originales optimizadas; conservar placeholders funcionales hasta que cada arte esté aprobado.
5. Definir economía, sinks/faucets, límites, precios y temporadas con simulaciones de inflación y abuso antes de activar comercio.
6. Implementar compras verificadas y, mucho después, evaluar el mercado jugador a jugador.
7. Validar en dos o más dispositivos Android reales y en staging HTTPS antes de anunciar PvP online disponible.

## 5. Estado técnico verificado en la rama

- Backend: colas separadas por modo, validación de equipos 1/3 y modo registrado en cada partida.
- Android: selector 1v1/3v3, guardado del tamaño de equipo correspondiente y petición de cola con el modo elegido.
- Clasificación: tabla persistente de rating, victorias y derrotas independiente por modo; perfil y leaderboard aceptan `mode=1v1` o `mode=3v3`. Los contadores generales de cuenta y puntos PvP siguen siendo agregados.
- Android: perfil y clasificación solicitan el modo seleccionado. La pantalla de combate incorpora paneles de cartas de ambos equipos y vida por criatura.
- Pendiente de validar: CI de los últimos cambios, pruebas de regresión, emparejamiento por proximidad de rating, equipos guardados por separado para cada modo, arte ilustrado final y prueba online con dos dispositivos reales.
- Importante: rating separado no significa todavía emparejamiento inteligente por MMR; la cola solo aísla los formatos y selecciona un rival disponible del mismo modo.

## 6. Restricciones de entrega

- Esta especificación no implica que 1v1, mercado, compras ni arte final ya estén implementados.
- No activar cobros, publicar productos, desplegar servicios públicos ni fusionar la rama de trabajo sin autorización explícita.
- Mantener la rama de trabajo `release/hecate-pet-play-store` y la revisión por PR.
