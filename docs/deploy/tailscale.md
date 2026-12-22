# Acceso por Tailscale al DEV, con HTTPS (E69, #2574)

Objetivo: que el dueño entre al DEV desde el navegador de la Mac y desde su celular, **con HTTPS y un dominio válido**, para probar en el aparato real el ingreso con huella ([`passkeys.md`](passkeys.md), E65) y la foto con cámara (E66). Complementa [`mapa-infraestructura.md`](mapa-infraestructura.md) y la sección «Entorno de ensayo» de [`README.md`](README.md). Todo lo de acá se aplica **en el servidor** y en el panel de Tailscale; el repo solo trae la configuración versionada y los scripts. Ningún dato de cuenta, correo, clave o IP real está en este documento: los marcadores van entre `<...>`.

Cada afirmación dice si está **medido** (lo registró el issue #2574 con comandos reales) o **NO VERIFICADO** (nadie lo corrió todavía).

## 1. Qué pasa hoy y por qué no alcanza

- **Medido** (#2574): el DEV responde 200 desde el propio servidor en `http://<IP 100.x>:8080`. Desde la Mac por Tailscale, 8080 y 8443 agotan el tiempo y el 22 sí funciona. El servidor figura como «Shared in»: pertenece a otra cuenta de Tailscale y está compartido con la del dueño.
- Un puerto abierto en el servidor pero con timeout desde afuera, con el 22 funcionando, apunta a un filtro: las reglas de acceso (*Access controls*) de la cuenta dueña del nodo, o el firewall del servidor. **NO VERIFICADO cuál**: lo decide `deploy/tailscale/diagnose.sh` (sección 3).
- Aunque se abriera el 8080, seguiría sin servir para huella ni cámara: son funciones de **contexto seguro**. `http://100.x:8080` no lo es. Hace falta HTTPS con un nombre de dominio, y ese nombre es el que se usa como `PASSKEY_RP_ID`.

## 2. Opciones

| | **A. `tailscale serve` (recomendada)** | **B. `tailscale funnel`** | **C. Dominio propio por Caddy** |
|---|---|---|---|
| Quién lo ve | Solo los dispositivos de la tailnet | **Cualquiera en internet** | Solo la tailnet si el DNS apunta a la IP 100.x |
| Dirección | `https://<servidor>.<tailnet>.ts.net` | La misma, pública | `https://dev.<dominio del instituto>` |
| Certificado | Let's Encrypt, lo emite y renueva Tailscale | Igual | Caddy con desafío DNS-01 (HTTP-01 no llega: CGNAT y solo-tailnet) |
| Riesgo | Bajo: el DEV sigue sin salir a internet | **Alto**: el DEV tiene cuentas demo con clave conocida (`../context/test-users.md`) | Medio: depende de la API del DNS (DonWeb: **NO VERIFICADO** que tenga) |
| Costo | Sin costo; requiere que el administrador de la tailnet active HTTPS | Sin costo; además hay que habilitar el atributo `funnel` en las reglas; límites de ancho de banda de Tailscale | Un plugin DNS en una imagen propia de Caddy y mantenerlo |
| Sirve para huella y cámara | Sí | Sí | Sí |
| Efecto de la huella | La huella queda atada al nombre `*.ts.net` | Ídem | Ídem con el dominio propio |

**Recomiendo A.** Resuelve el objetivo (probar en el celular real) sin exponer el DEV. B solo se justifica si alguien sin Tailscale tuviera que probar; el script lo rechaza mientras el DEV tenga el perfil demo. C descarta: es más trabajo y no aporta nada que A no dé para probar.

Dos advertencias que valen para A y B: el nombre `<servidor>.<tailnet>.ts.net` queda en los registros públicos de transparencia de certificados (cualquiera puede ver que existe, no entrar); y las huellas registradas en este nombre **no sirven en producción** (otro `rpId`: ver `passkeys.md`, sección 5). Para ensayar hay que registrarlas de nuevo en el dominio real.

## 3. Paso a paso (opción A)

Quién hace cada paso: **[ADM]** el administrador de la cuenta dueña del nodo; **[SRV]** quien tenga SSH al servidor; **[DUEÑO]** Gabriel.

### 3.1 [ADM] Panel de Tailscale

1. *DNS*: activar **MagicDNS** y **HTTPS Certificates**. Sin esto `tailscale serve` no puede emitir el certificado. **NO VERIFICADO** que una cuenta con el nodo compartido muestre el mismo nombre al invitado.
2. *Access controls* (reglas de acceso): permitir al dueño llegar al puerto 443 del servidor, y de paso dejar el principio de menor acceso que ya estaba pendiente en el dossier: el puente solo llega al 8081. Bloque de referencia (HuJSON, los marcadores se reemplazan por los nombres reales; si el servidor no tiene etiqueta, usar su nombre o su correo como destino):
   ```
   "grants": [
     {"src": ["<usuario-del-dueño>"], "dst": ["<servidor-instituto>"], "ip": ["tcp:22", "tcp:443"]},
     {"src": ["<puente>"],            "dst": ["<servidor-instituto>"], "ip": ["tcp:8081"]}
   ]
   ```
   Si ya hay una regla que permite todo, no hace falta nada de esto para el dueño: agregar solo la del puente cuando se pueda comprobar que no corta producción (**probar antes que el puente siga entregando `https://plataforma...`**). Solo para la opción B se suma además `"nodeAttrs": [{"target": ["<servidor-instituto>"], "attr": ["funnel"]}]`.
3. Si el diagnóstico del paso 3.2 mostró que el filtro era de las reglas de la cuenta, este bloque es el arreglo. Si era `ufw`, ver 3.2.

### 3.2 [SRV] Diagnóstico (solo lectura)

```bash
sudo deploy/tailscale/diagnose.sh
```

Imprime versión y estado de Tailscale, quién escucha en 8080/8443, las reglas de `ufw` sobre `tailscale0` y la cadena `DOCKER-USER`, y una guía de lectura. Pegar la salida en el issue #2574 **sin** nombres de cuenta. Desde la Mac: `tailscale ping <servidor>` y `nc -vz <IP 100.x> 8080`.

Si el filtro es `ufw` (solo el 22 permitido sobre `tailscale0`), agregar lo que haga falta, por ejemplo `sudo ufw allow in on tailscale0 to any port 443 proto tcp`. `tailscale serve` escucha en la interfaz de Tailscale; `ufw` sí lo filtra, a diferencia de los puertos publicados por Docker.

### 3.3 [SRV] Levantar el DEV con el puerto de loopback

El Caddy del DEV publica solo en la IP 100.x. Para que `tailscale serve` tenga a quién hablar, el overlay `deploy/staging/docker-compose.tailscale.yml` suma `127.0.0.1:8088` (cambia con `TS_SERVE_PORT`). Con la carpeta de DEV (`/home/agustina-bermejo-dev`):

```bash
export DEPLOY_COMPOSE_FILE="docker-compose.prod.yml deploy/staging/docker-compose.staging.yml deploy/staging/docker-compose.tailscale.yml"
sc="docker compose --env-file deploy/.env.staging -f docker-compose.prod.yml -f deploy/staging/docker-compose.staging.yml -f deploy/staging/docker-compose.tailscale.yml"
$sc up -d --no-deps caddy
curl -fsS -o /dev/null http://127.0.0.1:8088/ && echo "Caddy DEV responde en loopback"
```

Con `DEPLOY_COMPOSE_FILE` así, los despliegues siguientes de DEV (`deploy.sh`) conservan el puerto. **NO VERIFICADO** que `deploy.sh` acepte tres archivos en esa variable; si no, usar `$sc up -d --no-deps caddy` después de cada despliegue.

### 3.4 [SRV] Publicar con HTTPS

```bash
deploy/tailscale/serve-dev.sh apply
```

Es idempotente: repetirlo deja la misma configuración. Imprime la dirección y las variables que hay que poner. `deploy/tailscale/serve-dev.sh status` muestra qué se publica y `off` lo quita. **NO VERIFICADO**: la sintaxis `tailscale serve --bg --https=443 <url>` es la de Tailscale 1.52 o posterior; con una versión anterior el comando falla y hay que actualizar el cliente.

### 3.5 [SRV] Variables del DEV

En `deploy/.env.staging`, con el nombre que imprimió el paso anterior (`<FQDN>`):

```
CORS_ALLOWED_ORIGINS=https://<FQDN>
FRONTEND_BASE_URL=https://<FQDN>
BACKEND_BASE_URL=https://<FQDN>/api
REFRESH_COOKIE_SECURE=true
PASSKEY_ENABLED=true
PASSKEY_RP_ID=<FQDN>
PASSKEY_ALLOWED_ORIGINS=https://<FQDN>
```

Luego redesplegar el backend de DEV (`deploy/deploy.sh <sha> --env-file deploy/.env.staging`, ver README). Con `REFRESH_COOKIE_SECURE=true` el ingreso por el viejo `http://<TS_NAME>:8080` deja de mantener la sesión: usar solo la dirección HTTPS. Si el backend no arranca, el log dice qué valor de `PASSKEY_*` no es válido (`passkeys.md`, sección 8).

Opcional, para que el log y el límite de pedidos vean la IP real de quien entra: `CADDY_TRUSTED_PROXIES=172.16.0.0/12` (el pedido llega desde la red de Docker). **NO VERIFICADO** en el DEV.

### 3.6 [DUEÑO] Mac

Con Tailscale encendido, abrir `https://<FQDN>`: candado válido, sin advertencias. Cuentas `*.demo` en [`../context/test-users.md`](../context/test-users.md).

## 4. Checklist de prueba en el celular

Anotar fecha, aparato y resultado en [`docs/testing/local-test-log.md`](../testing/local-test-log.md). Empezar con la app de Tailscale instalada en el celular, con la **misma cuenta** que ve el servidor, y la VPN encendida.

1. Abrir `https://<FQDN>` en el navegador del celular (Safari en iPhone, Chrome en Android): sin advertencia de certificado. Si no carga: probar `tailscale ping` desde la app y revisar las reglas (3.1).
2. Ingresar con una cuenta demo y contraseña.
3. **Huella** (lista completa en `passkeys.md`, sección 7): Mi perfil › Seguridad › «Activar ingreso con huella», confirmar con huella o rostro, cerrar sesión, «Ingresar con huella» y entra sin contraseña. Cancelar el pedido del aparato: aparece el aviso y se puede seguir con contraseña.
4. **Foto con cámara** (E66): Mi perfil › foto › cámara. El navegador pide permiso para la cámara, se ve la vista previa, se puede cambiar de cámara frontal a trasera y la foto queda guardada. Cancelar el permiso: aparece un aviso y se puede elegir un archivo.
5. Repetir 2 a 4 con la app instalada en la pantalla de inicio (PWA), en iPhone y en Android.
6. Anotar lo que falle con el aparato, el sistema operativo y el mensaje exacto.

### Si la cámara dice «permiso denegado» aunque se acepte

Es un hallazgo de esta sesión, **no de la red**: el Caddy del repo (`frontend/Caddyfile`) y el backend (`SecurityConfig`) envían `Permissions-Policy: camera=()`, que prohíbe la cámara en la propia página, con HTTPS o sin él, y `AvatarCameraStep` usa `getUserMedia`. La corrección (`camera=(self)` en los dos lugares, `deploy/smoke.sh` y `SecurityHeadersIT`) es de seguridad y de la épica E66; quedó anotada en el issue #2540 y en el tablero de E69. **NO VERIFICADO en un aparato** hasta que ese cambio esté en el DEV.

## 5. Volver atrás

- Quitar la publicación: `deploy/tailscale/serve-dev.sh off`.
- Volver las variables del DEV a las `http://<TS_NAME>:8080` y `REFRESH_COOKIE_SECURE=false`, `PASSKEY_ENABLED=false`, y redesplegar.
- El puerto de loopback 8088 solo escucha en `127.0.0.1`: no es accesible desde la red. Se saca quitando el overlay del `up`.

## 6. Atajo vigente mientras no esté aplicado

Solo en la Mac, sin huella ni cámara (por ser `localhost` sí sirve para la cámara, no para ensayar el celular): `ssh -i ~/.ssh/instituto -N -L 8080:<IP 100.x>:8080 <usuario>@<IP 100.x>` y abrir `http://localhost:8080`.

## 7. No verificado

- Qué filtro causa el timeout (reglas de la cuenta dueña o `ufw`).
- Que HTTPS Certificates se pueda activar en la cuenta dueña y que el nombre sea válido para el invitado con el nodo compartido.
- La versión de Tailscale del servidor y la sintaxis de `serve`.
- Que `deploy.sh` conserve el overlay con tres archivos.
- El inicio de sesión y el bypass del modo mantenimiento desde un origen `*.ts.net` (ver `mapa-infraestructura.md`, «No verificado»).
- Todo lo del celular: ningún aparato real se probó desde el repositorio.
