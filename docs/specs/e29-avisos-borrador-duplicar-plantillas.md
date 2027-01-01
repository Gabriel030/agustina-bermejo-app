# (E29) Avisos: borrador, duplicar, plantillas, «enviar ahora» y cancelar el envío

Issue: #2799 · Estado: decisiones (DC-239) y boceto aprobados (31-dic-2026), R1 implementada (#3201), R2 a R5 pendientes.
Boceto (Artifact privado): https://claude.ai/artifact/DfcinGZxd4MLMCkRGCTLfr

## 1. Hoy

- `AnnouncementStatus` tiene `SCHEDULED` y `SENT`. Se puede crear, editar y eliminar.
- El docente gestiona desde `mis-comisiones/:sectionId` (pestaña Avisos), con asistente de dos pasos (grupo y mensaje) y pantalla de edición.
- Un programado solo se puede reprogramar o eliminar. Para mandarlo antes hay que crear otro.
- Preceptor y Director ven los avisos y sus lecturas en solo lectura.
- Con comisión cerrada no se ofrece crear, editar ni eliminar.

## 2. Reglas (según las decisiones de la sección 6)

| Estado | Se ve como | Acciones del docente | Lo ve Preceptor/Director | Lo ve el alumno |
|---|---|---|---|---|
| `DRAFT` (nuevo) | Borrador | Publicar, Editar, Duplicar, Eliminar | No | No |
| `SCHEDULED` | Programado | Enviar ahora, Editar, Cancelar envío, Duplicar, Eliminar | Sí | No |
| `SENT` | Visible / Vencido (como hoy) | Editar, Duplicar, Guardar como plantilla, Eliminar | Sí | Sí |

Transiciones: `DRAFT → SCHEDULED | SENT`, `SCHEDULED → SENT | DRAFT`. Un enviado no vuelve atrás.

- Los destinatarios se calculan al enviar, no al guardar el borrador (igual que un programado hoy).
- Un borrador exige título; el mensaje puede quedar vacío. Publicar o programar exige ambos.
- Un borrador no tiene fecha de envío. No notifica, no suma lecturas y no se borra solo.
- Si la caducidad de un borrador quedó en el pasado, al publicar se pide elegir otra.
- «Enviar ahora» y el envío automático pueden coincidir: gana uno y el otro recibe «este aviso ya se envió» (versión optimista, ya existe `@Version`).
- «Enviar ahora» y «Publicar aviso» piden confirmación con el grupo y la cantidad (hoy el asistente publica sin confirmar).
- Si el aviso ya se envió o la acción falla, se avisa y se actualiza la lista; el botón queda en curso mientras tanto.
- La pantalla de Preceptor/Director no se rediseña y no suma filtro: solo deja de recibir borradores.
- Comisión cerrada: no se ofrecen ni se aceptan estas acciones.
- Duplicar no guarda nada hasta que el docente publica, programa o guarda el borrador.

### Pantalla: información a demanda

- La fila muestra solo título, estado y fecha de envío; el filtro no lleva contadores.
- Al abrirla: mensaje, una línea de contexto, la acción principal, «Editar» y «Más opciones». Categoría, creado y vencimiento quedan en «Ver detalles».
- En el formulario, categoría, fechas y vencimiento van plegados en «Más opciones», con un resumen a la vista. Se abre solo al editar un programado o si el vencimiento ya pasó.
- Reemplaza las columnas actuales de la tabla de avisos del docente (orden y filtro por columna, P3, quedan en Estado y Envío).

## 3. Contrato

| Cambio | Detalle |
|---|---|
| `POST …/{subject\|course}-sections/{id}/announcements` | Campo opcional `draft` (boolean) |
| `PUT /announcements/{id}` | Acepta borradores; admite cambiar el grupo como en un programado |
| `POST /announcements/{id}/publish` | Nuevo. Cuerpo opcional `{scheduledFor}`. Sin cuerpo: envía ya (`DRAFT` o `SCHEDULED`). Con fecha: programa (`DRAFT`) |
| `POST /announcements/{id}/unschedule` | Nuevo. `SCHEDULED → DRAFT`, limpia `scheduledFor` |
| `AnnouncementResponse` | `status` suma `DRAFT`; suma `audience` (grupo elegido), necesario para editar y duplicar |
| `GET/POST/PUT/DELETE /me/announcement-templates` | Nuevo (rebanada 5) |

Sumar un valor al enum de respuesta puede hacer que `scripts/contract-diff.sh` lo marque como rompedor: el PR de contrato lo evalúa con `cell-contract-label`.

Sin permisos nuevos: publicar y plantillas usan `announcement.create`; cancelar el envío usa `announcement.update`. Siempre se exige ser docente actual de la comisión.

Base de datos: `status` es `varchar(16)`, pero el check `announcement_status_enum` solo admite `SCHEDULED` y `SENT`, así que R2 lleva una migración para sumar `DRAFT` (V794). Las plantillas suman tabla (número con `scripts/next-migration.sh`).

## 4. Rebanadas

Puntos relativos: 3 = chica, 5 = media, 8 = grande. Orden recomendado: 1 → 5. La 3, 4 y 5 dependen del campo `audience` y de `DRAFT` que entran en la 2.

### R1 · Enviar ahora un programado (3)

- **Se observa:** en la fila desplegada de un programado, «Enviar ahora» pide confirmación con la cantidad actual de destinatarios; al confirmar pasa a enviado y el alumno lo recibe.
- **Alcance:** `publish` para `SCHEDULED` sin cuerpo; botón y diálogo; la pantalla de edición reemplaza el texto «para enviarlo ahora, creá un aviso nuevo» por la opción «Ahora».
- **Tests backend:** `publishingScheduledAnnouncementSendsItToCurrentAudience`, `publishingSentAnnouncementReturnsConflict`, `instructorOfAnotherSectionCannotPublish`, `dispatchJobSkipsAlreadyPublishedAnnouncement`.
- **Tests frontend:** `sendNowAsksForConfirmationWithRecipientCount`, `sendNowIsHiddenForSentAnnouncement`, `sendNowIsHiddenWhenSectionIsClosed`.

### R2 · Cancelar el envío sin borrar (5)

- **Se observa:** «Cancelar envío» deja el aviso como Borrador; aparece el filtro Todos · Enviados · Programados · Borradores; el borrador se publica o se programa de nuevo.
- **Alcance:** `DRAFT`, `unschedule`, `publish` con fecha, `audience` en la respuesta; los listados de Preceptor/Director y de lecturas excluyen borradores; segmentado (`KpiSegmentedGroup`, como Novedades).
- **Tests backend:** `unschedulingReturnsAnnouncementToDraft`, `unscheduledAnnouncementIsNotSentByDispatchJob`, `draftIsNotListedForSectionStaffReaders`, `draftIsNotInStudentFeed`, `unschedulingSentAnnouncementReturnsConflict`.
- **Tests frontend:** `cancelSendKeepsAnnouncementAsDraft`, `draftFilterShowsOnlyDrafts`, `publishingDraftWithPastExpiryAsksForNewDate`.

### R3 · Guardar borrador (5)

- **Se observa:** en «Nuevo aviso» hay «Guardar borrador»; al salir con texto escrito se ofrece Guardar borrador, Descartar o Seguir escribiendo.
- **Alcance:** `draft` en el alta; editar borrador en la pantalla de edición (con «Guardar borrador» y «Publicar aviso»).
- **Tests backend:** `savingDraftRequiresOnlyTitle`, `savingDraftDoesNotNotifyAnyone`, `publishingDraftWithoutBodyIsRejected`, `updatingDraftKeepsItAsDraft`.
- **Tests frontend:** `saveDraftReturnsToListWithDraft`, `leavingWizardOffersToSaveDraft`, `publishStaysDisabledWithoutBody`.

### R4 · Duplicar (3)

- **Se observa:** «Duplicar» abre «Nuevo aviso» con título, mensaje, categoría y grupo copiados; sin fecha de envío, sin vencimiento y sin «Urgente».
- **Alcance:** solo frontend. Misma comisión.
- **Tests frontend:** `duplicatePrefillsMessageAndAudience`, `duplicateDoesNotCopyDatesNorUrgentFlag`, `duplicateSavesNothingUntilUserConfirms`.

### R5 · Plantillas personales (8)

- **Se observa:** «Guardar como plantilla» desde un aviso; en «Nuevo aviso», «Usar plantilla» abre un panel lateral para aplicar, renombrar o eliminar.
- **Alcance:** tabla `announcement_template` (dueño, nombre, título, mensaje, categoría), CRUD propio, panel `Sheet`. La plantilla no guarda grupo ni fechas. Aplicarla sobre un texto ya escrito pide confirmación.
- **Tests backend:** `templateIsVisibleOnlyToItsOwner`, `templateNameMustBeUniquePerOwner`, `deletingTemplateKeepsAnnouncements`.
- **Tests frontend:** `applyingTemplateFillsTitleBodyAndCategory`, `applyingTemplateOverWrittenTextAsksForConfirmation`, `emptyTemplateSheetExplainsHowToCreateOne`.

## 5. Casos de uso por rol

**Docente**
1. Empieza un aviso, lo guarda como borrador y lo termina otro día.
2. Programó un aviso para el lunes y la clase se suspende hoy: lo envía ahora.
3. Cambia la fecha del parcial: cancela el envío, corrige y vuelve a programar.
4. Repite cada mes el recordatorio de asistencia: duplica el anterior.
5. Usa el mismo texto en varias comisiones: lo guarda como plantilla y lo aplica en cada una.

**Preceptor y Director**
1. Consultan enviados y programados en solo lectura, como hoy.
2. No ven borradores. Un envío cancelado desaparece de su listado.

**Alumno**
1. Recibe el aviso solo cuando se envía, a mano o por programación. Nunca ve borradores ni cancelados.

**Administrativo:** sin cambios.

## 6. Decisiones (DC-239, 31-dic-2026)

| # | Tema | Decidido |
|---|---|---|
| D1 | Envío cancelado | Vuelve a Borrador; no hay estado «Cancelado» |
| D2 | Borradores de una comisión | Los ven y gestionan todos sus docentes; Preceptor y Director no |
| D3 | Plantillas | Personales; las comunes de la institución quedan para más adelante |
| D4 | Qué exige un borrador | Solo título |
| D5 | Duplicar | Solo en la misma comisión; entre comisiones se usan plantillas |
| D6 | «Urgente» al duplicar | No se copia |

## 7. Fuera de alcance

Autoguardado, adjuntos, aviso a varias comisiones a la vez, plantillas con variables, historial de versiones.
