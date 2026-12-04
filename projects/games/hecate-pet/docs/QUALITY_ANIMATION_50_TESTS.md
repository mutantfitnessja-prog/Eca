# HÉCATE PET — Calidad, contenido y animación: 50 pruebas

## Matriz automatizada
- 50 casos parametrizados, uno por cada una de las primeras 50 rutas de evolución.
- Cada caso comprueba identificador, destino, elemento, aumento de poder, nivel requerido, puntos PvP, material y que la forma evolucionada sea terminal.
- 4 casos adicionales verifican los cuatro nuevos productos cosméticos y su entrega.
- Pruebas globales verifican el catálogo completo de 150 formas, 75 enlaces evolutivos, seis elementos, rarezas, límites de poder, endpoint de materiales y seguridad de la tienda.

## Contenido completado y expuesto
- 150 formas jugables ya existentes en el catálogo, agrupadas en 75 pares base/evolución.
- Endpoint público `GET /v1/catalog/evolution-materials` con material, criatura de origen, forma evolucionada, nivel y puntos PvP.
- Archivo de materiales en Refugio, con consulta desplegable de los 75 requisitos.
- Ocho productos en el catálogo de tienda, incluidos cuatro cosméticos añadidos: Estandarte Lobo Lunar, Marco Ónice, Estela Luz de Luna y Emote Guardián del Eclipse.
- Todos los productos mantienen `competitiveImpact=none`.

## Animación y respuesta
- Escala animada del icono de navegación al cambiar de sección.
- Expansión animada de paneles y fichas.
- Transición de color de las barras de vida al entrar en estado crítico.
- Indicador de daño/curación con escala y duración breve en HUD.

## Puertas de calidad
- Ejecutar backend pytest y Android unit tests.
- Confirmar compilación Android sin errores.
- Revisar los 50 casos de evolución y los cuatro casos de tienda en CI.
- Los cobros con tarjeta permanecen desactivados hasta configurar proveedor, validar webhooks firmados, idempotencia, reembolsos y entrega segura.
- No se genera APK de distribución hasta superar todas las puertas.
