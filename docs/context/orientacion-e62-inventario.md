# Inventario de funciones por rol y propuesta de menú por tareas (E62)

> Estado: **propuesta esperando decisión** (issue #2526). Sin cambios de código ni de rutas.
> Fuente: `frontend/src/routes/roleMenu.js` y `frontend/src/features/*/routes.jsx` de `develop`, 20-dic-2026.
> Mockups: Artifact «E62 Mapa del menú por tareas» y Artifact «E62 Modal Primeros pasos».
> Revisión de `ux-advisor`: ver sección 5.

Este documento complementa a `frontend/src/features/help/content/INVENTARIO.md` (E35), que lista las **146 rutas** y qué tarea del manual cubre cada una. Acá se lista **lo que aparece en el menú de cada rol** (entradas de `roleMenu.js`) y se propone dónde debería estar cada función. Sirve de base para el manual por rol.

## 1. Cómo leer las tablas

- «Grupo actual» y «Sección» son los de `MENU_GROUPS` en `roleMenu.js`.
- Una entrada solo se muestra si tiene pantalla real para el rol y el permiso (`menuAccess.js`). Las tablas listan las entradas **declaradas**; Subdirector hereda las de Administrativo salvo dos.
- «Propuesta E62» es grupo › sección › nombre nuevo. Un nombre distinto del actual es un renombre de texto; **las rutas no cambian**.
- Dónde esperaría encontrarla un usuario nuevo: ver la tabla de tareas de la sección 3.

## 2. Resumen de entradas por rol (hoy)

| Rol | Entradas declaradas | Grupos |
|---|---|---|
| Director | 50 | 8 |
| Subdirector | 40 | 8 |
| Administrativo | 40 | 7 |
| Preceptor | 17 | 4 |
| Docente | 4 | sin grupos |
| Alumno | 8 | 5 |
| Admin de plataforma | 5 | sin grupos |

## 3. Tareas del usuario: dónde está hoy y dónde estará

| Quiero… | Hoy | Propuesta |
|---|---|---|
| Cargar los feriados del año (Administrativo) | Académico › Oferta y períodos › Feriados. El Director no la tiene | Oferta y calendario › Calendario › Feriados |
| Traer alumnos desde una planilla (Director) | Instituto › Importación inicial | Personas › Padrón › Importar alumnos |
| Crear una carrera o una materia | Académico › Oferta › Gestión académica | Oferta y calendario › Qué se dicta › Carreras y materias |
| Armar las comisiones del año | Académico › Oferta › Oferta académica | Oferta y calendario › Qué se dicta › Ciclos y comisiones |
| Avisar a todos los alumnos | Admisión › Comunicación › Comunicaciones | Personas › Comunicación › Comunicaciones |
| Publicar una novedad en el inicio del alumno | Instituto › Novedades | Personas › Comunicación › Novedades |
| Emitir una constancia | Titulación › Constancias | Títulos › Constancias › Constancias |
| Dar de alta a un docente | Personas › Personal | Personas › Equipo › Personal |
| Anotarme a un final (Alumno) | Mis carreras › pestaña Mesas de examen | Mis estudios › Mesas de examen (atajo) |
| Inscribirme a un curso (Alumno) | «Oferta académica» | Inscribirme › Carreras y cursos disponibles |

La mejora de hallazgo es una hipótesis: se confirma con una prueba de árbol de 5 personas antes de programar.

## 4. Hallazgos (funciones duplicadas, mal ubicadas o con nombre confuso)

1. **El Director no tiene Feriados**: la ruta existe solo para Administrativo (`academic-structure/routes.jsx:42`).
2. **«Gestión académica» y «Oferta académica»** son dos nombres casi iguales para cosas contiguas.
3. **«Descuentos» aparece dos veces** (sección del CRM con «Presupuesto» y Facturación › Precios).
4. **Importación inicial** está 5.ª de 7 en «Instituto».
5. **«Solicitudes de asistencia»** cambia de grupo según el rol.
6. **Comunicar** está repartido: Comunicaciones, Invitaciones, Novedades, WhatsApp en tres o cuatro grupos. Propuesta: Comunicaciones y Novedades en Personas, Invitaciones en Padrón, WhatsApp en Ajustes.
7. **«Preceptores»** es la cobertura de comisiones, no un listado; **«Emitir por excepción»** no dice que es por deuda.
8. **«Aprobaciones»** muestra cosas distintas según el rol.
9. **«Ayuda»** está dentro del menú del avatar (`TopNav.jsx:106`).
10. Alumno: «Oferta académica» lleva al catálogo; las mesas de examen están dentro de «Mis carreras».

## 5. Inventario por rol

### Director

| Grupo actual | Sección | Función | Ruta | Propuesta E62 (grupo › sección › nombre) |
|---|---|---|---|---|
| (suelto) |  | Inicio | `/director/inicio` | Enlace directo |
| Personas |  | Alumnos | `/director/alumnos` | Personas › Padrón › Alumnos |
| Personas |  | Personal | `/director/personal` | Personas › Equipo › Personal |
| Personas |  | Preceptores | `/director/preceptores` | Personas › Equipo › Cobertura de preceptores |
| Personas |  | Invitaciones | `/director/invitaciones` | Personas › Padrón › Invitaciones para activar la cuenta |
| Admisión | Inscripciones | Listas de espera | `/director/inscripciones/listas-de-espera` | Ingreso › Solicitudes y espera › Listas de espera |
| Admisión | Inscripciones | Reuniones informativas | `/director/reuniones-informativas` | Ingreso › Solicitudes y espera › Reuniones informativas |
| Admisión | Comunicación | Comunicaciones | `/director/comunicaciones` | Personas › Comunicación › Comunicaciones |
| Admisión | CRM | Resumen | `/director/crm/resumen` | Ingreso › Interesados (CRM) › Resumen |
| Admisión | CRM | Tablero | `/director/crm/tablero` | Ingreso › Interesados (CRM) › Tablero |
| Admisión | CRM | Interesados | `/director/crm/interesados` | Ingreso › Interesados (CRM) › Interesados |
| Admisión | CRM | Mis tareas | `/director/crm/mis-tareas` | Ingreso › Interesados (CRM) › Mis tareas |
| Admisión | CRM | Contactos | `/director/crm/contactos` | Ingreso › Interesados (CRM) › Contactos |
| Admisión | CRM | Presupuesto | `/director/crm/presupuesto` | Ingreso › Interesados (CRM) › Presupuesto de descuentos |
| Académico | Oferta | Oferta académica | `/director/oferta-academica` | Oferta y calendario › Qué se dicta › Ciclos y comisiones |
| Académico | Oferta | Gestión académica | `/director/gestion-academica` | Oferta y calendario › Qué se dicta › Carreras y materias |
| Académico | Oferta | Aulas | `/director/aulas` | Oferta y calendario › Qué se dicta › Aulas |
| Académico | Oferta | Períodos | `/director/periodos` | Oferta y calendario › Calendario › Períodos |
| Académico | Oferta | Turnos | `/director/turnos` | Oferta y calendario › Calendario › Turnos de cursada |
| Académico | Evaluación | Esquemas de evaluación | `/director/esquemas-evaluacion` | Oferta y calendario › Qué se dicta › Esquemas de evaluación |
| Académico | Evaluación | Mesas de examen | `/director/mesas-de-examen` | Cursada › Exámenes y cierres › Mesas de examen |
| Académico | Evaluación | Cierres de comisión | `/director/cierres-de-comision` | Cursada › Exámenes y cierres › Cierres de comisión |
| Académico | Evaluación | Solicitudes de asistencia | `/director/solicitudes-de-asistencia` | Cursada › Asistencia › Solicitudes de asistencia |
| Académico | Seguimiento | Alumnos en riesgo | `/director/asistencia/en-riesgo` | Cursada › Asistencia › Alumnos en riesgo |
| Académico | Seguimiento | Retención por cohorte | `/director/analitica/retencion-por-cohorte` | Cursada › Seguimiento › Retención por cohorte |
| Académico | Seguimiento | Riesgo combinado | `/director/analitica/riesgo-combinado` | Cursada › Seguimiento › Riesgo combinado |
| Académico | Seguimiento | Reportes | `/director/reportes` | Cursada › Seguimiento › Reportes |
| Facturación | Cobranza | Estados de cuenta | `/director/facturacion` | Cobranza › Cobrar › Estados de cuenta |
| Facturación | Cobranza | Recordatorios de pago | `/director/recordatorios-de-pago` | Cobranza › Cobrar › Recordatorios de pago |
| Facturación | Cobranza | Bloqueo por deuda | `/director/bloqueo-por-deuda` | Cobranza › Cobrar › Bloqueo por deuda |
| Facturación | Cobranza | Simulador de cuota | `/director/simulador-de-cuota` | Cobranza › Precios y descuentos › Simulador de cuota |
| Facturación | Cobranza | Medios de pago | `/director/medios-de-pago` | Cobranza › Cobrar › Medios de pago |
| Facturación | Precios | Precios | `/director/precios` | Cobranza › Precios y descuentos › Precios |
| Facturación | Precios | Descuentos | `/director/descuentos` | Cobranza › Precios y descuentos › Descuentos |
| Facturación | Precios | Términos del pago anual | `/director/terminos-del-pago-anual` | Cobranza › Precios y descuentos › Términos del pago anual |
| Facturación | Emisión y balance | Emisión mensual | `/director/emision-mensual` | Cobranza › Emisión y balance › Emisión mensual |
| Facturación | Emisión y balance | Financiero | `/director/financiero` | Cobranza › Emisión y balance › Balance financiero |
| Titulación |  | Constancias | `/director/constancias` | Títulos › Constancias › Constancias |
| Titulación |  | Emitir por excepción | `/director/constancias-por-excepcion` | Títulos › Constancias › Constancia por excepción de deuda |
| Titulación |  | Egresos | `/director/egresos` | Títulos › Egresos › Egresos |
| Titulación |  | Plantilla de certificados | `/director/plantilla-de-certificados` | Títulos › Egresos › Plantilla de certificados |
| Titulación |  | Firmantes | `/director/firmantes` | Títulos › Egresos › Firmantes |
| Instituto |  | Ajustes del instituto | `/director/ajustes-del-instituto` | Instituto › Ajustes › Ajustes del instituto |
| Instituto |  | WhatsApp | `/director/whatsapp` | Instituto › Ajustes › WhatsApp |
| Instituto |  | Novedades | `/director/novedades` | Personas › Comunicación › Novedades |
| Instituto |  | Importación inicial | `/director/importacion-inicial` | Personas › Padrón › Importar alumnos |
| Instituto |  | Backups | `/director/backups` | Instituto › Seguridad y datos › Backups |
| Instituto |  | Auditoría | `/director/auditoria` | Instituto › Seguridad y datos › Auditoría |
| Instituto |  | Roles y permisos | `/director/permisos` | Instituto › Ajustes › Roles y permisos |
| (suelto) |  | Aprobaciones | `/director/aprobaciones` | Fuera de la barra, con contador |

### Subdirector

| Grupo actual | Sección | Función | Ruta | Propuesta E62 (grupo › sección › nombre) |
|---|---|---|---|---|
| (suelto) |  | Inicio | `/subdirector/inicio` | Enlace directo |
| Personas |  | Alumnos | `/subdirector/alumnos` | Personas › Padrón › Alumnos |
| Personas |  | Personal | `/subdirector/personal` | Personas › Equipo › Personal |
| Personas |  | Invitaciones | `/subdirector/invitaciones` | Personas › Padrón › Invitaciones para activar la cuenta |
| Personas |  | Comunicaciones | `/subdirector/comunicaciones` | Personas › Comunicación › Comunicaciones |
| Personas |  | Novedades | `/subdirector/novedades` | Personas › Comunicación › Novedades |
| Inscripciones |  | Solicitudes de ingreso | `/subdirector/solicitudes-de-ingreso` | Ingreso › Solicitudes y espera › Solicitudes de ingreso |
| Inscripciones |  | Listas de espera | `/subdirector/inscripciones/listas-de-espera` | Ingreso › Solicitudes y espera › Listas de espera |
| CRM | Seguimiento | Resumen | `/subdirector/crm/resumen` | Ingreso › Interesados (CRM) › Resumen |
| CRM | Seguimiento | Tablero | `/subdirector/crm/tablero` | Ingreso › Interesados (CRM) › Tablero |
| CRM | Seguimiento | Interesados | `/subdirector/crm/interesados` | Ingreso › Interesados (CRM) › Interesados |
| CRM | Trabajo diario | Mis tareas | `/subdirector/crm/mis-tareas` | Ingreso › Interesados (CRM) › Mis tareas |
| CRM | Trabajo diario | Contactos | `/subdirector/crm/contactos` | Ingreso › Interesados (CRM) › Contactos |
| CRM | Descuentos | Presupuesto | `/subdirector/crm/presupuesto` | Ingreso › Interesados (CRM) › Presupuesto de descuentos |
| Académico | Oferta y períodos | Gestión académica | `/subdirector/gestion-academica` | Oferta y calendario › Qué se dicta › Carreras y materias |
| Académico | Oferta y períodos | Aulas | `/subdirector/aulas` | Oferta y calendario › Qué se dicta › Aulas |
| Académico | Oferta y períodos | Períodos | `/subdirector/periodos` | Oferta y calendario › Calendario › Períodos |
| Académico | Oferta y períodos | Feriados | `/subdirector/feriados` | Oferta y calendario › Calendario › Feriados |
| Académico | Cursada | Mesas de examen | `/subdirector/mesas-de-examen` | Cursada › Exámenes y cierres › Mesas de examen |
| Académico | Cursada | Cierres de comisión | `/subdirector/cierres-de-comision` | Cursada › Exámenes y cierres › Cierres de comisión |
| Académico | Cursada | Solicitudes de asistencia | `/subdirector/solicitudes-de-asistencia` | Cursada › Asistencia › Solicitudes de asistencia |
| Académico | Cursada | Alumnos en riesgo | `/subdirector/asistencia/en-riesgo` | Cursada › Asistencia › Alumnos en riesgo |
| Académico | Egresos y certificados | Egresos por verificar | `/subdirector/egresos-por-verificar` | Títulos › Egresos › Egresos por verificar |
| Académico | Egresos y certificados | Egresos | `/subdirector/egresos` | Títulos › Egresos › Egresos |
| Académico | Egresos y certificados | Plantilla de certificados | `/subdirector/plantilla-de-certificados` | Títulos › Egresos › Plantilla de certificados |
| Académico | Egresos y certificados | Firmantes | `/subdirector/firmantes` | Títulos › Egresos › Firmantes |
| Académico | Egresos y certificados | Constancias | `/subdirector/constancias` | Títulos › Constancias › Constancias |
| Académico | Reportes | Reportes | `/subdirector/reportes` | Cursada › Seguimiento › Reportes |
| Académico | Reportes | Retención por cohorte | `/subdirector/analitica/retencion-por-cohorte` | Cursada › Seguimiento › Retención por cohorte |
| Académico | Reportes | Riesgo combinado | `/subdirector/analitica/riesgo-combinado` | Cursada › Seguimiento › Riesgo combinado |
| Facturación |  | Estados de cuenta | `/subdirector/facturacion` | Cobranza › Cobrar › Estados de cuenta |
| Facturación |  | Simulador de cuota | `/subdirector/simulador-de-cuota` | Cobranza › Precios y descuentos › Simulador de cuota |
| Facturación |  | Emisión mensual | `/subdirector/emision-mensual` | Cobranza › Emisión y balance › Emisión mensual |
| Facturación |  | Recordatorios de pago | `/subdirector/recordatorios-de-pago` | Cobranza › Cobrar › Recordatorios de pago |
| Facturación |  | Medios de pago | `/subdirector/medios-de-pago` | Cobranza › Cobrar › Medios de pago |
| Facturación |  | Precios | `/subdirector/precios` | Cobranza › Precios y descuentos › Precios |
| Facturación |  | Descuentos | `/subdirector/descuentos` | Cobranza › Precios y descuentos › Descuentos |
| Facturación |  | Financiero | `/subdirector/financiero` | Cobranza › Emisión y balance › Balance financiero |
| (suelto) |  | Aprobaciones | `/subdirector/aprobaciones` | Fuera de la barra, con contador |
| (suelto) |  | Roles y permisos | `/subdirector/permisos` | Instituto › Ajustes › Roles y permisos |

### Administrativo

| Grupo actual | Sección | Función | Ruta | Propuesta E62 (grupo › sección › nombre) |
|---|---|---|---|---|
| (suelto) |  | Inicio | `/administrativo/inicio` | Enlace directo |
| Personas |  | Alumnos | `/administrativo/alumnos` | Personas › Padrón › Alumnos |
| Personas |  | Personal | `/administrativo/personal` | Personas › Equipo › Personal |
| Personas |  | Preceptores | `/administrativo/preceptores` | Personas › Equipo › Cobertura de preceptores |
| Personas |  | Invitaciones | `/administrativo/invitaciones` | Personas › Padrón › Invitaciones para activar la cuenta |
| Personas |  | Comunicaciones | `/administrativo/comunicaciones` | Personas › Comunicación › Comunicaciones |
| Personas |  | Novedades | `/administrativo/novedades` | Personas › Comunicación › Novedades |
| Inscripciones |  | Solicitudes de ingreso | `/administrativo/solicitudes-de-ingreso` | Ingreso › Solicitudes y espera › Solicitudes de ingreso |
| Inscripciones |  | Listas de espera | `/administrativo/inscripciones/listas-de-espera` | Ingreso › Solicitudes y espera › Listas de espera |
| CRM | Seguimiento | Resumen | `/administrativo/crm/resumen` | Ingreso › Interesados (CRM) › Resumen |
| CRM | Seguimiento | Tablero | `/administrativo/crm/tablero` | Ingreso › Interesados (CRM) › Tablero |
| CRM | Seguimiento | Interesados | `/administrativo/crm/interesados` | Ingreso › Interesados (CRM) › Interesados |
| CRM | Trabajo diario | Mis tareas | `/administrativo/crm/mis-tareas` | Ingreso › Interesados (CRM) › Mis tareas |
| CRM | Trabajo diario | Contactos | `/administrativo/crm/contactos` | Ingreso › Interesados (CRM) › Contactos |
| CRM | Descuentos | Presupuesto | `/administrativo/crm/presupuesto` | Ingreso › Interesados (CRM) › Presupuesto de descuentos |
| Académico | Oferta y períodos | Gestión académica | `/administrativo/gestion-academica` | Oferta y calendario › Qué se dicta › Carreras y materias |
| Académico | Oferta y períodos | Aulas | `/administrativo/aulas` | Oferta y calendario › Qué se dicta › Aulas |
| Académico | Oferta y períodos | Períodos | `/administrativo/periodos` | Oferta y calendario › Calendario › Períodos |
| Académico | Oferta y períodos | Feriados | `/administrativo/feriados` | Oferta y calendario › Calendario › Feriados |
| Académico | Cursada | Mesas de examen | `/administrativo/mesas-de-examen` | Cursada › Exámenes y cierres › Mesas de examen |
| Académico | Cursada | Cierres de comisión | `/administrativo/cierres-de-comision` | Cursada › Exámenes y cierres › Cierres de comisión |
| Académico | Cursada | Solicitudes de asistencia | `/administrativo/solicitudes-de-asistencia` | Cursada › Asistencia › Solicitudes de asistencia |
| Académico | Cursada | Alumnos en riesgo | `/administrativo/asistencia/en-riesgo` | Cursada › Asistencia › Alumnos en riesgo |
| Académico | Reportes | Reportes | `/administrativo/reportes` | Cursada › Seguimiento › Reportes |
| Académico | Reportes | Retención por cohorte | `/administrativo/analitica/retencion-por-cohorte` | Cursada › Seguimiento › Retención por cohorte |
| Facturación |  | Estados de cuenta | `/administrativo/facturacion` | Cobranza › Cobrar › Estados de cuenta |
| Facturación |  | Simulador de cuota | `/administrativo/simulador-de-cuota` | Cobranza › Precios y descuentos › Simulador de cuota |
| Facturación |  | Emisión mensual | `/administrativo/emision-mensual` | Cobranza › Emisión y balance › Emisión mensual |
| Facturación |  | Recordatorios de pago | `/administrativo/recordatorios-de-pago` | Cobranza › Cobrar › Recordatorios de pago |
| Facturación |  | Medios de pago | `/administrativo/medios-de-pago` | Cobranza › Cobrar › Medios de pago |
| Facturación |  | Precios | `/administrativo/precios` | Cobranza › Precios y descuentos › Precios |
| Facturación |  | Descuentos | `/administrativo/descuentos` | Cobranza › Precios y descuentos › Descuentos |
| Facturación |  | Financiero | `/administrativo/financiero` | Cobranza › Emisión y balance › Balance financiero |
| Facturación |  | Aprobaciones | `/administrativo/aprobaciones` | Fuera de la barra, con contador |
| Titulaciones |  | Egresos por verificar | `/administrativo/egresos-por-verificar` | Títulos › Egresos › Egresos por verificar |
| Titulaciones |  | Egresos | `/administrativo/egresos` | Títulos › Egresos › Egresos |
| Titulaciones |  | Constancias | `/administrativo/constancias` | Títulos › Constancias › Constancias |
| Titulaciones |  | Emitir por excepción | `/administrativo/constancias-por-excepcion` | Títulos › Constancias › Constancia por excepción de deuda |
| Titulaciones |  | Plantilla de certificados | `/administrativo/plantilla-de-certificados` | Títulos › Egresos › Plantilla de certificados |
| Titulaciones |  | Firmantes | `/administrativo/firmantes` | Títulos › Egresos › Firmantes |

### Preceptor

| Grupo actual | Sección | Función | Ruta | Propuesta E62 (grupo › sección › nombre) |
|---|---|---|---|---|
| (suelto) |  | Inicio | `/preceptor/inicio` | Enlace directo |
| (suelto) |  | Alumnos | `/preceptor/alumnos` | Personas › Padrón › Alumnos |
| Inscripciones |  | Solicitudes de ingreso | `/preceptor/solicitudes-de-ingreso` | Ingreso › Solicitudes y espera › Solicitudes de ingreso |
| Inscripciones |  | Listas de espera | `/preceptor/inscripciones/listas-de-espera` | Ingreso › Solicitudes y espera › Listas de espera |
| Inscripciones |  | Reuniones informativas | `/preceptor/reuniones-informativas` | Ingreso › Solicitudes y espera › Reuniones informativas |
| CRM | Seguimiento | Resumen | `/preceptor/crm/resumen` | Ingreso › Interesados (CRM) › Resumen |
| CRM | Seguimiento | Tablero | `/preceptor/crm/tablero` | Ingreso › Interesados (CRM) › Tablero |
| CRM | Seguimiento | Interesados | `/preceptor/crm/interesados` | Ingreso › Interesados (CRM) › Interesados |
| CRM | Trabajo diario | Mis tareas | `/preceptor/crm/mis-tareas` | Ingreso › Interesados (CRM) › Mis tareas |
| CRM | Trabajo diario | Contactos | `/preceptor/crm/contactos` | Ingreso › Interesados (CRM) › Contactos |
| CRM | Descuentos | Presupuesto | `/preceptor/crm/presupuesto` | Ingreso › Interesados (CRM) › Presupuesto de descuentos |
| Académico | Oferta y períodos | Oferta académica | `/preceptor/oferta-academica` | Oferta y calendario › Qué se dicta › Ciclos y comisiones |
| Académico | Oferta y períodos | Aulas | `/preceptor/aulas` | Oferta y calendario › Qué se dicta › Aulas |
| Académico | Oferta y períodos | Períodos | `/preceptor/periodos` | Oferta y calendario › Calendario › Períodos |
| Académico | Cursada | Mesas de examen | `/preceptor/mesas-de-examen` | Cursada › Exámenes y cierres › Mesas de examen |
| Académico | Cursada | Solicitudes de asistencia | `/preceptor/solicitudes-de-asistencia` | Cursada › Asistencia › Solicitudes de asistencia |
| Académico | Cursada | Alumnos en riesgo | `/preceptor/asistencia/en-riesgo` | Cursada › Asistencia › Alumnos en riesgo |

### Docente

| Grupo actual | Sección | Función | Ruta | Propuesta E62 (grupo › sección › nombre) |
|---|---|---|---|---|
| (suelto) |  | Inicio | `/docente/inicio` | Enlace directo |
| (suelto) |  | Mis comisiones | `/docente/mis-comisiones` | Sin cambios |
| (suelto) |  | Tomar asistencia | `/docente/tomar-asistencia` | Sin cambios |
| (suelto) |  | Mesas de examen | `/docente/mesas-de-examen` | Cursada › Exámenes y cierres › Mesas de examen |

### Alumno

| Grupo actual | Sección | Función | Ruta | Propuesta E62 (grupo › sección › nombre) |
|---|---|---|---|---|
| (suelto) |  | Inicio | `/alumno/inicio` | Enlace directo |
| Estudios |  | Calendario | `/alumno/calendario` | Mis estudios › Calendario |
| Estudios |  | Mis cursos | `/alumno/mis-cursos` | Mis estudios › Mis cursos y notas |
| Estudios |  | Mis carreras | `/alumno/mis-carreras` | Mis estudios › Mis carreras |
| Estudios |  | Mis certificados | `/alumno/mis-certificados` | Mis estudios › Mis certificados |
| (suelto) |  | Pagos | `/alumno/pagos` | Enlace directo |
| (suelto) |  | Oferta académica | `/catalogo` | Inscribirme › Carreras y cursos disponibles |
| (suelto) |  | Reuniones informativas | `/alumno/reuniones-informativas` | Ingreso › Solicitudes y espera › Reuniones informativas |

### Admin de plataforma

| Grupo actual | Sección | Función | Ruta | Propuesta E62 (grupo › sección › nombre) |
|---|---|---|---|---|
| (suelto) |  | Institutos | `/platform_admin/institutos` | Sin cambios |
| (suelto) |  | Módulos | `/platform_admin/modulos` | Sin cambios |
| (suelto) |  | Primer director | `/platform_admin/primer-director` | Crear primer director |
| (suelto) |  | Auditoría | `/platform_admin/auditoria` | Instituto › Seguridad y datos › Auditoría |
| (suelto) |  | Backups | `/platform_admin/backups` | Instituto › Seguridad y datos › Backups |

## 6. Primeros pasos: orden real de dependencias (verificado dos veces contra el backend)

Cadena: **Equipo** (el Director crea un Administrativo) → Feriados → Período. Materias aprobadas + Carrera (nace con plan v1 activo) → materias agregadas al plan. Docentes y al menos un preceptor → Cohorte (carrera + período + preceptor responsable). Aulas + Período + materias del plan → Ciclo y comisiones → docente titular → enviar → Director aprueba → evaluación de cada comisión aprobada → preceptor por comisión → abrir la cohorte.

| Paso | Lo exige | Fuente |
|---|---|---|
| Equipo | el Director solo crea Administrativo y Subdirector; docentes y preceptores los crea Administrativo o Subdirector | `StaffRoleAssignmentPolicy.java:18-21` |
| Feriados | nada; mínimo 5 por año actual o futuro; los años pasados no se exigen | `HolidayYearGuard.java:14,27-39` |
| Materias | solo las activas (aprobadas por el Director) admiten comisiones | `Subject.java:131-135` |
| Carrera y plan | la carrera crea su plan inicial activo; las materias de 1.er año necesitan año curricular 1 | `ProgramService.java:70`, `CurriculumPlan.java:76-87` |
| Período | feriados del año de inicio | `TermCreation.java:37` |
| Cohorte | carrera, período y al menos un preceptor responsable; con facturación activa, plantilla | `ProgramTermCohortCreation.java:42-60`, `CohortResponsibleAssigner.java:68-74` |
| Ciclo y comisiones | período activo, feriados, materia del plan vigente, aulas | `TermOfferingGuard.java:23`, `SubjectOfferingGuard.java:45` |
| Enviar ciclo | docente titular en todas las comisiones | `CycleSubmission.java:54-66` |
| Evaluación | esquema enviado por el docente y aprobado por el Director en cada comisión de 1.er año | `CohortReadinessChecker.java:127-129` |
| Abrir cohorte | checklist `readiness` completo | `CohortReadinessChecker.java`, `ProgramCohortOpening.java:35` |
| Importación | camino aparte, solo Director, facturación apagada; importa datos históricos, no feriados ni accesos | `ImportBatchCreator.java:49` |

Esta tabla corrige la primera versión de esta sección, que ponía la cohorte después del plan y no mencionaba el equipo, las aulas ni la evaluación.

**Correcciones al manual** (`from-zero-to-open-year.md`), a hacer cuando se apruebe: falta el paso previo «armar el equipo»; la cohorte pide un preceptor responsable al crearse y toma el plan solo (el plan vigente se exige al abrirla); la carrera ya nace con plan activo; faltan aulas y evaluación aprobada entre los requisitos para abrir; el mínimo es 5 feriados por año y se exigen hasta dentro de dos años para ciclos; al aprobar un ciclo de carrera no se valida el preceptor; con facturación activa la cohorte se crea desde una plantilla.

## 7. Revisión de ux-advisor

Veredicto de las dos propuestas: **APROBADO CON AJUSTES**. Ajustes ya incorporados en los Artifacts:

- Barra del Director: de 10 a 7 grupos (Personas, Ingreso, Oferta y calendario, Cursada, Cobranza, Títulos, Instituto) más Inicio; «Aprobaciones» queda fuera de la barra con contador en texto.
- Reubicados: Importar alumnos e Invitaciones en Personas › Padrón; WhatsApp en Instituto › Ajustes; «Financiero» pasa a «Balance financiero» y «Turnos» a «Turnos de cursada» (este último a confirmar).
- Modal: pasos en tres etapas (Calendario, Oferta, Apertura), filtro «Solo mis pasos» según el rol, ilustraciones decorativas con `aria-hidden`, y estados (cargando, error, todo hecho, sin permiso) en la especificación.

Quedan sin verificar y se hacen con la pantalla real: teclado y lector de pantalla, contraste de las ilustraciones, y la prueba de árbol con usuarios. El `ux-advisor` no verificó contra el backend las dependencias; eso se hizo aparte (sección 6).


## 8. Validación por rol (seis revisores independientes, 20-dic-2026)

Cada revisor se puso en el lugar de un rol (Director nuevo, Administrativo, Preceptor y Docente, Alumno y Subdirector), uno revisó el orden por frecuencia de uso y otro verificó el orden de la configuración inicial contra el código. Todos dieron «con ajustes» o «con errores» y todo lo siguiente se incorporó a los Artifacts:

- **Configuración inicial:** faltaba el paso «Armá tu equipo» (un Director solo no puede cargar feriados, carrera ni cohorte), las aulas, la evaluación aprobada por comisión y el alta de preceptores antes de la cohorte. «Docentes» no lo hace el Director.
- **Botones del modal:** la ruta se arma con el rol de quien mira; si el rol no tiene la pantalla, dice a quién pedírselo.
- **Orden de la barra:** lo diario primero (Personas, Ingreso, Cursada, Cobranza) y lo anual después (Oferta y calendario, Títulos, Instituto). «Emisión mensual» pasa a Cobrar y en Cursada va primero Asistencia. En Ingreso, «Mis tareas» e «Interesados» van antes que Resumen.
- **Errores míos corregidos:** el Inicio del Docente sí existe; el enlace a Mesas de examen del alumno usa `?tab=mesas-de-examen`; «atajo» no se muestra en pantalla.
- **Nombres:** «Novedades para alumnos», «Balance financiero», «Turnos de cursada», «Mis carreras y notas», «Mis comisiones y notas», «Mesas de examen (finales)». «Importar datos históricos» en lugar de «Importar alumnos» dentro de Primeros pasos.
- **Preceptor y Subdirector:** los grupos de hasta 4 pantallas se muestran sin subtítulos; el Subdirector ve «Roles y permisos» como enlace suelto.

**Sin resolver y a decidir por el dueño:** Feriados para el Director (D2/P1), si el Administrativo puede armar ciclos (hoy solo Preceptor), guía de 3 cards para el alumno nuevo (P5), qué roles abren Primeros pasos solos (P6), y si existe una pantalla donde el alumno pida su constancia de alumno regular.

**Límite de la validación:** son lecturas de código y de los mockups por agentes; no hay datos de uso medidos (el frontend no tiene analítica) ni prueba con personas. Falta la prueba de árbol de 5 personas por rol y, si se quiere ordenar por frecuencia real, 2 a 4 semanas de clics por ruta.
