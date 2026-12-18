---
title: Verificación en dos pasos del administrador de plataforma
section: institution
roles: [platform_admin]
status: borrador
screens: ["seguridad"]
last_review: 2026-12-18
---

## Para qué sirve

El administrador de plataforma tiene acceso a todos los institutos, por eso ingresa con un segundo factor: además de la contraseña, un código de 6 dígitos que genera una aplicación de verificación (Google Authenticator, Authy, 1Password u otra compatible).

## Quién puede

Solo el administrador de la plataforma. Se entra desde «Seguridad».

## Pasos

1. La primera vez que ingresás, después de la contraseña, la pantalla te pide activar la verificación en dos pasos. Escaneá el código QR con tu aplicación (o escribí la clave a mano) y confirmá con el código de 6 dígitos.
2. Guardá los 10 códigos de recuperación en un lugar seguro y marcá «Guardé mis códigos en un lugar seguro» para continuar.
3. En los ingresos siguientes, escribí el código de 6 dígitos de tu aplicación.
4. Si no tenés la aplicación, usá «No tengo mi aplicación: usar un código de recuperación».
5. Para generar códigos nuevos, entrá a «Seguridad», escribí el código actual de la aplicación y tocá «Generar códigos nuevos».

## Reglas

- Cada código de recuperación sirve una sola vez. Generar códigos nuevos invalida los anteriores.
- Los códigos de la aplicación no se pueden reutilizar: si el código ya se usó, esperá al siguiente.
- Después de varios intentos fallidos, la verificación se bloquea unos minutos. Los códigos de recuperación cuentan en ese límite.
- No hay recuperación por correo. Si perdés la aplicación y los códigos, la cuenta solo se restablece desde el servidor.

## Qué pasa después

- Al verificar, ingresás al panel.
- Si entraste con un código de recuperación, la pantalla te avisa cuántos te quedan.

## Errores comunes

- «No pudimos verificar el código»: revisá el código y la hora de tu teléfono.
- «La verificación venció»: volvé a ingresar con tu usuario y contraseña.
- «Demasiados intentos»: esperá el tiempo que indica la pantalla.
