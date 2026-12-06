# HÉCATE CARDS

Juego independiente de cartas coleccionables 2D para navegador y Android. No comparte código, criaturas, economía ni progresión con HÉCATE PET.

## Identidad y dirección

- Marca única: **HÉCATE CARDS**.
- Dirección visual: obsidiana, violeta profundo, oro antiguo y acentos carmesí.
- Fantasía oscura y mitología original; sensualidad estética y violencia fantástica no realista.
- Cinco facciones: Concilio Lunar, Corte Carmesí, Yermos de Ceniza, Legión Abisal y Orden Sin Alba.
- Objetivo del set fundador: 120 cartas, sujeto a deduplicación, balance y validación antes de publicarse.

## Reglas iniciales de diseño

- Mazos de 30 cartas.
- Máximo 3 copias de una carta normal y 1 de una legendaria.
- Héroes con 40 puntos de vida.
- Energía: empieza en 1 y aumenta hasta 10.
- Mano inicial de 4, máximo de 9.
- Máximo de 5 criaturas en campo por jugador.
- Partidas por turnos; primero motor local determinista, después PvP autoritativo.

Estas reglas son parámetros iniciales, no un reglamento publicado. Deben versionarse y probarse antes de fijarse.

## Arquitectura objetivo

- Cliente 2D: Godot 4, con exportación Android y web.
- Backend: FastAPI.
- Persistencia: PostgreSQL.
- Tiempo real: WebSocket seguro (WSS).
- El servidor valida acciones, turnos, objetivos, costes, resultados, recompensas y compras.
- El cliente nunca decide el resultado competitivo ni concede moneda o cartas.

## Economía y tienda

- Monedas ganables jugando: Esquirlas lunares y Oro antiguo.
- Cristales premium como moneda opcional, sujetos a las reglas de cada plataforma.
- La ruta premium del pase se centra en cosméticos, no en poder competitivo.
- Los sobres aleatorios se obtienen jugando; si se venden aleatoriedades donde esté permitido, se publican probabilidades y reglas.
- Shopify y Google Play Billing son canales separados. Los bienes digitales consumidos dentro de la app distribuida por Google Play usarán Play Billing salvo excepción o programa autorizado. No se introducirán enlaces externos para eludir políticas.

## Seguridad mínima

- Argon2id para contraseñas; nunca texto plano.
- Tokens de acceso breves y refresh tokens rotatorios, almacenados como hashes.
- Roles comprobados en el servidor.
- Auditoría de acciones administrativas y económicas.
- Idempotencia en compras, recompensas, aperturas y webhooks.
- Libro contable inmutable y transacciones atómicas para saldos.
- Secretos solo en variables de entorno/gestor de secretos; nunca en Git.

## Estado real

Este directorio contiene la base documental y los contratos iniciales. No representa una aplicación compilada ni un backend desplegado. No hay todavía autenticación, pagos, PvP ni panel administrativo operativos.

## Próximos hitos

1. Consolidar catálogo y validar el esquema.
2. Implementar motor de reglas local con pruebas deterministas.
3. Construir interfaz de batalla, colección y constructor de mazos.
4. Implementar cuentas y persistencia.
5. Implementar PvP autoritativo.
6. Implementar panel administrativo y economía transaccional.
7. Integrar pagos según las reglas de cada plataforma.
8. Pruebas beta, seguridad, privacidad y publicación.
