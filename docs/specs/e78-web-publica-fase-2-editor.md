# E78 fase 2 — Editor de contenido del sitio

Plan y convenciones: [plan](e78-web-publica-plan.md). Bloquea: P5 (esta fase asume la opción a, bloques predefinidos).

## Depende de
Fase 1B (`website`, publicación) y 1A (selector de imagen, tratamiento de imágenes). Quedan sin resolver: importación del contenido actual (fase 5).

## Qué tan libre es
El instituto crea, ordena, oculta y borra páginas; arma el menú de hasta dos niveles; y compone cada página con bloques. No elige tipografías, colores arbitrarios ni posiciones: el diseño lo garantizan las plantillas. No hay HTML ni scripts libres.

| Bloque | Uso actual que cubre |
|---|---|
| `HERO` | portada y cabecera de carrera |
| `RICH_TEXT` (párrafos, subtítulos, listas, negrita, enlaces) | historia, requisitos, políticas |
| `IMAGE`, `GALLERY` | novedades, comunidad |
| `CARDS` | cursos destacados, accesos |
| `OFFERING_GRID` (dinámico, filtra por tipo) | carreras y cursos |
| `PEOPLE` | autoridades |
| `FAQ` | preguntas frecuentes |
| `DOWNLOADS` (PDF) | mesas de examen |
| `LINK_BUTTON` | plataforma, formularios externos, WhatsApp |
| `CONTACT_FORM` | informes |
| `NEWS_LIST` | eventos y novedades |

## Flujos y criterios
1. Editar: borrador → vista previa → publicar. 2. Volver a una versión publicada anterior. 3. Novedades: alta con fecha y foto. 4. Un visitante envía una consulta.

- Dado un borrador sin publicar, cuando un visitante entra, entonces ve la versión publicada.
- Dado un usuario con `website.edit` sin `website.publish`, entonces puede guardar y previsualizar, no publicar.
- Dada una página usada en el menú, cuando se intenta borrar, entonces se avisa y se quita del menú con confirmación.
- Dado un cambio de slug en una página publicada, entonces se crea una redirección 301 desde la URL anterior.
- Dado texto con `<script>` o un enlace `javascript:`, entonces se muestra como texto o se rechaza.
- Dada una imagen de contenido sin texto alternativo, entonces no se puede publicar la página.
- Dados dos editores sobre la misma página, cuando el segundo guarda sobre una versión vieja, entonces recibe conflicto y no pisa nada.
- Dada una consulta válida, entonces aparece en Interesados (`Prospect`) con la oferta de interés y el mensaje.

## Patrones
- **Composite** simple y **Strategy** por bloque: `BlockRenderer` por `BlockType` valida y renderiza; agregar un bloque no toca el resto.
- **Memento** en revisiones: cada publicación guarda una revisión inmutable.
- Bloques tipados en JSON con esquema, no HTML: seguro por construcción.

## Datos y contratos
```
SitePage(id, slug, title, seoDescription, status DRAFT|PUBLISHED|HIDDEN, template, version)
PageRevision(id, pageId, blocks jsonb, createdAt, createdBy, publishedAt?)
MenuItem(id, parentId?, label, pageId? | externalUrl?, position)
NewsItem(id, slug, title, publishedOn, summary, blocks jsonb, imageId?)
MediaAsset(id, fileName, contentType, width, height, altText, storageKey, createdBy)
SiteRedirect(id, fromPath único, toPath)
```
`/website/pages`, `/website/pages/{id}/revisions`, `/website/menu`, `/website/news`, `/website/redirects`, `POST /website/media` (imágenes y PDF, tipo verificado por contenido), `POST /website/pages/{id}/preview` (HTML sin publicar, solo con sesión). `CONTACT_FORM` usa `POST /prospects` ampliado con `message` y `offeringType`/`offeringId` opcionales, con el rate limit existente, campo trampa y aceptación de privacidad.

## Migración (sin número)
`site_page`, `page_revision`, `menu_item`, `news_item`, `media_asset`, `site_redirect`; columnas nuevas de interesado.

## Observabilidad
Auditoría de publicar, revertir y borrar; contador de consultas rechazadas por abuso.

## Tests
`draftIsNotPublic`, `publisherWithoutPermissionIsRejected`, `staleRevisionSaveConflicts`, `slugChangeCreatesRedirect`, `scriptInRichTextIsEscaped`, `javascriptUrlIsRejected`, `contactFormCreatesProspect`; un test por bloque. E2E: editar, previsualizar, publicar.

## Componentes
Lista de páginas (`DataTable`), editor de bloques (componente nuevo; reordenar con botones subir y bajar, accesible), selector de imagen (el de 1A con biblioteca). Boceto previo obligatorio.

## Verificación
Recrear en DEV la portada, una carrera y «Autoridades» sin ayuda de desarrollo.
