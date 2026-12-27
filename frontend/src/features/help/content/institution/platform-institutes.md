---
title: Ver y registrar institutos en el panel central
section: institution
roles: [platform_admin]
status: publicado
screens: ["institutos", "institutos/:instituteId"]
last_review: 2026-12-24
---

## Para qué sirve

Para ver los institutos conectados al panel central, saber si cada uno responde y pedirle que prenda o apague un módulo.

## Quién puede

Solo el administrador de la plataforma. Se entra desde «Institutos».

## Pasos

1. Entrá a «Institutos». Elegí el ambiente, «Producción» o «Desarrollo». Cada fila muestra el nombre, la versión instalada, la última conexión y si está conectado o sin conexión.
2. Para sumar uno nuevo, tocá «Registrar instituto», completá el nombre, el ambiente, la dirección web y, si querés, el servidor donde corre. Completá también los datos del **Primer ADMIN** (nombre, apellido, mail, tipo y número de documento) y confirmá: al instituto le llega el alta y esa persona recibe un mail con una contraseña temporal cuando la instalación se conecte.
3. Se muestra la credencial del instituto una sola vez. Copiala y guardala antes de cerrar la ventana: después no se puede volver a ver.
4. Para ver el detalle, tocá el instituto. Arriba figuran su dirección web, la versión, la última comunicación y si está conectado. Si el mismo instituto está registrado en el otro ambiente, un enlace lleva a él. El detalle tiene seis solapas:
   - **Datos:** cambiás el **Nombre** y la **Dirección web** (tiene que empezar con https://) y guardás con **Guardar cambios**, o tocás **Descartar**. Cambiar la dirección acá solo actualiza el registro del panel; el dominio del servidor se cambia aparte.
   - **ADMINs:** lista de administradores del instituto con su estado (**Activo** o **De baja**). Con **Agregar ADMIN** pedís un alta (nombre, apellido, mail, tipo y número de documento); tocando una persona pedís otros cambios. Abajo, **Pedidos al instituto** muestra los pendientes o rechazados.
   - **Logos:** cambiás el logo principal, el logo oscuro y el ícono de la app. Elegí el archivo, revisá el nombre y el tamaño y confirmá; para sacar el logo oscuro, tocá **Quitar** y confirmá. Sin logo oscuro, el instituto usa el principal.
   - **Módulos:** pedís prender o apagar un módulo, con un motivo de al menos 5 caracteres.
   - **Historial:** fecha, módulo, cambio, quién lo pidió, motivo y resultado de cada pedido.
   - **Credencial:** **Revocar y generar otra** invalida la clave actual y muestra una nueva una sola vez.

## Reglas

- El instituto toma el pedido en su próxima consulta, cada 5 minutos. Hasta entonces el pedido figura como pendiente.
- Un instituto que no consulta hace más de 15 minutos figura como «Sin conexión». En su detalle aparece el aviso «El instituto está sin conexión»: los cambios que pidas quedan pendientes y se aplican cuando vuelva.
- Los pedidos de ADMINs también los toma el instituto en su próxima consulta y figuran como **Cambio pendiente** hasta entonces. Pasan a **Aplicado** o **Rechazado por el instituto** (por ejemplo, si el mail ya lo usa otra persona o si era el único ADMIN activo).
- Al revocar la credencial, el instituto deja de informar su estado y de recibir cambios de módulos hasta que se cargue la nueva en su instalación.
- Los logos y el ícono se aplican en el instituto en hasta 5 minutos. Si enviás otro archivo del mismo logo antes, reemplaza al pedido pendiente.
- El modo de Facturación no se cambia desde el panel: se define en el propio instituto.

## Qué pasa después

- El pedido queda pendiente y pasa a «Aplicado» o «Rechazado por el instituto» cuando el instituto responde.

## Errores comunes

- «Ya hay un instituto registrado con ese nombre»: elegí otro nombre.
- «El panel central no está activado en esta instalación»: esta instalación no funciona como panel.
