# Arquitectura HÉCATE — modelo de origen único

## Puerta central
HÉCATE EMPIRE es el índice y dashboard de entrada: https://hecate-empire.hatchable.site/ . Directorio, operaciones, comercio canónico y archivo se muestran en la página raíz. Las rutas heredadas /modules y /ops redirigen a secciones de esa página.

## Módulos separados
- MINER: producto y tienda canónica de minería virtual HEC.
- CARDS: juego 2D de cartas independiente.
- PET: Tamagotchi independiente de CARDS.
- STUDIO: workspace de creación; no publicar sin autenticación y worker aislado.
- EDITORIAL/Kron: manuscritos y producción editorial.
- MINER COMMERCE: entorno auxiliar archivado; no aparece en navegación y conserva su historial.

## Separación de datos
Cada módulo conserva cuentas, permisos, bases de datos, carteras, saldos y pedidos. No se fusionan por coincidencia de email ni se copian cookies. HEC permanece como crédito virtual interno de MINER y no se suma a ingresos en EUR.

## Un único origen HTTP
El dashboard actual unifica la entrada y navegación, pero MINER y CARDS siguen en dominios Hatchable separados; PET, STUDIO y EDITORIAL no tienen despliegue web conectado. Para un host único con rutas internas se necesita dominio propio, DNS y reverse proxy (Cloudflare Worker/Pages o Nginx), además de adaptar rutas absolutas, OAuth, cookies SameSite/Secure, CSP, CORS, recursos y WebSockets. No usar iframes cruzados como sustituto.

## Seguridad
- Nunca versionar archivos .env, tokens, contraseñas, claves de firma Android ni credenciales comerciales.
- Mantener permisos mínimos por repositorio.
- Preservar fuentes originales y el historial de Git.
- Migrar desde copias versionadas, con pruebas y rollback.
- No activar pagos ni recompensas sin pruebas sandbox, entrega idempotente y aprobación final.
