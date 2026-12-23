# Mapa de infraestructura: producción, DEV y panel (E63)

Cómo está armado hoy el servidor del instituto y cómo quedaría con el panel de plataforma. Estado al 21-dic-2026. Complementa a `README.md` (runbook), `analisis-entorno-dev.md` (por qué DEV) y `../specs/e68-backoffice-plataforma.md` (el panel).

La versión visual y el checklist de pendientes viven en el artifact «Plataforma Agustina Bermejo» (https://claude.ai/artifact/9XnLS197rPHH2qeWcsQ1Qz). Este documento es la copia versionada del mapa; si discrepan, manda lo que se mida en el servidor.

Cada dato dice de dónde sale: **medido** (comandos por SSH en esta sesión), **leído** (código o doc del repo) o **del artifact** (lo registró el dueño al instalar y no lo repetí).

## Mapa

```
                          INTERNET
                             │
   Alumnos, docentes ──► plataforma.agustinabermejo.edu.ar
   y familias                │   (DNS en DonWeb: registro A hacia el puente)
                             ▼
                   ┌───────────────────┐
                   │   PUENTE DonWeb   │  IP pública propia
                   │   Caddy + HTTPS   │  solo reenvía, sin datos
                   └─────────┬─────────┘
                             │  túnel Tailscale
 ════════════════════════════╪═════════  router TeleCentro (CGNAT: nadie entra desde afuera)
                             ▼
        ┌──────────── SERVIDOR DEL INSTITUTO ────────────┐
        │                                                │
        │  PROD  :8081   app real + base real            │ ◄── el puente llega acá
        │                                                │
        │  DEV   :8080   app de prueba + base demo       │ ◄── solo con Tailscale
        │                                                │
        │  PANEL (futuro)  /api/platform/*               │ ◄── solo con Tailscale
        │                                                │     (tailscale serve, TOTP)
        └───────────────────────▲────────────────────────┘
                                │ Tailscale
                  Mac o celular del dueño (VPN prendida)

  El dominio público responde 404 a /api/platform/* (diseño E68, aún no construido).
```

## Quién entra por dónde

| Quién | Dirección | Llega a | Hace falta |
|---|---|---|---|
| Alumnos, docentes, familias | `https://plataforma.agustinabermejo.edu.ar` | PROD | Un navegador |
| Dueño, para probar desarrollos | `http://<IP Tailscale del servidor>:8080` | DEV | Tailscale prendido; cuentas `*.demo` (`../context/test-users.md`) |
| Dueño, desde el celular o con huella y cámara | `https://<nombre>.<tailnet>.ts.net` (E69, `tailscale.md`) | DEV | Tailscale prendido; HTTPS activado por el administrador de la tailnet |
| Dueño, para administrar | SSH a la IP Tailscale del servidor, con su clave | Todo el servidor | Tailscale y clave SSH |
| Administrador de plataforma | `https://<nombre>.<tailnet>.ts.net` (a definir) | Panel (futuro) | Tailscale, contraseña y TOTP |

## Qué hay en el servidor

| Pieza | Dónde | Qué es | Dato |
|---|---|---|---|
| PROD | `/home/agustina-bermejo-app`, proyecto Compose de producción | App real y base real, puerto 8081 | **Medido**: backend con tope de 2 GiB (`BACKEND_MEMORY_LIMIT=2g`), saludable |
| DEV | `/home/agustina-bermejo-dev`, proyecto `agustina-bermejo-staging` | App de prueba con base demo, puertos 8080/8443 **solo en la IP Tailscale** (`BIND_IP`) | **Medido**: tres contenedores saludables; seed demo `full` en ~14 min |
| Copias de seguridad | `/home/backups/agustina-bermejo` | Dumps cifrados con `age` | **Medido**: mismo disco que la base y Docker; falta una copia fuera del servidor |
| Hardware | | 31 GiB de RAM, 20 CPU, `/home` 771 GB | **Medido** el 21-dic |

DEV y PROD comparten servidor, disco y memoria. DEV nunca se publica por el puente ni por un dominio: tiene cuentas demo con contraseñas conocidas.

## Qué cambia con el panel

- Es la misma app encendida en modo plataforma (`PLATFORM_PANEL_ENABLED`). Con un solo instituto sirve sobre todo para dar de alta al primer Director.
- Decisión del dueño (21-dic): el backoffice se abre solo por Tailscale. Vía elegida en la spec: `tailscale serve` más un sitio local de Caddy, y 404 en el dominio público. Falla cerrado, a diferencia de una regla por IP.
- Los latidos de los institutos (`/api/platform-sync/**`) no cambian: siguen por el dominio público con su credencial.
- Se entrega en la rebanada S8 de E68 (~2 días).

## No verificado

- Que el puente alcance hoy el puerto 8080 de DEV por Tailscale: el artifact lista como pendiente limitar al puente al 8081, pero no se probó el acceso.
- Estado de `ufw` en el servidor: el comando no devolvió salida.
- Por qué el servidor no resuelve algunos nombres de internet (`github.com`) aunque el clon de DEV funcionó.
- Un proceso `python3` escucha en `127.0.0.1:8080` del servidor; no se sabe de quién es.
- El inicio de sesión del administrador desde un origen `*.ts.net` y el bypass del modo mantenimiento con el puente (ver la spec E68, secciones 3.3 y 14).
