# HÉCATE PET — Tienda web

Tienda estática responsive, creada sin frameworks de pago ni dependencias comerciales.

## Incluye
- Portada ilustrada del archipiélago con arte SVG original, luna eclipsada, islas flotantes y cristales; no depende de un dibujo de texto o emoji.
- Sección visual del quinto mazo DIAMANTE con ilustración propia de los dragones-lobo Zeus y Thor, rareza legendaria y habilidades destacadas.
- Diseño responsive para escritorio y Android móvil, con recortes y jerarquía visual específicos para pantallas pequeñas.
- Temporada Eclipse Eterno.
- Previsualización interactiva de las dos rutas del pase de batalla y sus 100 niveles.
- Catálogo filtrable de pases, cosméticos y cristales.
- Cesta persistente en el navegador.
- Diseño adaptable a móvil y escritorio y soporte de movimiento reducido.

## Herramientas gratuitas
- GitHub para control de versiones y CI.
- GitHub Pages para alojamiento estático gratuito en repositorios públicos (requiere habilitar Pages con origen GitHub Actions en los ajustes del repositorio).
- HTML, CSS y JavaScript nativos, sin dependencias de pago.
- Krita, GIMP e Inkscape para arte 2D; Blender para modelos 3D; Godot para el cliente de juego multiplataforma.

## Arte del juego
- `assets/archipelago-hero.svg`: ilustración vectorial original de portada.
- `assets/diamond-dragons.svg`: composición de cartas legendarias Zeus y Thor.
- Los efectos de compra del mazo Diamante permanecen desactivados hasta integrar checkout y validación de propiedad en servidor.

## Vista previa local
Abrir `index.html` directamente o ejecutar:

```bash
python -m http.server 8080
```

Después visitar `http://localhost:8080` desde el navegador en el dispositivo.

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
