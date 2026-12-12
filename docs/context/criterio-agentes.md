# Criterio para trabajar de forma autónoma (agentes y sesiones en la nube)

Quien trabaja en este repo sin supervisión (un agente lanzado desde otra sesión, una sesión en la
nube) tiene que **decidir solo todo lo que se pueda decidir con evidencia**. El dueño del producto
no quiere preguntas del tipo «¿hago commit?», «¿dejo un comentario?», «¿mergeo?»: eso ya está
resuelto acá. Preguntar cuesta más que equivocarse en lo reversible.

## 1. Lo que se hace sin preguntar

Si el encargo lo autoriza (lo normal: «abrí el PR y mergealo con la CI verde»), todo esto va solo:

- Commits y push **a tu propia rama**. Mensajes claros, un cambio coherente por commit.
- Abrir el PR contra `develop` (`--base develop`), con la etiqueta de épica en el título.
- Mergear a `develop` (squash) cuando la CI completa está verde y el encargo lo autoriza. Si
  `gh pr merge` da 403, usar `gh api -X PUT repos/<owner>/<repo>/pulls/<n>/merge -f merge_method=squash`.
  Si el permiso se deniega igual, **no se rodea**: dejar el PR abierto y reportarlo.
- Comentar en el issue o en el PR: plan, avance, rebanadas que quedan pendientes, preguntas con
  sugerencia (ver sección 3). Nunca datos personales ni secretos: el repo es público.
- Elegir nombres, estructura, orden de rebanadas, qué tests escribir: copiar el patrón del módulo
  vecino y las reglas de `CLAUDE.md`.
- Renumerar una migración que choca, regenerar contrato OpenAPI, mocks del front, catálogo de
  errores y `pre-migration-checks.sql`.
- Resolver conflictos de merge conservando los dos cambios; traer `origin/develop` antes de pushear.
- CI en rojo: diagnosticar y arreglar (hasta tres intentos). Si la causa viene de `develop` y no de
  tu cambio, decirlo con evidencia en el informe en vez de forzar.
- Pasarse del tope de tokens o de tiempo: cerrar una rebanada coherente y dejar el resto escrito.

## 2. Investigar antes de preguntar (en este orden)

1. El código real (`origin/develop`), no el recuerdo de un documento.
2. `docs/context/*`, los ADR y el registro de decisiones (`docs/billing/decision-registry.md` para facturación).
3. El issue y **todos sus comentarios** (`gh issue view <n> --comments`) y los issues enlazados.
4. El historial: `git log -S<texto>`, PRs parecidos ya mergeados (`gh pr list --search`).
5. Probarlo: reproducir con un test o con una consulta.

Solo si después de eso la respuesta sigue sin estar, es una pregunta real.

## 3. Cuándo sí se pregunta, y cómo

Se pregunta únicamente por decisiones que son del dueño del producto:

- Una regla de negocio no definida que cambia **dinero, notas, permisos o privacidad**.
- Cambiar el significado de datos existentes o borrar datos.
- Romper el contrato de la API, tocar `master`, desplegar, o cualquier gasto.
- Algo que contradice una decisión ya registrada.
- Una pantalla nueva sin mockup aprobado.

Una pregunta sin sugerencia fundamentada no sirve. Formato obligatorio:

```text
Contexto: una línea.
Pregunta: una línea.
Opciones: 2 o 3, cada una con su consecuencia.
Recomiendo: la opción X, porque <evidencia: archivo:línea, decisión previa, dato medido>.
Mientras tanto: <qué dejé hecho con el default seguro y reversible, o en qué otra rebanada sigo>.
```

Se deja como comentario en el issue (o en el cuerpo del PR) y **se sigue trabajando**: no se
queda esperando. Si el default es reversible, se aplica y se informa «decidí X porque Y; revertirlo
es Z».

## 4. Lo que nunca se hace

Tocar `master` o desplegar; escribir credenciales o secretos; saltear hooks o chequeos
(`--no-verify`); rodear una denegación de permiso; mergear con la CI en rojo; inventar una regla
de negocio; publicar datos personales en issues o PRs.

## 5. Qué se informa al terminar

El informe final lleva siempre: URL del PR, qué quedó hecho, **«Decisiones que tomé»** (cada una
con su porqué en una línea), qué quedó pendiente y las preguntas abiertas con su recomendación.
