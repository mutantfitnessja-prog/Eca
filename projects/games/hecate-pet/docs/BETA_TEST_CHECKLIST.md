# HÉCATE PET — lista de pruebas de beta 0.3.0-beta03

## Artefacto generado
- Workflow: [Android beta build](https://github.com/mutantfitnessja-prog/Eca/actions/runs/47322427672)
- Resultado CI: **success**.
- Artefacto: `hecate-pet-beta-debug` (ZIP con APK debug).
- Tamaño del artefacto: 12,057,709 bytes.
- SHA-256 del ZIP publicado por GitHub: `f0b90e38191267f4a2cf5711466b79bdedf38381e993a0e69abbaf31cb7a0a48`.
- Retención del artefacto: hasta 14 días desde la compilación.

## Qué ha superado la compilación
- Validación de datos de criaturas e islas.
- Pruebas autenticadas del backend PvP.
- Pruebas unitarias Android.
- Ensamblado de APK debug.
- Publicación del artefacto de beta.

## Instalación manual
1. Abrir el enlace del workflow e iniciar sesión en GitHub si lo solicita.
2. En la sección **Artifacts**, descargar `hecate-pet-beta-debug`.
3. Extraer el ZIP y localizar el APK.
4. En Android, permitir temporalmente la instalación desde la fuente usada para abrir el APK.
5. Instalar y abrir Hécate Pet. No es una versión firmada para distribución pública.

## Pruebas funcionales en dispositivo
- [ ] Inicio, navegación inferior y adaptación a pantalla estrecha.
- [ ] Bestiario: abrir fichas y comprobar nombres, elementos y rarezas.
- [ ] Reclutamiento: obtener criaturas y comprobar el límite de equipo.
- [ ] Islas: reclamar una expedición y confirmar que no se duplica en el mismo día.
- [ ] Refugio: comprobar XP, nivel y materiales.
- [ ] Evolución: confirmar bloqueo por nivel, puntos PvP y material; evolucionar cuando se cumplan.
- [ ] Cartas: consultar cartas y mazos sin activar un modo PvE.
- [ ] Tienda: consultar los ocho cosméticos; comprobar que no se ofrecen cobros reales.
- [ ] Pase y misiones: verificar que indican claramente cuándo necesitan cuenta y servidor.
- [ ] Cerrar y volver a abrir la app: confirmar persistencia local.
- [ ] Arena: consultar perfil competitivo y comprobar ELO, victorias, derrotas y puesto.
- [ ] Clasificación: avanzar y retroceder páginas; comprobar que el jugador propio queda resaltado.

## Pruebas de seguridad de cuenta
- [ ] Introducir una contraseña incorrecta cinco veces y confirmar el bloqueo temporal del siguiente intento.
- [ ] Iniciar sesión correctamente y confirmar que se restablece el contador de fallos.
- [ ] Confirmar que una sesión caducada solicita autenticación de nuevo.

## Pruebas PvP online entre dos personas
Requieren URL HTTPS de staging, dos cuentas distintas y dos dispositivos:
- [ ] Configurar la URL del servidor en Arena en ambos dispositivos.
- [ ] Registrar o iniciar sesión con dos cuentas.
- [ ] Seleccionar tres criaturas distintas y guardar la formación.
- [ ] Entrar en cola desde ambos dispositivos y emparejar.
- [ ] Ejecutar ataque, habilidad, guardia y cambio de criatura por turnos.
- [ ] Confirmar actualización de vida, turno y revisión desde el servidor.
- [ ] Probar pérdida de red, reconexión y ventana de gracia.
- [ ] Confirmar resultado, ELO, puntos PvP y liquidación una sola vez.

## Límites conocidos
- El CI confirma que el código compila y supera las pruebas automatizadas; no sustituye la instalación y prueba visual en un teléfono.
- El servidor necesita despliegue HTTPS y configuración de producción/staging antes de una partida real.
- Los retratos actuales son gráficos vectoriales/Canvas animados; todavía no son ilustraciones pintadas finales.
- La tienda permanece en modo catálogo: pagos reales desactivados hasta integrar proveedor y webhook verificado.
- Este APK debug no es una publicación de Google Play ni un APK firmado de distribución.
