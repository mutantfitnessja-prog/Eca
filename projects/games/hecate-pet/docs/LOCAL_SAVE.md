# Guardado local de HÉCATE PET

## Alcance actual
El prototipo Android guarda el progreso en las preferencias privadas de la aplicación del dispositivo. No existe todavía una cuenta, copia en la nube ni sincronización entre móviles. Borrar los datos de la aplicación o desinstalarla puede eliminar el progreso.

## Datos persistidos
- Nivel, experiencia y puntos PvP locales.
- Inventario de materiales.
- Identificadores de criaturas vinculadas.
- Fechas de reclamación del entrenamiento y la misión diaria.

Los puntos PvP locales son datos de prototipo: no equivalen a una clasificación competitiva ni a puntos emitidos por un servidor.

## Validación de integridad
SaveRules normaliza los datos al cargar y guardar:
- Nivel dentro del rango 1–100.
- Experiencia y puntos no negativos.
- Pilas de objetos entre 1 y 9.999; entradas vacías y cantidades cero se descartan.
- Solo se aceptan identificadores de criaturas presentes en el catálogo.
- Si la colección queda vacía o inválida, se recupera el equipo inicial de seis criaturas.

La normalización evita que datos locales malformados rompan pantallas o progresión. No sustituye la validación del servidor: en el futuro, el servidor PvP deberá ser la autoridad para cuentas, inventario competitivo, puntos, evoluciones y recompensas.

## Evoluciones
La operación de evolución se valida como una única acción de dominio: la criatura base debe estar vinculada, el objetivo no debe estar ya vinculado y deben cumplirse nivel, material y puntos requeridos. Si falla cualquier requisito, no se modifica ni el inventario ni la colección.

## Próxima migración
Antes de activar cuentas y nube, definir una versión de esquema explícita y una migración probada desde hecate_pet_save_v1. Nunca confiar en puntos PvP o recompensas recibidos del cliente.
