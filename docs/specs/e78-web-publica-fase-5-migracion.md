# E78 fase 5 — Migración desde WordPress y corte

Plan y convenciones: [plan](e78-web-publica-plan.md). Bloquean: P10, P11. Sin copia de respaldo en DonWeb (decidido, P9).

## Depende de
Fases 2 y 4 (la 4 solo si la tienda se usa, P10).

## Flujo
Inventario → cargar contenido → redirecciones → ensayo en la dirección de prueba → **conformidad del dueño** → cambio de DNS → observación 30 días → baja del WordPress.

## Criterio de conformidad para el corte
El dominio `agustinabermejo.edu.ar` no se toca hasta que el dueño, habiendo probado en la dirección de prueba, confirme por escrito en el issue de la épica:
- contenido y menú completos, editados por el instituto;
- precios e imágenes correctos en la oferta;
- preinscripción y pago probados de punta a punta (si la tienda se usa, P10);
- redirecciones verificadas y riesgo de caída de la PC aceptado.

## Criterios de aceptación
- Dada cada una de las 46 URL del inventario, entonces responde 200 en el sitio nuevo o 301 a su reemplazo, o figura como descartada con aprobación del instituto (410).
- Dado que no hay conformidad registrada, entonces no se cambia el DNS.
- Dado el corte, entonces el correo del dominio sigue funcionando (no se tocan registros MX, SPF ni DKIM).
- Dado un problema grave, entonces volver el DNS restituye el WordPress.
- Dada la PC o el puente caído (el sitio deja de verse, riesgo aceptado), entonces el dueño recibe un aviso.

## Mapa inicial de redirecciones (a validar)

| Actual | Destino |
|---|---|
| `/`, `/cursos/`, `/novedades/` | portada, oferta de cursos, novedades |
| `/enfermeria/`, `/tecnologia-en-salud-con-especializacion-en-radiologia/`, `/instrumentacion-quirurgica/`, `/aduana/`, `/psicopedagogia/` | ficha de la carrera |
| `/at/`, `/aux-administrativo/`, `/auxiliar-en-farmacia/`, `/coordinador-turistico/`, `/electrocardiogramas/`, `/emergentologia/`, `/enflaboral/`, `/mamografia/`, `/mandatario-automotor/`, `/marketing-digital/`, `/masoterapia/`, `/neonatologia/`, `/organizacion-de-eventos/`, `/polisomnografia/`, `/primeros-auxilios/`, `/programacion-web/`, `/reparacion-de-celulares/`, `/reparador-pc/`, `/secmedico/`, `/seghigiene/`, `/terapiaintensiva/`, `/adulto-mayor/`, `/inmobiliario/`, `/profesorado-en-psicologia/` | ficha del curso o carrera; si ya no se dicta, oferta de cursos |
| `/agustina-bermejo/`, `/figab/`, `/pi/`, `/autoridades-del-instituto-agustina-bermejo/`, `/servicio-a-la-comunidad/`, `/servicio/`, `/informes/` | páginas equivalentes |
| `/inscripciones/` | oferta, con preinscripción |
| `/reembolso_devoluciones/` | política (texto según P13) |
| `/tienda/`, `/carrito/`, `/finalizar-compra/`, `/mi-cuenta/`, `/producto/*` | oferta o login de la plataforma |
| `/prueba1/` | 410 |

El inventario definitivo se vuelve a sacar antes del corte (páginas, productos y archivos de `/wp-content/uploads/` enlazados desde afuera, como los PDF de mesas). Las carreras y cursos del sitio se cargan con #3117; acá no se duplica.

## Patrones
**Strangler** acotado: el sitio nuevo convive en un host provisorio y reemplaza de una sola vez por DNS. Las redirecciones son datos (`SiteRedirect`, fase 2) que la publicación vuelca a un archivo de Caddy.

## Trabajo
- Importador de un solo uso: baja texto e imágenes propios del WordPress a borradores, para revisión humana. No importa formularios, usuarios ni pedidos.
- Antes del corte, Administración exporta pedidos, clientes y envíos de formularios del WordPress y los guarda fuera del repo (contienen datos personales).
- Puente: suma el dominio del sitio y lo reenvía a la PC, igual que `plataforma.`; no guarda copia.
- UPS, arranque automático, copia de seguridad fuera del servidor y monitor externo.
- Buscadores: `sitemap.xml`, `robots.txt`, canónicas y alta del cambio en la consola del buscador.
- Bajar el TTL del DNS 48 h antes.

## Datos, contratos y migración
Sin entidades nuevas; no hay migración de esquema.

## Observabilidad
Registro de 404 del host nuevo revisado a diario la primera semana.

## Tests
Script que recorre el inventario y verifica código y destino de cada URL (en DEV y tras el corte); ensayo de reinicio de la PC (el sitio vuelve solo) y de vuelta atrás.

## Riesgos
Pérdida de posicionamiento (mitigado con redirecciones y mismos títulos); enlaces a PDF rotos; correo afectado por un error de DNS; sin copia de respaldo, una caída de la PC o del puente deja sitio y plataforma fuera (aceptado, P9).

## Verificación
Checklist de corte firmado por el dueño; el cambio de DNS y la baja del hosting los hace el dueño, no un agente.
