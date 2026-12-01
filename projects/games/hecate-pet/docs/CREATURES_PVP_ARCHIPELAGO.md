# HÉCATE PET — criaturas, Arena PvP y mapa del Archipiélago

Documento de producción para la primera temporada. Mantiene las reglas ya fijadas: nivel máximo 100, evoluciones con objeto y puntos PvP, y combate exclusivamente entre jugadores. Las criaturas y territorios descritos aquí son diseños originales en fase de especificación; no se presentan como arte final ni como contenido ya implementado.

## 1. Identidad de las criaturas

Cada criatura debe tener una silueta reconocible incluso en tamaño pequeño, una afinidad, un rol táctico, una rareza y una línea de evolución cuando corresponda. La rareza no debe equivaler automáticamente a victoria: el resultado PvP depende de composición, decisiones, estadísticas equilibradas y ejecución.

### Afinidades
- **Sombra:** desgaste, engaño y debilitaciones.
- **Luna:** precisión, protección y control de ritmo.
- **Fuego:** presión ofensiva y daño progresivo.
- **Hielo:** ralentización, defensa y control.
- **Naturaleza:** curación limitada, raíces y resistencia.
- **Tormenta:** velocidad, interrupciones y golpes encadenados.

### Primeras 30 criaturas: roster de producción

| N.º | Criatura | Afinidad | Rol principal | Evolución / forma superior |
|---:|---|---|---|---|
| 01 | Lobo Umbrío | Sombra | Acechador equilibrado | Alfa de la Penumbra |
| 02 | Cuervo Lunar | Luna | Explorador veloz | Cuervo del Eclipse |
| 03 | Gato de Ceniza | Fuego | Atacante inicial | Pantera de Brasas |
| 04 | Lince de Escarcha | Hielo | Control defensivo | Lince Glacial |
| 05 | Cervatillo Espina | Naturaleza | Protector | Ciervo Ancestral |
| 06 | Zorro de Tormenta | Tormenta | Velocidad y combo | Zorro Tempestad |
| 07 | Murciélago de Hollín | Sombra | Drenaje táctico | Vampiro del Umbral |
| 08 | Cierva de Nácar | Luna | Apoyo y barrera | Reina de Nácar |
| 09 | Salamandra Carmesí | Fuego | Quemadura | Dragón de Escoria |
| 10 | Búho Boreal | Hielo | Precisión y bloqueo | Oráculo Boreal |
| 11 | Sapo de Esporas | Naturaleza | Trampas de raíces | Soberano Micelar |
| 12 | Carnero Fulminante | Tormenta | Embestida | Ariete del Cielo |
| 13 | Viuda de Ónice | Sombra | Veneno debilitante | Matriarca de Ónice |
| 14 | Polilla Astral | Luna | Evasión y apoyo | Mariposa de la Luna Muerta |
| 15 | Sabueso Magmático | Fuego | Presión frontal | Cerbero de Magma |
| 16 | Serpiente de Escarcha | Hielo | Control de velocidad | Naga del Glaciar |
| 17 | Guardián de Musgo | Naturaleza | Tanque | Coloso del Bosque |
| 18 | Halcón del Relámpago | Tormenta | Iniciativa | Fénix de la Tempestad |
| 19 | Cabra de la Cripta | Sombra | Contraataque | Heraldo Cornudo |
| 20 | Zorra de Plata | Luna | Apoyo evasivo | Kitsune del Firmamento |
| 21 | Escorpión de Brasa | Fuego | Ruptura de defensa | Emperador Escarlata |
| 22 | Oso de Hielo Negro | Hielo | Tanque pesado | Titán del Permafrost |
| 23 | Loto Errante | Naturaleza | Curación táctica | Espíritu del Loto |
| 24 | Lobo del Vendaval | Tormenta | Hostigamiento | Alfa del Ciclón |
| 25 | Ciempies Abisal | Sombra | Control y veneno | Devorador de Fosas |
| 26 | Gacela del Alba | Luna | Velocidad y precisión | Astada Celeste |
| 27 | Ave de Carbón | Fuego | Ataque aéreo | Roc de la Pira |
| 28 | Zorro de Cristal | Hielo | Reflejo y control | Zorro del Espejo |
| 29 | Ent de Raíz Hueca | Naturaleza | Defensa de equipo | Ancestro del Robledal |
| 30 | Mantícora del Trueno | Tormenta | Asalto de alto riesgo | Quimera de la Tormenta |

Las 18 entradas nuevas amplían el diseño del roster; todavía deben incorporarse al catálogo de datos con identificadores, estadísticas, habilidades, costes de evolución y pruebas de balance antes de aparecer como seleccionables en la app.

## 2. Combate: Arena exclusivamente PvP

### Formato inicial
- Duelo por turnos 3 contra 3.
- Cada jugador prepara un equipo de tres criaturas y una reserva de sustitución limitada.
- La Arena empareja jugadores de rango y poder competitivo comparables.
- No hay enemigos controlados por IA ni misiones de combate PvE.
- El servidor valida cada turno, calcula efectos y registra el resultado.

### Orden de un turno
1. Se muestra el estado de ambos equipos y los efectos activos.
2. Cada jugador elige una acción dentro del tiempo permitido.
3. El servidor valida energía, enfriamientos, estado y prioridad.
4. Se resuelven velocidad, interrupciones, daño, escudos y estados.
5. Se actualiza el registro del duelo y comienza el siguiente turno.

### Acciones de combate
- **Ataque básico:** acción fiable, coste bajo o nulo.
- **Habilidad de afinidad:** movimiento característico con coste y enfriamiento.
- **Guardia:** reduce daño y puede preparar una respuesta.
- **Cambio:** sustituye una criatura activa por una integrante disponible del equipo.
- **Ruptura:** acción situacional para responder a escudos o acumulaciones.

### Atributos de balance
- Vitalidad, fuerza, defensa, velocidad y concentración.
- Estados limitados y legibles: quemadura, escarcha, raíz, marca lunar, debilitación sombría y sobrecarga.
- Evitar cadenas de control que impidan jugar varios turnos consecutivos.
- Los puntos PvP se otorgan por resultados validados, con límites y detección de abuso.
- Las evoluciones gastan el objeto definido y los puntos PvP requeridos; no se compran victorias ni estadísticas competitivas.

### Seguridad competitiva
El servidor será la autoridad del combate, el emparejamiento, los tiempos, el resultado y las recompensas. El cliente Android nunca decide el daño final ni puede conceder puntos PvP. Se registran identificador de partida, secuencia de turnos y motivo de cierre para revisar desconexiones y reclamaciones.

## 3. Mapa del Archipiélago

El mapa es una red de seis islas conectadas por rutas marítimas y portales antiguos. Las islas son zonas de exploración, colección, historia y preparación; sus guardianes no se convierten en enemigos PvE. Los enfrentamientos de combate suceden en la Arena contra otros jugadores.

```mermaid
flowchart TD
    V["Isla del Velo · Nv. 1"] --> A["Isla de las Cenizas · Nv. 15"]
    V --> F["Isla del Invierno Eterno · Nv. 30"]
    A --> E["Isla del Eclipse · Nv. 50"]
    F --> E
    E --> T["Isla del Trueno · Nv. 70"]
    T --> C["Isla de la Corona Negra · Nv. 90"]
    E -. "Portal lunar desbloqueable" .-> C
```

### Territorios y puntos de interés

**1. Isla del Velo — niveles 1–14**
- Puerto de las Linternas: llegada, tutorial y personalización.
- Bosque Susurrante: hábitat de criaturas de Sombra y Naturaleza.
- Ruinas del Primer Pacto: fragmentos de historia y registro de criaturas.

**2. Isla de las Cenizas — niveles 15–29**
- Caldera Dormida: hábitat de Fuego.
- Forja de Obsidiana: materiales de evolución y artesanía.
- Aldea del Carbón: comerciantes y encargos no combativos.

**3. Isla del Invierno Eterno — niveles 30–49**
- Glaciar de los Ecos: hábitat de Hielo.
- Observatorio Boreal: pistas sobre criaturas lunares.
- Lago Espejo: recursos y desafíos de exploración.

**4. Isla del Eclipse — niveles 50–69**
- Ciudad de la Penumbra: centro social y de clanes.
- Santuario Lunar: lore y progresión de vínculo.
- Anillo de la Arena: acceso narrativo a la competición PvP.

**5. Isla del Trueno — niveles 70–89**
- Acantilados del Relámpago: hábitat de Tormenta.
- Agujas del Cielo: rutas de planeo y coleccionables.
- Cámara de Resonancia: materiales avanzados.

**6. Isla de la Corona Negra — niveles 90–100**
- Bastión de las Casas: historia final del archipiélago.
- Trono Vacío: secretos del origen de las evoluciones.
- Faro de la Corona: punto de reunión y contenido de temporada.

### Navegación del mapa
- Vista general con las seis islas, rutas desbloqueadas y nivel recomendado.
- Al tocar una isla se abre una ficha con lugares, recursos, criaturas registradas y progreso.
- El viaje entre islas no inicia combates automáticos.
- Las rutas bloqueadas muestran el requisito concreto, nunca un botón engañoso.

## 4. Siguiente orden de implementación

1. Convertir las fichas de las 30 criaturas a un catálogo JSON validado por esquema.
2. Añadir estadísticas y habilidades iniciales con pruebas de balance automatizadas.
3. Crear el mapa navegable de seis islas en Android con estados bloqueado/desbloqueado.
4. Implementar el motor de turnos como módulo independiente y probarlo localmente con dos equipos de prueba.
5. Diseñar API de partidas PvP y autoridad de servidor antes de habilitar Arena online.
6. Añadir arte original definitivo y animaciones por criatura: reposo, movimiento, anticipación, ataque, impacto, habilidad, daño, victoria, derrota y evolución.

## 5. Límites de esta entrega

Este documento concreta el diseño y la dirección de producción. No afirma que las 30 criaturas estén ya implementadas, que el mapa sea navegable en la aplicación ni que el PvP online esté operativo. Esas funciones requieren código, recursos, pruebas y backend.
