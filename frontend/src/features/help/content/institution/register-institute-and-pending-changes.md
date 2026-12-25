---
title: Registrar un instituto y aplicar cambios en bloque
section: institution
roles: [platform_admin]
status: publicado
screens: ["institutos/nuevo", "institutos/:instituteId"]
last_review: 2026-12-24
---

## Para qué sirve

Para dar de alta un instituto nuevo en el panel central, con sus logos y su primer ADMIN, en una sola pantalla. Y para cambiar el nombre, la dirección web o los logos de un instituto ya registrado revisando todo junto antes de enviarlo.

## Quién puede

Solo el administrador de la plataforma. Se entra desde «Institutos».

## Pasos

Registrar un instituto:

1. Entrá a «Institutos» y tocá «Registrar instituto». Se abre la página «Nuevo instituto».
2. En «Instituto» completá el nombre, el ambiente, la dirección web y, si querés, el servidor donde corre.
3. En «Logos» elegí el logo principal y el ícono de la app, que son obligatorios. El logo oscuro es opcional. Cada archivo muestra una vista previa.
4. En «Primer ADMIN» completá nombre, apellido, mail, tipo y número de documento.
5. Mirá el texto de la barra de abajo: dice qué falta («Para crear falta: logo principal, ícono de la app») o «Listo para crear». Cuando está listo, tocá el botón para crear.
6. Se muestra «Instituto registrado» y la credencial del instituto una sola vez. Copiala y guardala antes de cerrar: después no se puede volver a ver.
7. Si algún logo no se pudo enviar, la pantalla dice «Instituto registrado, pero faltan logos» y ofrece «Reintentar el envío de logos». El instituto ya quedó creado.

Cambiar datos o logos de un instituto registrado:

1. Entrá al detalle del instituto. En «Datos» editá el nombre o la dirección web; en «Logos» elegí los archivos nuevos. Cada archivo elegido muestra «Archivo elegido» y se puede sacar con «Descartar … elegido».
2. Aparece la barra «Cambios por aplicar». Con «Descartar» y la confirmación «¿Descartar los cambios?» volvés al estado anterior.
3. Tocá «Revisar cambios». Se abre «Revisar cambios» con la lista de lo que se va a enviar. Confirmá.
4. Quitar el logo oscuro no pasa por la barra: se confirma y se aplica enseguida.

## Reglas

- La dirección web tiene que empezar con https://. Cambiarla acá solo actualiza el registro del panel; el dominio del servidor se cambia aparte.
- Los cambios se aplican cuando el servidor del instituto se conecte, en hasta 5 minutos. Si el instituto figura «Sin conexión» quedan pendientes hasta que vuelva.
- Los datos se envían primero y los logos después.
- Si cancelás la página de alta antes de crear, no se registra nada.

## Qué pasa después

El instituto aparece en «Institutos» y su primer ADMIN recibe un mail con una contraseña temporal cuando la instalación se conecte. Los cambios enviados figuran en «Historial» como pendientes hasta que el instituto responde.

## Errores comunes

- «Ya hay un instituto registrado con ese nombre»: elegí otro nombre.
- Archivo de logo rechazado: el mensaje dice el motivo; elegí otro archivo y reintentá el envío.
- Cerrar la pantalla mientras dice «Creando, no cierres esta pantalla»: esperá a que termine para no perder la credencial.
