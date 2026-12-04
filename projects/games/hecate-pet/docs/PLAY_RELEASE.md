# HÉCATE PET — preparación de beta para Google Play

## Identidad de compilación
- Paquete Android: `com.hecate.pet`.
- Versión candidata actual del módulo Android: `0.3.0-beta03` (`versionCode 4`).
- Android nativo: Kotlin + Jetpack Compose.
- APK beta debug: `applicationId` efectivo `com.hecate.pet.beta` (sufijo `.beta` aplicado al build debug); puede instalarse en paralelo con el paquete estable `com.hecate.pet`.
- SDK objetivo configurado: 36; mínimo: 26.

## Estado funcional del cliente Android
- Catálogo local de 150 criaturas, 75 pares evolutivos, seis islas y progresión hasta nivel 100.
- Inventario, fragmentos, evolución condicionada y guardado local.
- Cartas tácticas, cuatro mazos de inicio y campo de prácticas local.
- El simulador contra IA es una herramienta interna de pruebas; no es el modo final de combate para jugadores.
- Retratos vectoriales generados en Compose con siluetas por familia, paletas elementales, aura, flotación y balanceo; aún requieren revisión de arte y rendimiento en dispositivos.

## Estado del backend PvP
- Existe una API FastAPI MVP con autenticación, equipos de tres criaturas, cola humana, partidas 3 contra 3, acciones validadas por servidor, heartbeat/reconexión, perfil, historial, clasificación y liquidación idempotente.
- El backend también contiene inventario, derechos de compra, misiones y pase de batalla.
- Hay pruebas automatizadas para autorización, turnos, idempotencia, equipos, resultados y reconexión.
- El cliente Android integra `PvpApiClient` para autenticación, cola humana, partidas, acciones y reconexión.
- **Pendiente:** desplegar el backend con persistencia y secretos de staging, configurar su URL HTTPS y probar partidas completas entre dos dispositivos reales.
- El MVP de servidor no equivale a un servicio público disponible ni demuestra preparación para producción.

## Auditoría de tienda — 4 de diciembre de 2026
Esta sección refleja el código inspeccionado en la rama `release/hecate-pet-play-store`; no describe funcionalidades futuras como si ya existieran.

- El endpoint `GET /v1/store/catalog` devuelve `paymentsEnabled: false`. La tienda está en modo catálogo y no procesa cobros.
- El cliente Android no declara Google Play Billing en sus dependencias y `PvpApiClient` no contiene un flujo de compra ni verificación de recibos.
- El servidor tiene tablas de derechos de compra e inventario y una función interna de entrega idempotente, pero la propia implementación exige que un proveedor valide antes el pago. No existe aún el verificador de Google Play ni un endpoint de confirmación de compra.
- Los artículos actuales del catálogo son cosméticos y cristales de demostración. El pase prémium permanece bloqueado.
- No se ha implementado propiedad de cartas, apertura de sobres ni entrega de criaturas exclusivas compradas. Por tanto, no se deben ofrecer sobres ni criaturas de pago hasta implementar y probar esos sistemas.
- No se han definido probabilidades de sobres. Si se incorporan sobres aleatorios de pago, deberán publicarse las probabilidades de obtención antes de la compra y validarse en el servidor.
- Los precios del catálogo son valores de demostración en EUR; deben alinearse con los productos y precios configurados en Play Console antes de activar pagos.

### Orden seguro para habilitar ventas
1. Definir IDs de producto permanentes en Play Console y vincular cada ID a un producto del catálogo del servidor.
2. Integrar Google Play Billing en Android con el flujo de compra, manejo de cancelaciones, compras pendientes y restauración.
3. Verificar el token de compra en el servidor usando la Google Play Developer API y credenciales de servicio guardadas solo como secretos del entorno.
4. Comprobar paquete, producto, estado, consumo/acknowledgement y titular de la compra; rechazar tokens inválidos, repetidos o revocados.
5. Conceder el contenido de forma transaccional e idempotente en el servidor y sincronizar el inventario con el cliente.
6. Implementar propiedad de criaturas y cartas; para sobres, publicar probabilidades y ejecutar la selección aleatoria en el servidor.
7. Probar compras de extremo a extremo con usuarios/licencias de prueba y validar reembolsos, revocaciones, reinstalación y cambio de dispositivo.
8. Activar ventas únicamente después de superar las pruebas y revisar las reglas vigentes de Google Play.

## Límites que deben quedar claros en la beta
- La experiencia local permite colección, expediciones y progresión; Arena requiere un backend PvP accesible por HTTPS y dos personas conectadas.
- No hay modo de combate contra IA para jugadores; Arena es exclusivamente PvP entre personas reales.
- Los retratos actuales son arte de prototipo, no ilustraciones finales.
- La tienda no procesa pagos; no hay sobres ni criaturas exclusivas de pago funcionales.
- No hay una versión firmada ni publicada en Google Play.

## Compilación candidata
El workflow Android ejecuta validación de catálogos, pruebas backend, pruebas unitarias Android y genera un APK debug de beta como artefacto temporal tras superar los pasos anteriores. Este APK no está firmado para distribución ni demuestra que el PvP esté operativo: la prueba real necesita staging HTTPS y dos dispositivos. Un estado de CI vacío o no disponible no se considera prueba de éxito.

Cuando se habilite el empaquetado, el AAB de release deberá firmarse con una clave de subida custodiada mediante GitHub Actions Secrets. Nunca se debe subir el keystore ni contraseñas al repositorio.

## Requisitos pendientes antes de una prueba cerrada/abierta en Google Play
1. Completar la integración Android con el backend desplegado y configurar HTTPS, secretos y persistencia remota.
2. Probar partidas completas entre dos dispositivos, incluyendo reconexión, abandono, errores de red y recuperación.
3. Ejecutar pruebas de concurrencia, carga, abuso y recuperación de base de datos.
4. Completar y probar la integración de Google Play Billing y la verificación de compras en servidor antes de activar la tienda.
5. Configurar y custodiar la clave de subida; firmar el AAB de release.
6. Instalar y probar en dispositivos reales; revisar bloqueos, consumo, accesibilidad y guardado.
7. Preparar icono definitivo, capturas, descripción, ficha y clasificación de contenido.
8. Publicar una política de privacidad accesible y completar Seguridad de datos según el comportamiento real de la app.
9. Revisar requisitos de cuenta de desarrollador, verificación y testing que muestre Play Console.
10. Subir el AAB firmado a una pista de pruebas y completar los pasos que exija Play Console.

La publicación y la creación de la pista de pruebas requieren acceso autorizado a la cuenta Play Console del titular. El repositorio no contiene credenciales de Play Console ni una clave de subida.


## Resultado verificado de CI — 4 de diciembre de 2026
- Ejecución GitHub Actions: [run 47441089787](https://github.com/mutantfitnessja-prog/Eca/actions/runs/47441089787), commit `d3819d575cc612a74739405c285a9a44d6c5ff72`.
- Resultado del job Android: `success`; validación de datos, pruebas del backend autenticado, pruebas unitarias Android, ensamblado `assembleDebug` y subida del artefacto finalizaron correctamente.
- Artefacto generado: `hecate-pet-beta-debug`, 12.187.817 bytes; SHA-256 `6aa89766aa22572063ddb1878670ebd5f363949a7ee5254be481c3231cfbf7b7`; caducidad indicada por GitHub: 18 de diciembre de 2026.
- Es un APK debug de beta con sufijo de paquete `.beta`; no es AAB de release, no está firmado para distribución y no se entrega como versión final.
- Este resultado confirma compilabilidad y pruebas automatizadas del código de esa revisión. No demuestra despliegue público, PvP real entre dispositivos, pagos activos ni aprobación de Google Play.

## Auditoría adicional del escaparate web
- El workflow `.github/workflows/hecate-pet-storefront.yml` valida el HTML, JavaScript, catálogo Diamond Gods y seguridad del checkout.
- La publicación en GitHub Pages está desactivada salvo que el propietario habilite Pages y defina la variable `HECATE_PAGES_ENABLED=true`; no se ha desplegado públicamente desde esta rama.
- La arena web validada es una demostración local para dos personas compartiendo dispositivo y declara expresamente que no es PvP online. No debe anunciarse como multijugador remoto.
- La validación exige que el checkout siga desactivado hasta configurar un proveedor real; la lista de 13 criaturas Diamond Gods está marcada como exclusiva de tienda y sin drops gratuitos, pero eso no implica que exista todavía un sistema de compra y concesión en servidor.
