# Runner propio de Actions (cero gasto en GitHub)

Cuándo leerlo: al pasar el repo a privado, al instalar o mantener la máquina del CI, o si los jobs quedan en cola.

## Cómo funciona el interruptor

Los jobs de `ci.yml`, `nightly-tests.yml`, `architecture-develop.yml`, `security-nightly.yml`, `zap-local.yml` y `zap-manual.yml` eligen el runner con la variable de repositorio `CI_RUNNER`:

| `CI_RUNNER` | Dónde corre |
|---|---|
| No existe o está vacía | `ubuntu-latest` de GitHub (hoy; consume minutos) |
| `["self-hosted","linux","ci"]` | La máquina propia (no consume minutos) |

Un PR que viene de un fork **nunca** usa el runner propio: corre en `ubuntu-latest` aunque la variable exista. Quedan siempre en `ubuntu-latest` los workflows de tablero y backport (`cell-board`, `epic-autolabel`, `epic-board`, `backport`), que usan `pull_request_target` con permisos de escritura y duran segundos.

Activar y volver atrás, sin tocar código:

```bash
gh variable set CI_RUNNER --repo Gabriel030/agustina-bermejo-app --body '["self-hosted","linux","ci"]'
gh variable delete CI_RUNNER --repo Gabriel030/agustina-bermejo-app
```

Si el runner propio está apagado, los jobs esperan en cola sin fallar: borrar la variable los devuelve a `ubuntu-latest`.

## Qué necesita la máquina

- Linux x64 con 16 GB de RAM o más y 100 GB de disco. Cada shard del backend levanta una JVM y un Postgres en Docker; 4 runners en paralelo es un punto de partida razonable (los 8 shards esperan turno).
- Docker con el plugin `docker compose`; el usuario del runner en el grupo `docker`.
- `git`, `jq`, `curl`, `unzip`, `python3` con `pip`, `shellcheck`, la CLI `gh` y Google Chrome en `/usr/bin/google-chrome` (Lighthouse). Java y Node los instalan los pasos `setup-java` y `setup-node`.
- Salida a internet hacia GitHub, Maven Central, npm y Docker Hub.

## Instalación

1. En GitHub: Settings del repo, Actions, Runners, New self-hosted runner. Copiar el token de registro (dura una hora; no se guarda ni se pega en un chat).
2. En la máquina, con un usuario sin privilegios de administrador y dentro de una VM o contenedor dedicado:

```bash
./config.sh --url https://github.com/Gabriel030/agustina-bermejo-app --token <TOKEN> --labels ci --ephemeral --unattended
./run.sh
```

3. Con `--ephemeral` cada runner ejecuta un solo job y se da de baja; hay que volver a registrarlo (un supervisor o `systemd` que repita `config.sh` y `run.sh`). Repetir para cada runner en su propio directorio.
4. Activar `CI_RUNNER` y abrir un PR chico para ver el primer job correr en la máquina.

## Seguridad

- Un job ejecuta el código de la rama del PR en la máquina. Por eso: VM o contenedor dedicado, sin credenciales ni claves SSH del dueño, sin acceso a la red interna y usuario sin `sudo`.
- No guardar secretos de producción en esa máquina ni en el repo.
- Mientras el repo sea público, un fork nunca llega al runner (ver arriba); aun así conviene que Settings, Actions, General exija aprobación para PRs de colaboradores externos.

## Pruebas pendientes

El cambio se verificó solo del lado de GitHub: con `CI_RUNNER` sin definir, el CI de este PR corre en `ubuntu-latest` como siempre. Falta la primera corrida real en la máquina propia, que depende de instalarla. Si un job falla ahí por una herramienta que falta, se agrega a la lista de arriba y no al workflow.
