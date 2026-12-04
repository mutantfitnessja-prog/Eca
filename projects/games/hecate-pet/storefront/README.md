# HÉCATE PET — Tienda web

Tienda estática responsive, creada sin frameworks de pago ni dependencias comerciales.

## Incluye
- Portada de fantasía oscura con identidad negro, violeta y oro lunar.
- Temporada Eclipse Eterno.
- Pase de batalla conectado al XP y recompensas gratuitas del servidor (requiere iniciar sesión); ruta premium bloqueada mientras no exista pago verificado.
- Grimorio web con las 90 cartas tácticas oficiales, búsqueda y filtros por familia.
- Constructor local de mazos de 20 cartas con límites de copias y rareza, cuatro mazos iniciales oficiales y exportación JSON.
- Catálogo filtrable de pases, cosméticos y cristales.
- Cesta de demostración persistente en el navegador; no procesa pagos.
- Panel de cuenta: registro, inicio/cierre de sesión, inventario, perfil PvP, historial, clasificación, misiones y reclamación de recompensas.
- Sincronización de mazos con el backend autenticado.
- Diseño adaptable a móvil y escritorio y soporte de movimiento reducido.

## Herramientas gratuitas
- GitHub para control de versiones y CI.
- GitHub Pages para alojamiento estático gratuito en repositorios públicos (requiere habilitar Pages con origen GitHub Actions en los ajustes del repositorio).
- HTML, CSS y JavaScript nativos, sin dependencias de pago.
- Krita, GIMP e Inkscape para arte 2D; Blender para modelos 3D; Godot para el cliente de juego multiplataforma.

## Vista previa en Android (Termux)
Desde la raíz del repositorio, entrar en la carpeta `projects/games/hecate-pet/storefront` y ejecutar:

```bash
bash preview-termux.sh
```

Abrir `http://127.0.0.1:8081/` en Chrome del mismo teléfono. Para instalar lo necesario en Termux: `pkg install git python -y`. Si todavía no tienes el repositorio, clónalo con `git clone https://github.com/mutantfitnessja-prog/Eca.git` y entra en `Eca/projects/games/hecate-pet/storefront`. Para detener el servidor, pulsa CTRL+C.

También se puede abrir `index.html` directamente, pero el servidor local evita restricciones del navegador sobre archivos y recursos.

## Conectar la cuenta de juego
1. Desplegar el backend de `projects/games/hecate-pet/server` con HTTPS y configurar `HECATE_PVP_JWT_SECRET` (mínimo 32 caracteres aleatorios) y una base de datos persistente mediante `HECATE_PVP_DB`.
2. Configurar `HECATE_CORS_ORIGINS` con el origen exacto del sitio web publicado, por ejemplo `https://<usuario>.github.io`; no usar comodines en producción.
3. En la web, abrir «Cuenta del jugador», introducir la URL HTTPS del backend y crear cuenta o iniciar sesión.
4. La web consulta `/v1/auth/me`, `/v1/battle-pass/eclipse-1` y `/v1/store/inventory`. El XP del pase se concede en el servidor al liquidar duelos PvP (100 XP por victoria y 60 por derrota); la web no puede inventar niveles.
5. Las recompensas gratuitas se reclaman con `POST /v1/battle-pass/claim`; el servidor valida XP, evita duplicados y actualiza inventario. El token solo se mantiene en `sessionStorage` durante la sesión del navegador.

La tienda no puede conectarse a un backend HTTP desde una página HTTPS; usa siempre HTTPS en producción. Si el servidor no está desplegado o CORS no permite el origen del frontend, la cuenta mostrará el error de conexión.

## Pagos y entrega de recompensas
**Desactivados en esta versión.** Los importes son ejemplos editables y no se procesa ningún cobro. Antes de vender:
1. Elegir un proveedor sin cuota mensual obligatoria (por ejemplo, Payhip con comisión por venta, o una tienda autohospedada con WooCommerce).
2. Crear los productos y enlaces de pago reales.
3. Configurar el proveedor mediante una integración de servidor; nunca confiar en el navegador para conceder objetos.
4. Validar firmas de webhooks, idempotencia, reembolsos, impuestos/IVA, protección de menores y términos de compra.
5. Conectar las compras verificadas a la cuenta de juego y al ledger de recompensas del servidor.

No rellenar `CHECKOUT_URLS` con enlaces inventados. La cesta muestra una advertencia mientras no exista una integración real.

## Publicación
El workflow `.github/workflows/hecate-pet-storefront.yml` valida JavaScript y estructura HTML y publica el contenido en GitHub Pages. Para publicarla gratis, en GitHub abrir Settings → Pages y elegir **GitHub Actions** como Build and deployment source. Después, en Settings → Secrets and variables → Actions → Variables, crear `HECATE_PAGES_ENABLED` con valor `true`. La URL pública aparecerá en el deployment del workflow. Hasta entonces, CI valida el sitio pero omite el despliegue.

## Política comercial
Los pases pueden desbloquear aspectos, emotes, marcos, efectos visuales y otros elementos cosméticos. No vender estadísticas, victorias, puntos PvP ni ventajas de combate.
