# Hécate Pet — diseño base v0.1

## Pilares
1. Exploración de un archipiélago de fantasía oscura.
2. Colección y vínculo con criaturas originales.
3. Progresión hasta nivel 100.
4. Combate únicamente jugador contra jugador (PvP).
5. Evolución condicionada por objetos concretos y puntos PvP.

## Progresión
- Niveles: 1–100.
- La experiencia desbloquea niveles, pero no concede evoluciones automáticamente.
- Cada evolución define nivel mínimo, objeto requerido y coste de puntos PvP.
- El catálogo se implementará mediante datos, no clases individuales, para escalar por encima de 500 criaturas cuando el balance y la producción artística lo permitan.

## PvP competitivo
- No habrá combate PvE como sistema alternativo del producto final.
- El servidor será autoridad sobre emparejamiento, turnos, cálculo de daño, recompensas y clasificación.
- El cliente Android solo mostrará estado y enviará acciones validadas.
- Se diseñarán temporadas, protección contra desconexiones y medidas anti-trampas antes de activar partidas clasificatorias.

## Prototipo de combate local
- El simulador local contra IA es exclusivamente un banco técnico temporal para probar turnos y reglas; no forma parte del juego final, no concede puntos PvP y no debe exponerse como modo de juego.
- Los guardianes e islas pueden existir como contenido narrativo, coleccionable o de progresión, pero nunca como enemigos de combate controlados por el sistema.
- La selección mantiene siempre tres plazas ocupadas: al añadir una criatura con el equipo completo, sustituye la selección más antigua; al retirar una, se incorpora automáticamente otra disponible.
- El motor alterna turnos, valida el lado activo, aplica guardias, habilidades de un solo uso, cambios y derrota total.
- Las pruebas unitarias del simulador local no sustituyen las pruebas de partidas entre dos cuentas reales. La IA no será un oponente jugable ni se usará en matchmaking.

## Sistema de cartas tácticas PvP — diseño aprobado para prototipo
Las cartas amplían las decisiones tácticas de las criaturas; no sustituyen al equipo de criaturas ni crean un modo de combate independiente.

### Mazo y mano
- Cada jugador prepara un mazo de 20 cartas.
- La mano inicial contiene 5 cartas; al comienzo de cada turno se roba 1, con límite de mano de 7.
- No se permiten duplicados de cartas legendarias en el mazo; máximo 2 copias de una carta común, rara o épica.
- El mazo se valida antes de entrar en cola y queda bloqueado durante la partida.
- El cliente muestra vista previa de coste, objetivo, afinidad, rareza y efecto antes de confirmar la jugada.

### Energía y turnos
- Cada jugador comienza con 3 de energía por turno, hasta un máximo de 6.
- La energía se resta al confirmar la carta; una acción inválida no consume recursos.
- Una carta solo puede jugarse si hay energía suficiente y el objetivo sigue siendo válido.
- El orden de resolución se fija en servidor y queda registrado en el historial de combate.

### Familias de cartas
1. **Asalto:** daño directo, ruptura de escudos y presión.
2. **Guardia:** reducción de daño, protección de una criatura y contraataque.
3. **Vínculo:** curación limitada, recuperación y sinergias de equipo.
4. **Ritual:** estados alterados, control de ritmo y efectos de afinidad.
5. **Reliquia:** efectos persistentes breves o modificadores de una sola activación.

### Rarezas y colección
- Común, rara, épica y legendaria describen complejidad y presentación, no una victoria garantizada.
- Cada carta tiene identificador estable, texto de reglas, coste, objetivo, límites de uso y versión de balance.
- Las cartas se consiguen jugando, en recompensas de temporada y mediante fabricación con materiales obtenidos en el juego.
- La tienda puede vender aspectos, marcos, reversos, animaciones y pases cosméticos; nunca vender ventaja estadística exclusiva ni energía competitiva.
- Los pases deben permitir obtener recompensas jugables por actividad gratuita; la compra acelera cosméticos, no el poder PvP.

### Balance y protección
- Toda carta legendaria debe tener contrajuego legible y una alternativa funcional de menor rareza.
- No se permiten bucles infinitos de robo, energía, curación o activación.
- Los efectos se expresan mediante reglas deterministas y datos; evitar lógica oculta dependiente del cliente.
- Cada cambio de carta incrementa su versión y conserva compatibilidad con repeticiones e historiales.
- Antes de clasificatorias: simulaciones automáticas de miles de partidas, análisis de tasa de victoria por carta/mazo/afinidad y revisión de combinaciones dominantes.
- El servidor valida propiedad, composición del mazo, coste, objetivo, frecuencia y resultado. El cliente nunca concede cartas ni recompensas por sí mismo.

### Interfaz de combate
- Mano de cartas visible en la zona inferior, con coste de energía destacado.
- Campo central con las tres criaturas aliadas y las tres rivales, barras de salud y estados.
- Panel de turno, energía, pila de efectos y registro de acciones.
- En móvil: cartas desplazables horizontalmente, objetivos seleccionables con un toque y confirmación clara antes de consumir una carta.
- Accesibilidad: icono y texto para cada afinidad/estado; el color nunca será la única señal.

### Secuencia de resolución
1. El servidor recibe la acción y comprueba turno, energía, carta, objetivo y estado de la partida.
2. Reserva el coste y resuelve efectos en orden determinista.
3. Actualiza salud, estados, energía, mano y condiciones de victoria.
4. Persiste el nuevo estado y devuelve el resultado firmado al cliente.
5. El cliente reproduce animaciones y registro; no calcula recompensas competitivas.

## Hito visual y jugable 30 — bloqueo de empaquetado
No generar APK ni AAB hasta que exista una primera versión 2D o 3D jugable en movimiento. Debe incluir cámara, entorno con profundidad, criaturas con animaciones idle/desplazamiento/ataque, respuesta a impactos, controles táctiles, efectos de habilidades y pruebas de rendimiento en Android real.

## Próximas fases
1. Prototipo visual 2D/3D en movimiento: escena, cámara, locomoción y animaciones.
2. Controles táctiles y bucle jugable de exploración/combate.
3. Efectos de ataque, impactos y estados de victoria/derrota.
4. Pruebas de rendimiento y jugabilidad en Android real.
5. Completar selección de equipo, balance y validaciones del motor.
6. Modelo de criaturas, inventario, experiencia y requisitos de evolución.
7. Prototipo de cartas tácticas local con mazo de 20, mano de 5 y energía por turno.
8. Pruebas automatizadas de mazos, costes, objetivos, límites y combinaciones.
9. Backend de cuentas, guardado en nube y perfiles.
10. Implementar el contrato técnico de `PVP_ONLINE_CONTRACT.md`: autenticación, matchmaking, acciones idempotentes, reconexión, settlement y clasificación autoritativa.
11. Ampliar el catálogo original de forma equilibrada hacia el objetivo de más de 500 criaturas.

## Criterio de publicación
El proyecto no se considera terminado por tener pantallas o datos de ejemplo. Antes de publicar deben pasar pruebas de compilación, persistencia, combate, seguridad, rendimiento, accesibilidad y validación en dispositivos Android reales.