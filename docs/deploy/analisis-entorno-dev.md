# Análisis: ¿un entorno DEV en el mismo servidor? (E63, issue #2527)

Análisis y recomendación pedidos por el dueño el 20-dic-2026. Este documento fue el insumo de la decisión.

> **Decisión del dueño (20-dic-2026): opción (a), DEV permanente en el mismo servidor, visible solo por la VPN (Tailscale), con datos de prueba.** La puesta en marcha está en `README.md`, «Entorno de ensayo (staging)». La recomendación original de este análisis era la opción (b); lo que sigue se conserva como estaba escrito.

Cada dato dice de dónde sale: **leído** (código o doc del repo, con su ruta), **ejecutado** (lo corrí en esta sesión), **estimado** (cuenta mía a partir de lo leído) o **no verificado** (hace falta la PC servidor real).

## Resumen

- **Recomendación: opción (b), ensayo a demanda en el mismo servidor** («levantar, ensayar, destruir»), más dos refuerzos baratos de CI (d). **No** conviene hoy un DEV permanente (a).
- **Ya existe casi todo**: el repo trae un entorno de ensayo (`deploy/staging/`, sección «Entorno de ensayo (staging)» de `docs/deploy/README.md`). Nunca se corrió en la PC servidor real, y el dossier de instalación dice «no usar el entorno de ensayo» (decisión del 18-dic, pensada para el primer arranque). Lo que falta para usarlo bien son ~2 días de cambios chicos (sección 6).
- **Dato que no tengo**: el hardware real de la PC servidor. Ningún doc lo registra (el dossier solo pide «4 GB de RAM libres como mínimo», que es el piso de producción sola). Con 8 GB o más, (b) entra sin problema; con menos, (b) se hace en ventana de mantenimiento. Pedido concreto en la sección 7.

## 1. ¿Es necesario?

### Qué se prueba hoy y dónde

| Dónde | Qué prueba | Fuente |
|---|---|---|
| CI de GitHub | Backend en 8 shards con Postgres de Testcontainers; 69 clases de test de migraciones (30 archivos de test migran por etapas con `.target(`, insertan datos y siguen); seed demo; scripts de deploy contra un Docker y un git **simulados**; `docker compose config -q` de prod + backup + monitoreo | `ci.yml`, `backend/src/test` (**ejecutado**: `find`, 69) |
| Scripts de deploy | `bash deploy/deploy.test.sh` → `RESULTADO: 80 OK, 0 fallidos` (**ejecutado** hoy). Pero con docker y git falsos: nada de esto corrió contra un Docker real en la PC servidor | `deploy/deploy.test.sh`, `dossier-instalacion-pc-servidor.md` §17 |
| Mac del dueño / local | Postgres descartable en el puerto 5433 (`docker-compose.qa.yml`, sin volumen: `down` borra todo) para Bruno; perfil `demo` con seed (`full` tarda ~9 min, medido el 27-nov) | `docker-compose.qa.yml`, `testing.md:374`, `local-con-dominio-y-seed.md` §4 |
| Humano | Pruebas del dueño sobre local/demo; en producción, la prueba posterior `deploy/smoke.sh --require-migrations` | `deploy.sh` paso 6 |
| Manual, una vez | `docs/release/migration-smoke.md`: cadena de master a develop con datos de ejemplo (corrida del 26-nov, hasta V471; hoy hay V595) | `migration-smoke.md` |

**Qué no se prueba en ningún lado**: una migración nueva sobre **datos reales** con el hardware y el Postgres del servidor; el propio `deploy.sh` contra Docker real; una restauración completa de datos de producción (los backups van cifrados con `age` y la clave **no está en el servidor**, así que la prueba semanal solo chequea integridad: `backup-and-restore.md`, «Prueba semanal»).

### Riesgos concretos de producción sin un lugar de ensayo

| Riesgo | Evidencia | Cuánto protege hoy |
|---|---|---|
| Migración que aborta o descarta datos reales | `migration-smoke.md`: con una franja que pisa otra, **V470 aborta** (`FlywayMigrateException`); V528 está marcada **IRREVERSIBLE** en `deploy.sh`; 432 archivos de migración | `deploy.sh` hace copia + diagnóstico de solo lectura (`pre-migration-checks.sql`) antes de migrar y pide confirmación si hay algo destructivo. El diagnóstico **no ejecuta** la migración |
| Migración que anda pero tarda o bloquea con muchos datos | No hay ninguna medición con datos reales; el único tiempo medido es sobre base vacía (330 migraciones en 4 s) | Ninguna. Hoy con poca data no duele; duele cuando haya años de datos |
| Falla **después** de migrar | `deploy.sh`: si las migraciones ya corrieron, no vuelve solo; imprime los pasos de restauración | Backup previo + runbook. Es downtime manual, ensayable solo en un lugar de ensayo |
| Importación histórica / CSV de alumnos (la otra mitad de este issue) | Carga masiva con contraseña temporal E61: difícil de deshacer en producción | Hoy solo se prueba en local con datos inventados |
| Pruebas de correo | `TRANSACTIONAL_MAIL_PROVIDER=mock` evita masivos e invitaciones, **pero** los mails de autenticación (recuperación de clave) salen por `BrevoEmailService`, que es un `@Service` sin condición (**leído**: `BrevoEmailService.java:14`; lo confirma `README.md`, «Cargar datos de prueba») | Solo si `BREVO_SMTP_*` queda vacía en el ensayo |
| Que alguien pruebe en producción «porque no hay otro lado» | Producción ya es real (decisión del dueño, 18-dic) | Disciplina |

**Veredicto de necesidad: parcial.** Con la base casi vacía de hoy el riesgo de migración es bajo y el rollback (restaurar la copia previa) es corto. El riesgo crece con cada dato real que se cargue, y la importación del CSV de alumnos es justamente el momento en que empieza. Lo necesario es **poder ensayar una migración o una carga sobre una copia**; no hace falta un ambiente que esté siempre prendido.

## 2. ¿Es viable en el mismo servidor?

### Recursos

Los límites salen de `docker-compose.prod.yml`, `deploy/backup/`, `deploy/monitoring/` y `deploy/glitchtip/`. **Son topes del compose, no consumo medido**; el único consumo medido en el repo es el de Prometheus, Alertmanager y Grafana en un sandbox sin carga (`monitoring.md`).

| Componente | Límite RAM | Límite CPU | Notas |
|---|---|---|---|
| Postgres 16 | 1 GB | 1,5 | `POSTGRES_MEMORY_LIMIT` |
| Backend (JVM) | 1 GB | 1,5 | `-XX:MaxRAMPercentage=75` → heap tope ≈ 768 MB |
| Caddy + frontend estático | 256 MB | 0,5 | |
| **Producción (3 contenedores)** | **2,25 GB** | **3,5** | |
| Backup (cron) | sin límite declarado | — | |
| Monitoreo (Prometheus + Alertmanager + Grafana) | medido: 18 + 15,5 + 57 MiB sin carga | <0,2 % c/u | node-exporter sin medir |
| GlitchTip (opcional) | 768 MB + 512 MB | — | |
| **Producción completa con monitoreo y GlitchTip** | **≈ 3,7 GB** (estimado) | | más ~1 GB del sistema y Docker (estimado) |
| **Un staging igual** (mismos límites) | **+2,25 GB** y +3,5 CPU de tope | | sin backup ni monitoreo ni GlitchTip |

- **RAM**: producción + staging ≈ 6 a 7 GB. El mínimo de 4 GB del dossier **no alcanza** para tener los dos prendidos a la vez; con **8 GB o más** sí. Los límites de CPU son topes, no reservas: lo que importa es cuántos núcleos tiene la máquina (no se sabe).
- **Disco**: el dossier pide ≥ 20 GB libres para producción. Staging comparte las imágenes si usa la misma etiqueta (mismas capas de `postgres:16-alpine`, backend y Caddy). Suma el caché de build de Maven y npm (**estimado** 3 a 6 GB) y una copia de la base (tamaño de la base, hoy chica). Reservar **~10 GB** extra. Alerta existente `DiskAlmostFull` (< 15 %) protege producción, pero también la dispara un staging que llene el disco.
- **Build en caliente**: `deploy.sh` y `sc up --build` compilan en el servidor (`docker compose build`). Una compilación Maven + npm mientras producción atiende compite por CPU y RAM. Es el riesgo más real para producción de cualquier opción que corra en el mismo equipo (no medido).

### Aislamiento (qué ya está resuelto y qué falta)

| Aspecto | Estado |
|---|---|
| Volúmenes, contenedores, redes | **Resuelto** (leído): todo cuelga de `COMPOSE_PROJECT_NAME`; en staging es `agustina-bermejo-staging` (`docker-compose.staging.yml` lo exige, no tiene default) |
| Base de datos | **Resuelto**: otro contenedor Postgres con su volumen; Postgres no publica puertos (solo red `internal`) |
| Variables y secretos | **Resuelto** por doc: `deploy/.env.staging` aparte, secretos nuevos (`.env.staging.example`). Falta una guarda: que el archivo no herede `ALERT_TELEGRAM_*`, `BREVO_SMTP_*`, `MP_*` al copiarse de `.env.example` |
| Correo | `mock` para masivos e invitaciones; **vaciar `BREVO_SMTP_*`** para los mails de autenticación (ver sección 1) |
| Puertos | `HTTP_PORT`/`HTTPS_PORT` = 8080/8443. **Falta**: `docker-compose.prod.yml:89-92` publica en todas las interfaces. El `ufw` del dossier solo abre 80/443, pero Docker inserta sus propias reglas de iptables y se salta a `ufw` (comportamiento conocido de Docker, **no verificado en la PC**). Hay que publicar solo en `127.0.0.1` y entrar por túnel SSH o Tailscale |
| Caddy | Otro puerto basta: sin dominio ni HTTPS en la red local (decisión del 18-dic), `SITE_ADDRESS=:80`, `REFRESH_COOKIE_SECURE=false`. Un subdominio por LAN no aplica sin DNS propio |
| Código en disco | **Falta**: `deploy.sh` hace `git checkout <tag>` en el checkout del servidor. Si staging usa el mismo directorio, desplegar el candidato en staging **cambia el código de producción** (build context, `deploy/maintenance`). Staging necesita su propio `git worktree` |
| `deploy.sh` / `rollback.sh` sobre staging | **Falta**: `compose()` en `deploy-common.sh:15-17` pasa un solo `-f "$COMPOSE_FILE"` (`DEPLOY_COMPOSE_FILE`); el overlay de staging necesita dos archivos |
| `down -v` en el proyecto equivocado | Riesgo real: borra los volúmenes de producción. El README pide mirar `COMPOSE_PROJECT_NAME`; conviene una guarda en un script, no confiar en la atención |
| Trabajos programados | El backend de staging corre sus 47 jobs `@Scheduled` contra la copia. Con facturación `OFF`, correo `mock` y sin credenciales no deberían tocar nada externo (**no verificado job por job**) |
| Datos | Una copia real tiene datos personales de alumnos: misma protección que producción y borrado al terminar (`sc down -v`). Alternativa: SQL de anonimización antes de arrancar el backend (no existe; ver opción b, fase 2) |

**Veredicto de viabilidad:** viable **si** el servidor tiene ≥ 8 GB de RAM libres (o se ensaya en ventana de mantenimiento) y se cierran las cuatro brechas marcadas «Falta». Sin esos cierres, un DEV al lado de producción **no es seguro** hoy.

## 3. ¿Conviene? Comparación

| | (a) DEV permanente en el servidor | (b) Ensayo a demanda en el servidor | (c) Efímero en la Mac del dueño (demo) | (d) No hacer nada, reforzar CI |
|---|---|---|---|---|
| **RAM en el servidor** | +2,25 GB de tope, **24×7** | +2,25 GB solo mientras dura (decenas de minutos) | 0 | 0 |
| **Disco en el servidor** | ~10 GB y crece (volumen demo, caché) | ~10 GB de caché de build; la copia se borra | 0 | 0 |
| **Mantenimiento** (estimado) | Alto: dos `.env`, dos worktrees, desplegar **dos veces** cada release (~1 h extra), re-sembrar la demo (9 min), mantener secretos, parches de imagen | Bajo: ~30–45 min por ensayo, solo en releases con migraciones sobre datos reales | Bajo: ya existe (`qa` 5433, perfil `demo`) | Mínimo |
| **Riesgo para producción** | **Medio-alto**: compite por RAM/CPU/disco permanentemente; build en caliente; puerto expuesto; `down -v` equivocado; cuentas `*.demo` con clave `Test1234` si se siembra la demo | **Bajo-medio**: los mismos riesgos pero ventanas cortas y bajo control del operador | **Nulo** | **Nulo** |
| **Qué cubre** | Que el dueño y el personal prueben funciones con datos parecidos; ensayos de deploy | **Migraciones y restauraciones sobre datos reales**, el propio `deploy.sh` contra Docker real, tiempos reales, ensayo de importación y rollback | Probar pantallas y flujos con datos inventados, sin infraestructura real | Más cobertura de migraciones y compose en CI |
| **Qué no cubre** | Nada que (b) no cubra, a cambio de más costo | Probar funciones nuevas con el personal (para eso: c) | Hardware, Postgres y Docker reales; datos reales | Datos reales; deploy real |
| **Cuándo se justifica** | Equipo grande probando seguido; servidor holgado (≥ 16 GB) | Hay datos reales y migraciones | Siempre, para desarrollo | Siempre, complementa |

**Por qué (b) y no (a):** el riesgo que preocupa (migrar o importar sobre datos reales, y restaurar si sale mal) se ensaya en minutos sobre una copia; no necesita un entorno vivo. (a) paga RAM, disco y atención todos los días para un beneficio que (c) ya da sin tocar el servidor. Además, el simulacro trimestral de restauración **ya exige** «un servidor de prueba o staging» (`backup-and-restore.md`, «Simulacro trimestral»): (b) cumple ese requisito y evita duplicar trabajo.

**Por qué no solo (d):** el CI nunca ve datos reales ni el Docker del servidor. (d) es necesario pero no alcanza.

### Refuerzos de CI que acompañan a (b) (opción d, baratos)

1. **Validar el overlay de staging en CI.** `ci.yml` valida `docker compose config -q` de prod, backup, monitoreo y ddns, pero **no** `deploy/staging/` (leído, `ci.yml:126-135`). Una línea.
2. **Automatizar el smoke de migraciones** (`docs/release/migration-smoke.md`, hoy manual y detenido en V471) en el CI nocturno, con `legacy-sample-data.sql`.

## 4. Si se elige (b): cómo sería

Flujo de un ensayo (todo desde Tailscale + SSH, sin dominio):

1. `pg_dump` en vivo de producción hacia el Postgres de staging (solo lectura sobre producción). **No** se usa el backup cifrado: la clave `age` no está en el servidor y no debe estarlo.
2. (Fase 2, opcional) SQL de anonimización de correos y teléfonos antes de arrancar el backend de staging.
3. Worktree propio en el tag de producción; arrancar staging; después `deploy/deploy.sh <tag-candidato> --env-file deploy/.env.staging` desde ese worktree: ensaya copia, diagnóstico, migración, arranque y smoke, y mide cuánto tardó cada paso.
4. Si salió bien: anotar el tag y los tiempos y desplegar en producción exactamente ese tag. Si falló: ensayar también la restauración.
5. `down -v` de staging con guarda (verifica el nombre del proyecto), borrando la copia.

Con la misma secuencia y la base vacía se ensaya la importación del CSV de alumnos, sin datos personales.

## 5. Si se elige (a): qué se suma a (b)

- Staging siempre prendido: política de refresco (la demo se degrada y el seed `full` tarda ~9 min), acceso por Tailscale, `APP_ENV=staging` en logs y métricas, y monitoreo propio.
- Cada release se despliega dos veces; si staging queda atrás, deja de representar a producción.
- Estimado: **+1 a 1,5 días** sobre (b) y **~1 h por release** de forma permanente. Requiere ≥ 16 GB de RAM recomendados.

## 6. Cambios necesarios y estimación

| # | Cambio | Dónde | Estimado | (a) | (b) |
|---|---|---|---|---|---|
| 1 | `DEPLOY_COMPOSE_FILE` admite varios archivos (lista separada por espacios), en `compose()` y en los textos de `rollback.sh` / `print_restore_steps`; casos nuevos en `deploy.test.sh` (hoy 80) | `deploy/deploy-common.sh`, `rollback.sh`, `deploy.test.sh` | 0,5 día | sí | sí |
| 2 | Overlay de staging: publicar solo en `127.0.0.1` (`ports: !override`, requiere Compose ≥ 2.24: **verificar versión en la PC**), límites de memoria y CPU por variable, y bloque «no heredar `ALERT_*`/`BREVO_SMTP_*`/`MP_*`» en `.env.staging.example` | `deploy/staging/` | 0,25 día | sí | sí |
| 3 | Script `deploy/rehearse.sh <tag>` con los pasos de la sección 4 y la guarda de `down -v`, con tests contra docker y git simulados como los demás | `deploy/` | 1 día | opcional | sí |
| 4 | CI: validar el overlay de staging con `config -q` | `ci.yml` | 0,1 día | sí | sí |
| 5 | Runbook: reescribir «Entorno de ensayo» como «ensayo a demanda», aclarar en el dossier que la decisión del 18-dic («no usar staging») vale para el primer arranque, y enlazar desde el simulacro trimestral | `docs/deploy/README.md`, dossier, `backup-and-restore.md` | 0,25 día | sí | sí |
| 6 | Primer ensayo real en la PC con el dueño, midiendo `docker stats`, tiempos y disco; actualizar este documento con datos reales | PC servidor | 1–2 h | sí | sí |
| 7 | (Fase 2) SQL de anonimización | `docs/release/` | 0,5 día | no | opcional |
| 8 | Solo (a): refresco de la demo, monitoreo y acceso por Tailscale | varios | +1 a 1,5 días | sí | no |

**Total (b): ~2 días de trabajo + 1–2 h en el servidor.** Total (a): ~3,5 a 4 días y mantenimiento continuo. Cada ítem va en PR propio contra `develop`.

## 7. Qué hace falta del dueño

1. En la PC servidor, la salida de estos comandos (no contienen secretos):

   ```bash
   free -h
   nproc
   df -h
   docker --version
   docker compose version
   docker stats --no-stream
   ```

   Con ellos se confirma la regla de RAM (≥ 8 GB: ensayo con producción prendida; menos: ensayo en ventana de mantenimiento, o en la Mac con la imagen del servicio `backup`, que restaura «desde cualquier máquina con Docker»).
2. Decidir entre (b), (a) o solo (d) (pregunta cerrada en el issue #2527).

## 8. Qué no se verificó

- Hardware, versión de Docker/Compose y consumo real de la PC servidor.
- Consumo real de RAM y CPU de backend y Postgres con datos reales (todo lo de RAM son topes del compose).
- Que Docker publique puertos saltándose `ufw` en esa PC.
- Compose ≥ 2.24 para `ports: !override`.
- Que ningún job programado llegue a un servicio externo con credenciales vacías.
- Que las credenciales de integraciones guardadas en base (si las hay) no viajen en una copia restaurada.
- Que el backend arranque con límites menores que los de producción.
