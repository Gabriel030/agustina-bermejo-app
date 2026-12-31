# E79 fase 2 — Contenido de la ficha web

Plan y convenciones: [plan](e79-web-datos-plan.md). Sin decisiones pendientes (D7 y D9 resueltas; la ficha web es una pestaña de la ficha académica).

## Depende de
Fase 1 (documento de catálogo y módulo). Deja para la fase 5 las páginas, el menú y las novedades.

## Dónde vive
Decidido por el dueño (30-dic):

- **Carreras:** la ficha web es la pestaña **«Web»** dentro de la ficha de carrera, junto a la académica. No hay pantalla aparte.
- **Cursos:** lo que ve la web se carga en el alta y en la ficha del curso, **sin pestaña «Web»**. Ese trabajo **queda fuera de esta fase**: va en el issue #3162. Mantiene consentimiento en los comentarios, texto plano y el formato de `sections` del [plan](e79-web-datos-plan.md) §6, que es lo que el documento de catálogo entrega para cursos y carreras por igual.

Lo que sigue describe las carreras. La frase corta, la dirección legible (única, con las anteriores), el destacado y el orden y visibilidad de las secciones de un curso también van en su ficha (#3162); falta confirmar que los cargue quien tenga `website.edit` con el módulo encendido.

- Los datos académicos (título que otorga, requisitos, fechas, plan de estudios, precios) se ven en la pestaña **sin poder editarlos**; se cambian en la ficha académica.
- Solo es editable lo editorial: frase corta, «De qué se trata», secciones, dirección legible y destacado.
- «De qué se trata» viene precargado con el texto académico (`Course.audienceAndOutcomes`, `Program.graduationProfile`). Mientras no se guarde un texto propio, la web muestra el académico y sigue sus cambios; al guardar uno propio manda ese, con la opción de volver al académico.

## Flujos y criterios
El personal abre la pestaña «Web» de una carrera, completa frase corta, texto y secciones, las ordena, las oculta y guarda. La web las recibe en el siguiente pedido.

- Dado un usuario sin `website.edit` o con el módulo apagado, la pestaña no aparece.
- Dada una oferta sin texto web propio, el documento informa el texto académico vigente.
- Dado un texto web propio, un cambio del texto académico no lo pisa.
- Dado «volver al texto académico», el texto propio se descarta.

- Secciones: De qué se trata, Próximas fechas, Así se cursa, Plan de estudio, Certificado, Salida laboral, Comentarios, Preguntas frecuentes, Relacionados.
- Las fechas, el plan y los precios salen de los datos académicos; no se escriben a mano en la ficha.
- Dada una sección oculta, no viaja su contenido en el documento.
- Dada una sección sin contenido, se envía como no visible.
- Dada una dirección legible repetida, se rechaza. Si cambia, la anterior se sigue informando para redirigir.
- Dado un comentario sin consentimiento registrado, no se publica.
- Dado un usuario sin `website.edit`: 403.
- El texto es plano (sin HTML); la web lo escapa al mostrarlo.

## Área «Gestión»
Se agrega el área `MANAGEMENT`, que se muestra como «Gestión» en la app y en la web. El instituto reclasifica las ofertas desde la pantalla actual; no se reasigna ninguna automáticamente. Dada una oferta en «Gestión», el catálogo de la app la filtra y el documento de la web la informa. Cambian `CatalogArea`, las restricciones `program_catalog_area_enum` y `course_catalog_area_enum` y las etiquetas de `catalogOffering.js`. Verificar que el valor nuevo pase el control de contrato.

## Patrones
Sin patrón nuevo: una entidad de ficha con secciones de tipo cerrado (enum) y elementos `título/texto`.

## Datos y contratos
```
OfferingPage(id, offeringType, offeringId, slug único, summary, body, featured, position)
OfferingPageSection(pageId, key, position, visible)
OfferingPageItem(sectionId, position, title, body, consentRecordedAt?)
OfferingSlugHistory(pageId, slug)

GET|PUT /website/offering-pages/{type}/{offeringId}
```
El documento de la fase 1 suma `summary`, `featured`, `position`, `previousSlugs` y `sections`.

## Servicios, repositorios y excepciones
`OfferingPageEditor`, `OfferingPageFinder`; un repositorio por agregado; `DuplicateSlugException`, `MissingTestimonialConsentException`.

## Migración (sin número)
`offering_page`, `offering_page_section`, `offering_page_item`, `offering_slug_history`; las dos restricciones de área.

## Observabilidad
Log de cambios de ficha con oferta y autor.

## Tests
`managementAreaIsAcceptedAndExposed`, `aboutTextFollowsAcademicTextUntilOverridden`, `academicChangeKeepsOwnText`, `webTabIsHiddenWithoutPermission`, `hiddenSectionIsNotExposed`, `emptySectionIsNotVisible`, `duplicateSlugIsRejected`, `previousSlugIsReported`, `testimonialWithoutConsentIsNotExposed`, `editWithoutPermissionIsForbidden`.

## Componentes
Pestaña «Web» en la ficha de carrera: datos académicos en solo lectura, campos editoriales, lista ordenable de secciones, visibilidad y vista previa de texto. Boceto aprobado antes de codificar.

## Verificación
Cargar una carrera en DEV y comparar el documento con la maqueta; la de un curso se verifica con #3162.
