# Preparación para Google Play

A 1 de diciembre de 2026, las aplicaciones nuevas y sus actualizaciones deben orientar su compilación a Android 16 / API 36 o superior. Este proyecto fija compileSdk y targetSdk en 36 como punto de partida; hay que volver a verificar el requisito oficial antes de cada envío.

## Antes de publicar
- Generar Android App Bundle (.aab) firmado con una clave de subida custodiada por el propietario.
- No guardar claves, contraseñas ni tokens en Git.
- Completar ficha de tienda, icono, capturas, descripción y clasificación de contenido.
- Publicar política de privacidad y declarar correctamente los datos recopilados.
- Completar formulario de seguridad de datos y clasificación IARC.
- Probar en dispositivos reales, distintos tamaños y versiones Android.
- Verificar estabilidad, accesibilidad, permisos mínimos y consumo de batería.
- Si hay cuentas, ofrecer el flujo de eliminación de cuenta requerido por Google Play.
- Revisar políticas vigentes sobre contenido generado por usuarios, chat, compras y anuncios si se incorporan.

Este repositorio no contiene firma de producción ni credenciales. La publicación requiere una cuenta Play Console del titular y su aprobación.
