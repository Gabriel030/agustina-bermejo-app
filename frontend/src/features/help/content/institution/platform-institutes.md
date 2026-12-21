---
title: Ver y registrar institutos en el panel central
section: institution
roles: [platform_admin]
status: borrador
screens: ["institutos"]
last_review: 2026-12-18
---

## Para qué sirve

Para ver los institutos conectados al panel central, saber si cada uno responde y pedirle que prenda o apague un módulo.

## Quién puede

Solo el administrador de la plataforma. Se entra desde «Institutos».

## Pasos

1. Entrá a «Institutos». Elegí el ambiente, «Producción» o «Desarrollo». Cada fila muestra el nombre, la versión instalada, la última conexión y si está conectado o sin conexión.
2. Para sumar uno nuevo, tocá «Registrar instituto», completá el nombre, el ambiente, la dirección web y, si querés, el servidor donde corre, y confirmá.
3. Se muestra la credencial del instituto una sola vez. Copiala y guardala antes de cerrar la ventana: después no se puede volver a ver.
4. Para ver el detalle, tocá el instituto. En «Módulos» podés pedir que se prenda o apague uno, con un motivo de al menos 5 caracteres. En «Historial» ves los pedidos y su resultado.

## Reglas

- El instituto toma el pedido en su próxima consulta, cada 5 minutos. Hasta entonces el pedido figura como pendiente.
- Un instituto que no consulta hace más de 15 minutos figura como «Sin conexión».
- El modo de Facturación no se cambia desde el panel: se define en el propio instituto.

## Qué pasa después

- El pedido queda pendiente y pasa a «Aplicado» o «Rechazado por el instituto» cuando el instituto responde.

## Errores comunes

- «Ya hay un instituto registrado con ese nombre»: elegí otro nombre.
- «El panel central no está activado en esta instalación»: esta instalación no funciona como panel.
