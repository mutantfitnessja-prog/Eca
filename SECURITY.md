# Security policy — HÉCATE

## Alcance

Este repositorio coordina documentación y referencias del ecosistema HÉCATE. Los módulos de producción mantienen sus propios repositorios, cuentas, secretos y bases de datos; una incidencia debe notificarse en el repositorio o plataforma del módulo afectado.

## Cómo informar de una vulnerabilidad

No publiques secretos, datos personales, tokens, claves, exploits funcionales ni detalles que permitan atacar sistemas en una incidencia pública.

Utiliza la función **Report a vulnerability** de la pestaña Security del repositorio cuando esté disponible. Si no aparece, contacta con el propietario del repositorio por un canal privado y proporciona:
- módulo y versión afectados;
- impacto observado y condiciones necesarias;
- pasos mínimos para reproducirlo, sin acceder a datos ajenos;
- evidencia redactada, sin credenciales ni datos personales.

## Reglas de respuesta

- No probar vulnerabilidades contra cuentas, pagos o datos reales sin autorización específica.
- No modificar saldos HEC, pedidos, pagos, usuarios ni permisos durante una prueba.
- Priorizar contención, reproducción aislada, corrección revisada y verificación.
- No publicar detalles explotables antes de que exista una corrección o mitigación.

## Secretos expuestos

Si se expone una clave o token, revócalo y rótalo desde el proveedor correspondiente. Eliminarlo del último commit no invalida el secreto expuesto.
