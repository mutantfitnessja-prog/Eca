# Arquitectura HÉCATE

## Modelo
Este repositorio es el índice central. Los proyectos con código o activos propios permanecen en repositorios separados.

## Reglas de separación
- Editorial: manuscritos, cubiertas, metadatos editoriales y paquetes de publicación.
- Kron: canon narrativo, personajes, cronología, reliquias y libros de la saga.
- Studio: aplicación creadora web y Android mediante Termux.
- Games: código, recursos y documentación de videojuegos.

## Seguridad
- Nunca versionar `.env`, tokens, contraseñas, claves de firma Android ni credenciales de Shopify.
- Mantener permisos mínimos por repositorio.
- No copiar datos privados entre áreas sin necesidad.
- Toda migración debe preservar el repositorio de origen y su historial hasta verificarla.

## Flujo de cambios
1. Inventariar origen y destino.
2. Copiar a una rama o repositorio de destino.
3. Validar archivos y enlaces.
4. Revisar diferencias.
5. Integrar solo tras verificación.
