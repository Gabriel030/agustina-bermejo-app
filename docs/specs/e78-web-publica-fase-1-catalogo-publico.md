# E78 fase 1 — Imagen de la oferta y sitio público de solo lectura

> **30-dic-2026:** el dueño decidió que la web tiene código y despliegue propios. El sitio estático generado por la plataforma (fase 1B) se reemplaza por [E79](e79-web-datos-plan.md); los cambios por fase están en su §8.

Plan y convenciones: [plan](e78-web-publica-plan.md). Dos rebanadas: **1A** se entrega sola y no tiene preguntas pendientes; **1B** está bloqueada por P14 (dirección de prueba).

## Depende de
Nada. Relacionado: #3117 (relevamiento e imágenes de los cursos) y #2696 (tarjetas). Al terminar quedan sin resolver: edición de contenido (fase 2), preinscripción (fase 3) y corte de dominio (fase 5).

# 1A — Imagen por carrera y curso

Boceto **aprobado** por el dueño (29-dic, #3117): [imagen por curso](https://claude.ai/artifact/WxyWmcKddH7uXrVuNpEbM9). Imagen 16:9 en la tarjeta del catálogo y en el detalle, donde hoy está el recuadro «Video introductorio próximamente»; foto recortada, sin texto. Reemplaza la recomendación de #2696 de usar solo ícono por categoría (el ícono queda como respaldo cuando no hay imagen, si #2696 lo implementa).

## Flujo y criterios
Quien administra la oferta abre una carrera o curso, elige una foto, ve el recorte 16:9, la guarda; puede cambiarla o quitarla.

- Dado un curso con imagen, cuando un alumno abre el catálogo, entonces la ve en la tarjeta y en el detalle.
- Dado un curso sin imagen, entonces la tarjeta y el detalle muestran el respaldo neutro del boceto, sin imagen rota ni salto de diseño.
- Dado un archivo que no es JPEG, PNG o WebP (aunque tenga esa extensión), o supera el tamaño máximo, entonces se rechaza con un mensaje en castellano y la imagen anterior queda.
- Dado un usuario sin el permiso de edición del catálogo, entonces la carga y el borrado responden 403.
- Dada una foto con metadatos de ubicación, entonces el archivo publicado no los tiene.
- La pantalla de carga aconseja una foto sin texto; el sistema no lo valida.

## Patrón
Sin patrón nuevo: código directo. Un especialista `OfferingImageStore` usa el almacenamiento de archivos existente (`app.uploads.directory`, incluido en el backup) y sirve para carrera y curso.

## Datos y contrato (`academicstructure`)
```
Program.imageKey?   Course.imageKey?        (nombre de archivo aleatorio, sin datos de la oferta)
ProgramResponse.imageUrl?   CourseResponse.imageUrl?      (nullable)

PUT    /programs/{id}/image    multipart "file"  → 200 {imageUrl}
DELETE /programs/{id}/image                      → 204
PUT    /courses/{id}/image · DELETE /courses/{id}/image
GET    /public/offering-images/{imageKey}        → binario, caché larga
```
Carga y borrado con el mismo permiso que edita la visibilidad en catálogo (`SetProgramCatalogVisibility` / `SetCourseCatalogVisibility`). El `GET` es público porque una etiqueta `img` no envía la sesión y porque el sitio la usará; se suma a `config/SecurityConfig` como la marca institucional. El servidor verifica el contenido real, recorta al centro a 16:9, limita el ancho y vuelve a codificar. El front muestra ese mismo recorte antes de confirmar. Cambiar la imagen genera una clave nueva y borra el archivo anterior. Errores: `UnsupportedImageException`, `ImageTooLargeException`.

## Migración (sin número)
`ALTER TABLE` de carreras y cursos con `image_key varchar NULL`.

## Observabilidad
Log de alta, reemplazo y borrado con tipo e id de la oferta y autor; error si falla el disco.

## Tests
`courseImageIsReturnedInCatalog`, `nonImageContentIsRejected`, `oversizedImageIsRejected`, `uploadWithoutPermissionIsForbidden`, `metadataIsStripped`, `replacingImageRemovesPreviousFile`, `offeringWithoutImageHasNullUrl`. Front: tarjeta y detalle con y sin imagen.

## Componentes
Tarjetas existentes (`TabCursos`, `TabCarreras`), detalle del curso y un selector de imagen con vista previa del recorte (nuevo, reutilizable por la fase 2). El boceto aprobado cubre catálogo y detalle; la pantalla de **carga** necesita su boceto.

## Entrega y verificación
Un PR de backend y contrato, uno de front. Cargar en DEV las imágenes de #3117 (se guardan fuera del repo; no se descargan de terceros sin aprobación) y verlas como alumno en 390 y 1280, claro y oscuro.

# 1B — Sitio público de solo lectura

## Flujos y criterios de aceptación
1. Un visitante ve portada, menú y oferta, abre una ficha y entra a la plataforma con un botón visible en todas las páginas.
2. Dirección completa la ficha pública de una oferta y la publica.

- Dada una carrera o curso publicado, entonces tiene una dirección propia, legible y estable que se puede compartir y abre directo esa ficha, con título, descripción e imagen en la vista previa del enlace.
- Dada la pantalla «Ficha pública», cuando el personal elige «Copiar enlace», entonces obtiene esa dirección.
- Dado un cambio de la dirección de una ficha, entonces el enlace compartido antes redirige a la nueva.
- Dado un visitante sin sesión, cuando abre la portada, entonces ve las ofertas activas con `visibleInCatalog`, con su imagen de 1A, y el botón «Ingresar a la plataforma» lleva al login de `plataforma.`.
- Dado un curso con precio vigente, facturación `OFF` y «mostrar precios» activo, cuando se publica, entonces la ficha muestra el precio con su moneda.
- Dado «mostrar precios» apagado, entonces el HTML publicado no contiene ningún importe.
- Dada una oferta inactiva u oculta, cuando se publica, entonces no hay página ni entrada en `sitemap.xml`, y su URL anterior responde 404.
- Dado el backend detenido, cuando se abre una página ya publicada, entonces se ve completa, con sus imágenes.
- Dado un buscador, cuando pide una ficha, entonces recibe título, descripción, URL canónica y contenido sin ejecutar JavaScript.
- Dado un cambio de precio, cuando rige, entonces el sitio lo refleja en la siguiente publicación automática (como máximo 1 hora).
- Los endpoints autenticados y `@HidesPricesWhenBillingOff` se comportan igual que antes.

## Patrones
- **Snapshot publicado** (lectura materializada): el sitio se genera como HTML estático a un volumen que sirve Caddy. Evita el problema de SEO de la SPA, no expone la base a tráfico anónimo y sobrevive a caídas del backend.
- **Template Method**: `PageRenderer` fija cabecera, menú y pie; cada tipo de página completa el cuerpo.
- Descartado: renderizar en el navegador (SEO y disponibilidad) y sumar un servidor Node (otro proceso que operar).

## Datos y contratos
Módulo `website` nuevo.

```
OfferingPage(id, offeringType PROGRAM|COURSE, offeringId, slug único, summary, body, updatedAt, updatedBy)
SiteSettings(siteName, showPrices, platformUrl, contactEmail?, contactPhone?, address?, whatsappUrl?)
OfferingSlugHistory(offeringPageId, slug)
```

La dirección es `/carreras/{slug}` o `/cursos/{slug}`; la publicación agrega las etiquetas de vista previa (Open Graph) y vuelca los slugs anteriores como redirecciones.

- `academicstructure.api.PublicOfferingFinder` devuelve `PublicOfferingView(type, id, name, level, teachingMode, duration, listPrice: Money?, imageKey?)` usando el lector de precio de lista existente.
- `GET|PUT /website/offering-pages/{type}/{offeringId}` (permiso `website.edit`), `POST /website/publications` (permiso `website.publish`).
- No hay endpoint anónimo de catálogo: el visitante solo recibe archivos; la publicación copia las imágenes al snapshot.
- Caddy: el host del sitio sirve el volumen publicado; sin caer en el `index.html` de la app. Hasta el corte se publica solo en la dirección de prueba (P14), con `noindex` y, si es pública, con contraseña; el dominio actual no se toca.

## Especialistas y errores
`SitePublisher.publish()` genera en un directorio temporal y cambia de forma atómica; si falla, queda la versión anterior. `OfferingPageFinder`. Publica al pedirlo, al cambiar catálogo o precio (evento asíncrono) y por tarea horaria. Excepciones: `SitePublicationException`, `DuplicateSlugException`.

## Migración (sin número)
`offering_page`, `offering_slug_history`, `site_settings`, `site_publication(id, published_at, published_by, status, error)`; permisos `website.edit` y `website.publish`; `FeatureCode` del módulo, apagado.

## Observabilidad
Log por publicación (quién, cuántas páginas, duración, error) y alerta si la última publicación falló o tiene más de 24 h.

## Tests
`hiddenOfferingIsNotRendered`, `pricesAreOmittedWhenShowPricesIsOff`, `failedPublicationKeepsPreviousSnapshot`, `userTextIsEscapedInRenderedHtml`. Integración: publicación con facturación `OFF` incluye precios sin alterar `GET /courses`; permisos. ModularityTest. E2E: visitante abre ficha y llega al login.

## Componentes
Plantillas propias del sitio con los tokens de Dirección B (no reutilizan componentes React). En la app: pantalla «Ficha pública» armada con los componentes de `docs/context/components.md`. Boceto del sitio y de la pantalla antes de codificar.

## Verificación
Publicar en DEV y luego en la dirección de prueba, apagar el backend y navegar; revisar el HTML sin JavaScript; medir Lighthouse (SEO y accesibilidad) y 390/1280 en claro y oscuro.
