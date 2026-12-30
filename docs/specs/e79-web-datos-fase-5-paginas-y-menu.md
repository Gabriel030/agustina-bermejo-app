# E79 fase 5 — Páginas, menú y novedades

Plan y convenciones: [plan](e79-web-datos-plan.md). Bloquea: D10 (esta fase asume la opción a, bloques predefinidos).

## Depende de
Fases 2 y 3. Toma de [E78 fase 2](e78-web-publica-fase-2-editor.md) los bloques, el menú, las revisiones y las redirecciones. Cambia la salida: la plataforma entrega datos y la web los dibuja. La consulta de contacto es la de la fase 4. Queda sin resolver la importación del contenido actual (E78 fase 5).

## Flujos y criterios
1. Editar: borrador → vista previa en la web → publicar. 2. Volver a una versión publicada anterior. 3. Novedades con fecha y foto.

El instituto crea, ordena, oculta y borra páginas, arma un menú de hasta dos niveles y compone cada página con los bloques de la tabla de E78 fase 2. No elige tipografías, colores ni posiciones, y no carga HTML ni scripts. Historia, autoridades, galería del edificio y descargas son páginas hechas con esos bloques.

- Dado un borrador sin publicar, la web muestra la versión publicada.
- Dado `website.edit` sin `website.publish`, puede guardar y previsualizar, no publicar.
- La vista previa usa un enlace de un solo uso que vence a los 15 minutos; sin él, ningún borrador es accesible.
- Dada una página usada en el menú, al borrarla se avisa y se quita con confirmación.
- Dado un cambio de dirección de una página publicada, se informa la redirección.
- Dado texto con `<script>` o un enlace `javascript:`, se muestra como texto o se rechaza.
- Dada una imagen sin texto alternativo, la página no se publica.
- Dados dos editores, el segundo que guarda sobre una versión vieja recibe conflicto.

## Patrones
**Strategy** por tipo de bloque para validar (la web tiene su propio dibujante por tipo) y **Memento** para las revisiones publicadas. Bloques tipados en JSON, no HTML.

## Datos y contratos
```
SitePage(id, slug, title, seoDescription, status DRAFT|PUBLISHED|HIDDEN, template, version)
PageRevision(id, pageId, blocks jsonb, createdAt, createdBy, publishedAt?)
MenuItem(id, parentId?, label, pageId? | externalUrl?, position)
NewsItem(id, slug, title, publishedOn, summary, blocks jsonb, imageId?)
MediaAsset(id, fileName, contentType, width, height, altText, storageKey, createdBy)
SiteRedirect(id, fromPath único, toPath)

/website/pages · /website/pages/{id}/revisions · /website/menu · /website/news · /website/redirects
POST /website/media
POST /website/pages/{id}/preview-links          → {url}
GET  /integrations/web/v1/content               → páginas publicadas, menú, novedades, redirecciones
GET  /integrations/web/v1/previews/{token}      → borrador
GET  /public/website-media/{storageKey}         → solo archivos usados en algo publicado
```
La web guarda copia del contenido y de los archivos igual que del catálogo.

## Servicios, repositorios y excepciones
`SitePageEditor`, `SitePagePublisher`, `PublishedContentAssembler`, `PreviewLinkIssuer`; un repositorio por agregado; `StalePageRevisionException`, `UnsafeContentException`, `MissingAlternativeTextException`, `ExpiredPreviewLinkException`.

## Migración (sin número)
`site_page`, `page_revision`, `menu_item`, `news_item`, `media_asset`, `site_redirect`, `preview_link`; permiso `website.publish`.

## Observabilidad
Auditoría de publicar, revertir y borrar.

## Tests
`draftIsNotExposed`, `publisherWithoutPermissionIsRejected`, `staleRevisionSaveConflicts`, `slugChangeCreatesRedirect`, `scriptInRichTextIsEscaped`, `javascriptUrlIsRejected`, `previewLinkWorksOnceAndExpires`, `unpublishedMediaIsNotServed`; un test por bloque.

## Componentes
Lista de páginas (`DataTable`), editor de bloques (componente nuevo, reordenar con botones) y biblioteca de imágenes. Boceto aprobado antes de codificar.

## Verificación
Recrear en DEV la portada, «Historia» y «Autoridades» sin ayuda de desarrollo y verlas en la web de prueba.
