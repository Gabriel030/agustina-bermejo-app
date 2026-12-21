# Runbook: ingreso con huella (passkeys)

Qué hacer en el servidor para prender, apagar y mantener el ingreso con huella (épica E65, issue #2539). La spec completa está en [`docs/specs/e65-passkeys.md`](../specs/e65-passkeys.md); la tabla de variables, en [`README.md`](README.md#primer-despliegue) (sección «Primer despliegue»). Este documento no repite las variables: dice qué hacer con ellas.

## 1. Cómo funciona, en una línea por pieza

- La huella (passkey) queda guardada en el dispositivo de la persona; el servidor guarda solo la clave pública en `person_passkey`, junto con el dominio en el que se registró (`rp_id`).
- El navegador solo la ofrece en un **contexto seguro** (HTTPS, o `localhost` en desarrollo) y para el **mismo dominio** con que se registró.
- La contraseña sigue funcionando siempre: apagar la función o perder un celular nunca deja a nadie afuera.

## 2. Prenderlo

1. Confirmar que la plataforma se abre por HTTPS con dominio (por ejemplo `https://plataforma.agustinabermejo.edu.ar`) desde fuera y desde la red del instituto. **No verificado desde el repositorio**: es un dato de la coordinación.
2. En el `.env` del servidor:
   ```
   PASSKEY_ENABLED=true
   PASSKEY_RP_ID=plataforma.agustinabermejo.edu.ar
   PASSKEY_ALLOWED_ORIGINS=https://plataforma.agustinabermejo.edu.ar
   ```
3. Redesplegar el backend (`deploy/deploy.sh`, ver [`README.md`](README.md)). Si `PASSKEY_RP_ID` o `PASSKEY_ALLOWED_ORIGINS` no son válidos el backend **no arranca** y lo dice en el log: es a propósito.
4. Comprobar: `curl -s https://plataforma.agustinabermejo.edu.ar/api/auth/passkey/availability` responde `{"available":true}` (el proxy de Caddy publica la API bajo `/api`). En la pantalla de ingreso aparece «Ingresar con huella».
5. Correr la lista de prueba manual de la sección 7 con al menos un celular.

## 3. Apagarlo

Poner `PASSKEY_ENABLED=false` y redesplegar. Los endpoints de huella responden 404, el botón de ingreso y la sección de Mi perfil desaparecen, y todos entran con contraseña. Las huellas guardadas **no se borran**: al volver a prender, siguen sirviendo si el dominio no cambió.

## 4. Por qué no funciona por IP en la red local

WebAuthn no acepta una IP como dominio ni funciona sin HTTPS. Entrando por `http://192.168.x.x` el navegador no ofrece la huella y la app oculta el botón (en Mi perfil explica que la página no lo permite). No hay configuración que lo arregle: la salida es entrar por el dominio HTTPS, con DNS local si hace falta (decisión DC-82, Q1).

## 5. Cambio de dominio

Las huellas quedan atadas al dominio con que se registraron (`person_passkey.rp_id`). Si cambia `PASSKEY_RP_ID`:

- Todas las huellas registradas quedan **huérfanas**: el navegador no las ofrece en el dominio nuevo y el servidor no las acepta. Nadie queda afuera porque la contraseña sigue sirviendo.
- Cada persona tiene que volver a activar la huella en Mi perfil desde el dominio nuevo.
- Antes del cambio, avisar a los usuarios con un comunicado. Para saber a cuántas personas afecta:
  ```sql
  select rp_id, count(distinct person_id) as personas, count(*) as huellas
  from person_passkey where revoked_at is null group by rp_id;
  ```
- Un subdominio nuevo **dentro** del mismo dominio (por ejemplo sumar `https://app.plataforma.agustinabermejo.edu.ar` a `PASSKEY_ALLOWED_ORIGINS` sin tocar `PASSKEY_RP_ID`) no rompe nada.

## 6. Revocar las huellas de una persona (celular perdido o robado)

- La propia persona: desde otro equipo, con su contraseña, Mi perfil › Seguridad › «Quitar».
- La administración: Director y Administrativo tienen el permiso «Ver y revocar las huellas de ingreso de otra persona» (`identity.passkeys.revoke`) y revocan desde el legajo de la persona, con motivo obligatorio. Se revocan todas sus huellas, se cierran todas sus sesiones y queda en auditoría. **Disponible desde la rebanada S4** (PR pendiente al escribir esto).
- Emergencia sin la pantalla (solo si S4 todavía no está en producción): marcar las huellas como revocadas por SQL. **No cierra las sesiones abiertas ni deja auditoría**: además, restablecer la contraseña de la persona desde su legajo, que sí cierra sesiones.
  ```sql
  update person_passkey
  set revoked_at = now(), revoke_reason = 'Revocación manual: <motivo>'
  where person_id = <id> and revoked_at is null;
  ```

## 7. Lista de prueba manual en dispositivos reales

La prueba automática (`e2e/specs/flows/passkey-login.spec.js`, autenticador virtual de Chromium) cubre el flujo, no los dispositivos. Antes de anunciar la función al instituto, con `PASSKEY_ENABLED=true` en el dominio HTTPS, recorrer en cada dispositivo de la tabla:

| Dispositivo | Navegador |
|---|---|
| iPhone | Safari |
| iPhone, app instalada en la pantalla de inicio (PWA) | — |
| Android | Chrome |
| Android, app instalada (PWA) | — |
| Computadora con Windows Hello | Chrome o Edge |
| Mac con Touch ID | Safari o Chrome |

Pasos en cada uno (anotar fecha, dispositivo y resultado en [`docs/testing/local-test-log.md`](../testing/local-test-log.md)):

1. Ingresar con contraseña, Mi perfil › Seguridad › «Activar ingreso con huella»; confirmar con huella, rostro o PIN; ponerle nombre. Aparece en la lista.
2. Cerrar sesión y tocar «Ingresar con huella». Entra sin pedir contraseña.
3. Con la verificación en dos pasos activa: entra directo; encendiendo «Pedir también el código…», pide el código.
4. Cancelar el pedido del dispositivo: aparece el aviso de cancelación y se puede seguir con contraseña.
5. Renombrar y quitar el dispositivo; después de quitarlo, «Ingresar con huella» avisa que no hay huella activada.
6. Abrir la plataforma por la IP de la red local: no aparece el botón y Mi perfil explica que la página no lo permite.
7. Con S4 en producción: revocar desde el legajo con un Administrativo; la sesión del celular se cierra y la huella deja de servir.

Si en la PWA de iPhone falla el paso 2, el plan de contingencia de la spec (sección 5.10) es dejar el botón y sumar «Abrir en el navegador»; la contraseña queda de respaldo.

## 8. Diagnóstico rápido

| Síntoma | Causa probable | Qué hacer |
|---|---|---|
| El backend no arranca tras prenderlo | `PASSKEY_RP_ID` es una IP, tiene mayúsculas o esquema, o un origen no es `https://` del mismo dominio | Leer el log del arranque y corregir el `.env` |
| No aparece «Ingresar con huella» | `PASSKEY_ENABLED=false`, la página no es HTTPS o se entró por IP | Sección 2 y 4 |
| «No encontramos una huella activada…» | La huella se quitó, se revocó o es de otro dominio | Ingresar con contraseña y volver a activarla |
| «Por seguridad, ingresá con tu contraseña.» | Pasaron `PASSKEY_MAX_DAYS_WITHOUT_PASSWORD` días sin ingresar con contraseña | Ingresar una vez con contraseña |
| Muchos 429 en el ingreso con huella | Límite `auth.rate-limit.passkey.*` (10 por minuto por defecto) | Esperar; revisar si es un ataque antes de subir el límite |
