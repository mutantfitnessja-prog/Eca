# Estado vigente de implementación — 2 de diciembre de 2026

> Este resumen sustituye las notas históricas de "pendiente" que aparecen más abajo. El documento conserva el historial, pero el estado real actual es:

- **Cartas tácticas:** motor local conectado a la Arena principal 3v3, catálogo de 40 cartas, constructor de mazos, cuatro mazos de referencia e IA local.
- **Reglas:** costes, mano, descarte, reciclaje determinista, límite de escudo, objetivos válidos y fin de partida comprobados en el dominio.
- **Interfaz:** selección animada, previsualización, barras de salud y escudo, feedback específico de efectos, registro de acciones, controles de turno y estado de moneda lunar en la mochila.
- **Arena mejorada (bloques 13–21):** eventos estructurados con cambios reales de HP/escudo; pulso de impacto; feedback diferenciado de escudo y curación; confirmación háptica; reglas ampliadas; resumen final de daño, curación y escudo.
- **Balance (bloque 22):** simulador determinista de los cuatro mazos de referencia, con 12 partidas por tanda y cambio del orden de salida; resultados visibles en la Forja.
- **Pruebas:** las pruebas del lote 13–22 están ejecutándose en GitHub Actions (run 46906029179). La tanda anterior de recompensas y feedback de Arena superó pruebas unitarias y comprobación Android (runs 46904569433 y 46904569689). No se empaqueta APK/AAB.
- **Pendiente real:** prueba visual en Android físico, colección desbloqueable persistente y servidor PvP autoritativo. Las recompensas de entrenamiento local ya se pueden reclamar y guardar en la mochila; siguen sin conceder puntos PvP.
- **Publicación:** no se genera APK/AAB hasta completar el hito visual jugable 30.

La lista de 50 bloques está en `docs/ROADMAP_50_IMPROVEMENTS.md`.

---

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

## Hito de producción obligatorio: nivel 30
No generar APK ni AAB antes de completar este hito. La CI ejecutará pruebas unitarias, pero no empaquetará aplicaciones.

Criterios de salida del nivel 30:
- Escena 2D o 3D con cámara y profundidad visual.
- Criaturas animadas en idle, desplazamiento y ataque; reacción visible al impacto y a la victoria.
- Controles táctiles responsivos para explorar e interactuar.
- Combate jugable con efectos, feedback claro y transiciones fluidas.
- Rendimiento y legibilidad comprobados en un dispositivo Android real.

## Orden de producción
1. Construir el prototipo visual 2D/3D en movimiento: escena, cámara, locomoción y animaciones de criaturas.
2. Implementar controles táctiles y un bucle jugable de exploración y combate.
3. Añadir efectos de habilidades, impactos, estados y transiciones de victoria/derrota.
4. Validar rendimiento, legibilidad y respuesta en Android real.
5. Completar y equilibrar fichas de habilidades, estadísticas y lore de las 100 criaturas.
6. Validar estadísticas y ventajas elementales mediante simulación y pruebas automatizadas.
7. Implementar captura/obtención de criaturas, inventario persistente y recompensas verificadas.
8. Diseñar navegación visual del mapa con rutas, puntos de interés y progreso por isla.
9. Crear backend autoritativo y persistencia de cuentas.
10. Implementar PvP asíncrono y después partidas en tiempo real si las pruebas lo justifican.
11. Mantener el catálogo inicial en 100 criaturas y ampliar solo tras validar métricas de juego.

## Nuevo bloque: cartas tácticas PvP
### Prototipo funcional
- Crear un primer conjunto de 40 cartas originales: 10 de asalto, 10 de guardia, 8 de vínculo, 8 de ritual y 4 reliquias.
- Definir para cada carta: ID, nombre, rareza, afinidad, coste de energía, objetivo, efecto, límites y texto breve de reglas.
- Crear 4 mazos de prueba con estilos distintos: agresión, control, defensa y sinergia de afinidad.
- Implementar mazo de 20, mano de 5, robo de 1 por turno, máximo de mano 7 y energía inicial 3 con máximo 6.
- Integrar cartas con el combate de equipos de tres criaturas; no crear un segundo modo de batalla.
- Añadir previsualización de objetivos, confirmación de acción, registro de efectos y respuesta visual táctil.
- Guardar colección y mazos localmente con migración de versión y recuperación ante datos inválidos.

### Validación y expansión
- Pruebas unitarias de coste, robo, tamaño de mano, objetivos, límites de copia y orden de resolución.
- Simular enfrentamientos entre los cuatro mazos de prueba y detectar cartas dominantes.
- Ajustar valores antes de crear más contenido; no inflar el catálogo con cartas repetitivas.
- Tras validar el prototipo, preparar el servicio de colección y mazos en backend para el futuro PvP online.
- Objetivo posterior: ampliar el conjunto de cartas por temporadas, manteniendo cartas gratuitas competitivamente viables.

## Modelo comercial
- Monetización inicial solo cosmética: aspectos de criatura, marcos, reversos de cartas, efectos de entrada y animaciones de victoria.
- Pase de temporada con ruta gratuita y ruta prémium; la ruta gratuita debe ofrecer progreso y recompensas utilizables.
- Fabricación de cartas y materiales mediante actividad del juego, sin vender cartas exclusivas de poder.
- No vender energía competitiva, estadísticas superiores ni acceso de pago a ventajas clasificatorias.
- Mostrar precios, contenido y probabilidades de cualquier recompensa aleatoria de forma clara antes de la compra.
- Medir retención, equilibrio y satisfacción antes de activar compras reales.

## Pendiente de verificación
La compilación Gradle y las pruebas en dispositivo aún no se han ejecutado en esta sesión. El PvP online, la persistencia, la captura real, el arte final y las animaciones siguen pendientes. El sistema de cartas está especificado para el siguiente prototipo, pero todavía no está implementado en el cliente Android.

## Bloque implementado en rama feature/tactical-card-engine
- Añadido `TacticalCardEngine.kt`: motor de dominio determinista para mazos, mano, energía, turnos y resolución de cartas.
- Reglas de mazo: 20 cartas; máximo dos copias por carta no legendaria y una por legendaria; la colección debe poseer todas las cartas.
- Estado de Arena con tres criaturas por equipo, mano inicial de cinco, límite de siete, energía inicial tres y máximo seis.
- Efectos iniciales: daño, daño perforante, escudo y curación; el daño normal consume escudo antes de reducir salud.
- Las jugadas consumen energía solo después de validar carta, coste y objetivo; las cartas usadas pasan al descarte.
- Añadidas pruebas JUnit para inicio, robo, límite de energía, absorción de escudo, límite legendario y descarte.
- **Pendiente:** ejecutar Gradle/ pruebas en Android, conectar el motor a la interfaz Compose, añadir catálogo de cartas y sincronización PvP autoritativa. Esta rama no acredita todavía PvP online ni una build instalable.


## Segundo bloque implementado — catálogo táctico v0.1
- Añadido `TacticalCardCatalog.kt` con 40 cartas originales: 10 Asalto, 10 Guardia, 8 Vínculo, 8 Ritual y 4 Reliquias.
- Las cartas están distribuidas entre las seis afinidades: sombra, luna, fuego, hielo, naturaleza y tormenta.
- Cada carta tiene ID estable, nombre, familia, rareza, afinidad, coste, objetivo, efecto y potencia.
- El catálogo comprueba al inicializarse el total de 40 entradas, la unicidad de IDs y la distribución por familia.
- Añadidas pruebas JUnit para integridad del catálogo, afinidades y registro por ID.
- El set utiliza los cuatro efectos disponibles en el motor actual; estados alterados, robo extra, contraataques y efectos persistentes quedan para una siguiente versión del motor, no se simulan como si ya existieran.


## Tercer bloque implementado — archivo de cartas en Android
- Añadida la pestaña **Cartas** a la navegación inferior de Compose.
- Nueva pantalla de archivo táctico que muestra las 40 cartas desde el catálogo de dominio, sin duplicar datos en la interfaz.
- Filtros por familia: Todas, Asalto, Guardia, Vínculo, Ritual y Reliquia.
- Cada ficha muestra nombre, familia, afinidad, coste de energía, rareza, efecto, potencia y tipo de objetivo.
- La pantalla es de consulta; no afirma que la colección, el constructor de mazos o el combate con cartas estén conectados todavía.
- Pendiente: ejecutar compilación y pruebas Gradle, validar el diseño en móvil, conectar selección/propiedad de cartas y construir el editor de mazos.


## Cuarto bloque implementado — constructor de mazos v0.1
- Añadido `TacticalDeckRules.kt` con operaciones puras para añadir, retirar y contar cartas, respetando el límite de 20, dos copias por carta normal y una por legendaria.
- Añadidas pruebas unitarias para límites de copias, tamaño máximo, retirada de una copia y validación de un mazo legal de 20.
- Nueva pestaña **Mazos** en la navegación Android.
- Constructor visual con catálogo de 40 cartas, contador de copias, botones +/−, barra de progreso, vaciado y validación.
- El mazo seleccionado se guarda localmente en SharedPreferences del dispositivo y se recupera al volver a abrir la pantalla.
- **Alcance actual:** el catálogo completo se ofrece como colección de pruebas; todavía no está conectado a propiedad/desbloqueo de cartas, selección de mazo activo en la Arena, ni sincronización en la nube.
- **Pendiente de validación:** ejecutar Gradle y las pruebas JUnit, comprobar persistencia en dispositivo y revisar el ajuste de pantalla en diferentes tamaños.


## Quinto bloque implementado — Arena táctica local v0.1
- Integrado un panel de duelo táctico 3v3 dentro de la pantalla Arena existente.
- El panel carga el mazo guardado de Android cuando contiene exactamente 20 cartas y supera las reglas de validación.
- Si no hay un mazo válido, utiliza un mazo de demostración de 20 cartas distintas no legendarias del catálogo.
- Muestra energía, turno, tres aliados, tres rivales y la mano actual.
- Permite seleccionar cartas, elegir objetivo aliado/enemigo y resolver los efectos del motor: daño, daño perforante, escudo y curación.
- Añadido avance manual de turno y reinicio del duelo de prueba.
- **Límite actual:** el rival táctico todavía no ejecuta su propio turno ni existe matchmaking, sincronización o autoridad de servidor. Este panel es una prueba local del motor de cartas, separada del combate clásico contra IA.
- **Pendiente de validación:** compilación Android/Compose, ejecución de pruebas JUnit y pruebas funcionales en dispositivo. No se ha generado APK.


## Sexto bloque — IA táctica rival
- Nueva IA determinista que evalúa cartas asequibles y elige objetivos vivos.
- Prioriza daño letal, daño efectivo, curación y defensa; en empates prefiere menor coste.
- Puede ejecutar hasta tres acciones por turno y respeta energía, mano y reglas del motor.
- Pruebas para elección de cartas, objetivo válido, ausencia de energía y ejecución de turno.

## Séptimo bloque — Resultado de partida
- Nuevo evaluador de victoria, derrota, empate o partida en curso para equipos 3v3.
- Detecta el final cuando uno o ambos equipos se quedan sin criaturas activas.
- Pruebas de los cuatro estados de resultado.

## Octavo bloque — Recompensas de entrenamiento
- Tabla determinista de recompensas orientativas: victoria 25 XP/15 monedas; derrota 8 XP/4 monedas; empate 12 XP/7 monedas.
- Las partidas locales conceden cero puntos PvP competitivos.
- Las cifras se muestran como **recompensa prevista**; todavía no se abonan al perfil ni a una cartera de monedas.

## Noveno bloque — Composición de mazos
- Nuevo analizador de mazos con coste medio, distribución por familias y número de legendarias.
- Resumen visual integrado en la Forja de Mazos.
- Pruebas para mazos completos y vacíos.

## Décimo bloque — Integración de Arena táctica
- El panel de Arena incorpora turno automático del rival y botón de avance de turno.
- El rival mantiene mano/energía independientes y sus HP/escudos se sincronizan con el estado del jugador antes de actuar.
- Se muestran victoria/derrota/empate y recompensa prevista; se bloquean acciones tras finalizar.
- El reinicio restaura ambos estados de combate.
- Se corrigió la selección de objetivos de la IA para que las cartas de aliado actúen sobre su equipo y las cartas enemigas sobre el contrario.

### Verificación y límites
- Se añadieron pruebas JUnit para IA, resultados, recompensas y análisis de mazos; **no se han ejecutado** en este entorno.
- No hay ejecución de workflow CI registrada para los commits de este bloque.
- Falta compilar y probar en Android real/emulador, integrar recompensas con el guardado del jugador, animar efectos y construir un backend autoritativo para PvP online.
- El combate táctico continúa siendo entrenamiento local; no anunciarlo como PvP online ni como APK lista.


## Bloques 11–13 — pulido y validación continua
- La Arena ahora baraja por separado el mazo del jugador y el del rival al iniciar cada duelo.
- Añadido registro de las últimas cinco acciones para que los turnos automáticos y las cartas jugadas sean legibles.
- El análisis de mazos tolera identificadores antiguos/desconocidos mientras el jugador los retira, en lugar de bloquear la pantalla.
- La barra de progreso del constructor queda acotada al intervalo 0–100 % incluso si el guardado contiene datos antiguos.
- Añadida una acción de GitHub para ejecutar la tarea :app:testDebugUnitTest con Java 17 y Gradle 8.13. No genera APK/AAB y solo se activa ante cambios del proyecto o del propio workflow.
- Pendiente de ejecución: el workflow se acaba de incorporar y todavía no hay resultado de CI que certifique compilación o pruebas.


## Bloques 14–15 — integración de modelos y objetivos
- Resuelto el conflicto de nombres con el motor de cartas previo: el modelo del constructor táctico ahora se llama TacticalDeckCard, evitando colisionar con TacticalCard que ya existe en CardBattleEngine.kt.
- Añadida validación centralizada de objetivos: no permite seleccionar criaturas derrotadas ni gastar curación sobre criaturas con la salud completa.
- La IA y los controles de Arena comparten esa validación; se evita que el rival o el jugador desperdicien una acción de curación.
- Añadidas pruebas de objetivos curables y de IA que descarta curaciones inútiles.
- La compilación inicial de CI detectó la colisión de modelos; el cambio de nombre está aplicado y una nueva ejecución de pruebas está en curso.


## Bloque de mejora — estabilidad y variedad táctica (10 mejoras)
1. El mazo roba del descarte cuando se agota, evitando que el duelo se quede sin cartas de forma prematura.
2. El reciclaje del descarte es determinista y reproducible para poder depurar partidas.
3. Se fija un máximo de 30 puntos de escudo por criatura.
4. La interfaz y el motor impiden seguir acumulando escudo por encima del límite.
5. La potencia aplicada del escudo refleja el valor realmente añadido, no el valor nominal de la carta.
6. La IA valora la defensa teniendo en cuenta el escudo que ya tiene el objetivo y el límite máximo.
7. Se añade un límite de 40 turnos para impedir partidas locales interminables.
8. Al alcanzar el límite, vence el equipo con más salud y escudo restante; si empatan, la partida termina en empate.
9. Se incorporan cuatro mazos de referencia legales: Asalto, Control, Defensa y Luna, con pruebas de integridad y límites de copias.
10. El rival local elige su propio arquetipo de mazo independiente del mazo del jugador; el HUD muestra mano, mazo, descarte, energía y límite de turnos.

### Pruebas añadidas
- Reciclaje de descarte, límite de escudo, objetivo de escudo agotado, mazos preconfigurados y desempate al turno 40.
- Corregida una expectativa de prueba que comprobaba el lado incorrecto del objetivo de la IA.
- Las nuevas pruebas se ejecutan mediante GitHub Actions; se debe esperar el resultado de la última ejecución antes de declarar esta tanda verificada.


## Siguiente bloque — robustez del motor y presentación de cartas
1. El estado de criatura rechaza escudos negativos o superiores al límite de 30, evitando partidas con valores imposibles.
2. El estado táctico rechaza identificadores vacíos en mano, mazo y descarte.
3. La creación de una batalla rechaza mazos con identificadores vacíos antes de repartir la mano.
4. El motor bloquea el robo y la recuperación de energía cuando la partida ya terminó.
5. El motor impide jugar cartas después de victoria, derrota, empate o límite de turnos.
6. El cálculo de potencia aplicada en daño normal incluye tanto el escudo absorbido como la salud realmente perdida.
7. La validación del mazo comprueba que las claves del catálogo coincidan con los IDs internos de cada carta.
8. La selección de carta tiene una animación de pulso sutil y marcos según rareza.
9. Cada carta de mano muestra familia, rareza, afinidad, coste y efecto; se añade una ficha de previsualización antes de elegir objetivo.
10. La selección de objetivos muestra barras de salud en aliados y rivales, e incluye una acción explícita para cancelar la carta preparada.

### Pruebas añadidas
- Escudos fuera de rango, identificadores vacíos, catálogos con IDs inconsistentes y bloqueo de acciones tras finalizar.
- Actualizada la prueba de daño para contar el escudo absorbido dentro del total de daño aplicado.
- Pendiente de resultado CI de esta revisión; las mejoras visuales Compose requieren además prueba en dispositivo Android.


### Corrección de integración de Arena
- Detectada y corregida la ubicación incorrecta del panel de cartas: ahora aparece dentro de la Arena principal 3v3 y ya no se muestra dentro del combate de guardianes de isla.
- Se mantiene el combate de guardianes separado del entrenamiento táctico, evitando mezclar sus estados, recompensas y reinicios.


## Nueva tanda 51–54 — colección, recibos y guardado
- Añadido `TacticalCollectionRules`: propiedad de cartas separada del catálogo global, desbloqueo idempotente, validación del mazo activo contra cartas poseídas y saneamiento de datos antiguos.
- Añadido guardado táctico versionado con historial local acotado, recibos por ID de batalla y progreso de maestría por criatura.
- Las recompensas de entrenamiento se pueden reclamar mediante recibo único; el mismo ID de partida no puede abonar XP/monedas dos veces. Se mantienen los puntos PvP en cero.
- Añadido `TacticalCollectionCodec` para serializar y recuperar el guardado versionado sin depender de APIs Android; incluye recuperación segura ante datos corruptos o versiones futuras.
- Añadidas pruebas JUnit de propiedad, desbloqueo, límites de mazo, migración, doble reclamación, historial, maestría y codec.
- El modelo y codec están implementados, pero aún falta conectarlos al constructor visual y al guardado real de SharedPreferences. No se presenta como integración completa de interfaz.


## Integración de colección y tienda táctica
- La pantalla de Cartas muestra la propiedad real sobre el catálogo global, progreso de colección y botón de desbloqueo por monedas lunares.
- Precios por rareza: común 20, rara 35, épica 60 y legendaria 100 monedas lunares.
- Compra atómica en `TacticalCardShopRules`: valida carta, propiedad y saldo antes de modificar colección y economía; rechaza duplicados y saldo insuficiente.
- La colección se carga y persiste en SharedPreferences mediante el codec versionado.
- La Forja solo permite añadir cartas poseídas, filtra los mazos preparados y guarda el mazo activo tras validar sus 20 cartas.
- La Arena sigue leyendo el mazo táctico persistido anterior, por lo que la Forja conserva la compatibilidad con el prototipo local.
- Pruebas nuevas para precios, compras, saldos exactos, propiedad y rechazos.

- La Arena ahora genera un identificador de duelo, reclama recompensas mediante `TacticalCollectionRules.claimPracticeReward` y persiste el recibo/historial junto con la colección; el botón también tiene protección contra pulsaciones repetidas.
- El archivo táctico muestra las cinco partidas locales más recientes. Estas recompensas son de entrenamiento local y nunca otorgan puntos PvP.

- La Arena de criaturas registra maestría para las tres criaturas participantes al terminar un combate de prueba; el registro se ejecuta una sola vez por partida y se reinicia al iniciar la siguiente.
- El Bestiario muestra nivel de maestría, XP acumulada, duelos utilizados y barra de progreso individual.

- El guardado táctico sube a esquema v3 e incorpora un historial acotado de evoluciones validadas, con migración compatible desde versiones anteriores.
- Cada evolución completada desde el Bestiario registra criatura base, forma despertada y material asociado; el Bestiario muestra el hito en la ficha.
- Pruebas de codec, migración, rutas válidas de evolución y deduplicación del historial.
