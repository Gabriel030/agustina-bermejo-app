# Cursos con fechas propias, separados del ciclo lectivo (#3162)

Estado: propuesta para aprobar. No se codifica sin el visto del dueño.

Una carrera corre por ciclo lectivo, que está regulado. Un curso, oficial o no, empieza cuando el instituto quiera. Las carreras no cambian.

## 1. Qué está mal hoy

Un curso no tiene fechas propias: todo sale del período (`term`) elegido en el alta. Solo puede haber un período activo por año y tipo (`V168`), con cuatro tipos, así que hay como máximo cuatro ventanas de fechas por año, compartidas con las carreras.

| # | Falla | Dónde | Comprobación |
|---|---|---|---|
| 1 | Las cuotas arrancan con el período, no con el curso, y se cortan al terminar el período | `Course.canGenerateInvoice`, `CourseEnrollmentBilling.termContains` | test |
| 2 | Un curso queda atado al período con que se creó: una segunda edición en otro período no admite inscripciones | `CourseEnrollmentService.resolveSection`, `CourseService.update` | código |
| 3 | No se puede abrir ni aprobar una comisión si el período ya terminó | `TermOfferingGuard` | código |
| 4 | No se puede tomar asistencia fuera del período, y se admite antes del inicio real | `ClassDateValidator` | código |
| 5 | Un curso corto no puede cerrar actas hasta que termine el período | `CommissionClosureApprover.requireTermEnded` | código |
| 6 | Un curso que pasa el fin del período puede cerrarse solo a los 14 días, todavía cursando | `CommissionClosureAutoCloser` | código |
| 7 | La lista de espera de un curso que empieza a mitad de año nace vencida, y la de la comisión vence con la inscripción del período | `Course.waitlistDeadline`, `SectionWaitlistExpiration` | código |
| 8 | Los parciales y finales tienen que caer dentro del período | `SectionEvaluationConfigDateValidator` | lectura de la auditoría |
| 9 | Choques de aula y docente por el rango del período: conflictos falsos, y choques reales sin detectar fuera de él | `V463`, `V470`, `SectionScheduleSlotRepository` | lectura de la auditoría |
| 10 | Constancia y certificado dan el curso por terminado, y fechan el egreso, con el fin del período | `CourseInstitutionalRegularityRule`, `CourseGraduationSource` | lectura de la auditoría |
| 11 | El alta pide «Período académico» sin mostrar fechas; ninguna pantalla muestra cuándo empieza un curso | `CursoWizard`, ficha, catálogo, inscripción, alumno, docente | código |

## 2. Reglas decididas (30-dic)

1. Cada **comisión** de curso tiene apertura de inscripción, cierre de inscripción e inicio de cursada. Hay un calendario de inicios.
2. El cierre es configurable; por defecto, 4 semanas después del inicio.
3. Se respeta el cupo.
4. El precio del curso es un total dividido en tantas cuotas como meses dura. Todas completas, sin prorrateo.
5. Quien entra tarde paga, para inscribirse, los meses transcurridos y el mes en curso; después, mes a mes. Para cursos esto reemplaza lo que dice D-049.
6. El curso se paga siempre completo.
7. Cursos ya cargados: el inicio es el de su período.
8. Los preceptores se asignan a cada **comisión**, al abrirla. El alta del curso no los pide.

Las reglas 1 a 7 están registradas como D-580 a D-583.

Hoy el sistema también permite asignar preceptores al curso entero. Pendiente de confirmar: pasar esas asignaciones a las comisiones existentes de cada curso.

## 3. Propuesta

Las fechas van en la comisión de curso (su «edición», sobre `academic_offering_cycle`), no en el curso: así un mismo curso se dicta varias veces sin duplicarlo.

- Edición de curso: `start_date`, `end_date`, `registration_start`, `registration_end`, cupo. Sin `term_id`.
- Edición de carrera: sigue exigiendo `term_id`. Sin cambios.
- La inscripción al curso apunta a la edición; de ahí salen cuotas, lista de espera y fin de cursada.
- Un único componente «período de la comisión» que responde inicio, fin y cierre de inscripción: para cursos desde la edición, para carreras desde el período. Todo lo que hoy llama a `getTerm()` de un curso pasa por ahí.
- Cuotas: N meses desde el mes de inicio de la edición.
- `end_date` se precalcula como inicio + duración - 1 día y se puede corregir.

### Curso y comisión

Se unifica sobre la ficha única de curso (PR #3158); no se crea otra.

| Curso (qué se dicta) | Comisión (cuándo y cómo se dicta) |
|---|---|
| Nombre, categoría, duración, carga horaria | Modalidad: presencial, virtual o híbrida |
| | Preceptores |
| Título que otorga, a quién va dirigido y qué se aprende, requisitos | Inicio y último día de cursada |
| Temario (módulos y programa) | Apertura y cierre de inscripción |
| Imagen, catálogo, estado | Cupo; docente, aula y horario por módulo |

Para abrir una comisión se elige un curso ya creado. La modalidad pasa del curso a la comisión; como la regla de cobro solo por medios digitales (D-317) mira la modalidad, pasa a mirar la de la comisión en la que está inscripto el alumno.

En la ficha, las comisiones van en una tabla paginada con filtros por estado y modalidad.

### Coordinación con trabajo en curso

- PR #3158: ficha única de curso, base de esta pantalla.
- E64 S11 (#2771): el programa versionado del «Temario» ya está en `develop`; no se toca.
- E79 (PR #3150 y #3161): la pestaña «Web» va en la misma ficha; «Próximas fechas» sale de las comisiones y el catálogo publicado, que hoy informa la modalidad del curso, tiene que informar la de cada comisión.

### Contenido de la ficha pública: de dónde sale cada dato

Lo editable del curso se carga en su alta y ficha y lo comparten todas las comisiones. Confirmado (30-dic): para cursos, lo que ve la web se carga en el alta y la ficha; no hay pestaña «Web» aparte. Se mantienen el consentimiento en comentarios, el texto plano y el contrato de `sections` (`key`, `position`, `visible`, `items`).

| Sección pública | Origen | Hoy |
|---|---|---|
| Nombre, imagen, duración | Curso | Existe |
| De qué se trata, requisitos | Curso | Existe |
| Qué vas a aprender | Curso: temario y programa | Existe |
| Práctica | Curso | Falta |
| Certificado | Curso | Falta (existe el título que otorga) |
| Salida laboral: texto, roles, empresas con logo | Curso | Falta |
| Comentarios con permiso, preguntas frecuentes | Curso | Falta |
| Dirección, plataforma, grupos, centro de empleo, preguntas generales | Instituto, una sola vez | Falta |
| Próximas fechas, días y horarios, clases y horas por semana, modalidad | Comisiones | Se calcula |
| Precio | Precio versionado de cada comisión (D-584) | Falta (hoy es por curso) |
| Próximos cursos | Se calcula | Falta |

Datos solo de la web, también en la ficha del curso: frase corta, dirección legible (no se repite; se informan las anteriores), destacado, y orden y visibilidad de cada sección. Propuesta: los carga quien tenga el permiso `website.edit` previsto en E79, y solo con el módulo web prendido; sin eso no se muestran. El área «Gestión» queda en E79 fase 2 y alcanza a cursos.

### Precio por comisión (D-584)

- Cada comisión tiene su precio e historial; el curso no tiene precio propio. Al abrir una comisión se carga, precargado con el de la última.
- Un cambio es una versión nueva con autorización del director, en dos pasos, y puede aplicarse a varias comisiones a la vez.
- Solo alcanza a las comisiones que no empezaron; una empezada conserva su cuota.
- Pendiente: si quien ya está inscripto en una comisión sin empezar conserva el precio con el que se anotó.
- Reemplaza el precio por curso actual (D-214): los precios existentes pasan a sus comisiones. Suma a la fase 2 (datos, aprobación y emisión) y la agranda.

Choques con decisiones vigentes, sin resolver:
- D-362 dice que el curso se cobra por el total de una vez y las cuotas las da el medio de pago; D-581 lo cobra por mes.
- La maqueta del sitio muestra «Inscripción $50.000» en cursos; D-039 dice que un curso no tiene matrícula.

### Edición después de creado

- **Editar curso** (una página): datos, portada y dirección en la web, y cada sección de la ficha pública, con visibilidad y orden. «Próximas fechas» y «Próximos cursos» se calculan y no se editan a mano.
- **Editar comisión**: modalidad, cupo (nunca menor que los inscriptos), preceptores, fechas, y docente, aula y horario por módulo. Con la comisión empezada no se cambian inicio ni cuota. El precio se cambia aparte (D-584).
- Todo cambio se guarda en dos pasos, con la tabla Hoy / Nuevo.
- Alta, ficha y edición usan las mismas secciones, en el mismo orden y con los mismos nombres: un solo formulario. Alta y edición van en pasos. Curso: datos y portada, presentación, estudio y certificado, salida y preguntas, orden en la web. Comisión: cursada, fechas, docentes y horarios, precio. «Datos y contenido» es de solo lectura y va en una sola página.

### Volumen: 20 comisiones o más por curso

- **Tabla:** por defecto muestra las vigentes (sin las finalizadas); estados con contador, búsqueda por código, filtros de modalidad y preceptor, orden por inicio y 10 por página. El filtrado y la paginación los hace el servidor.
- **Calendario:** un mes a la vez, con filtros de curso y modalidad; hasta dos inicios por día y «+N más»; debajo, la lista paginada del mes o del día elegido. En el celular queda solo la lista.
- **Precios:** elegir todas las comisiones sin empezar o una por una.
- **Web pública:** «Próximas fechas» muestra las próximas tres con inscripción abierta y «Ver todas». La maqueta actual todavía muestra la lista entera.
- Salir de una edición con cambios sin guardar pide confirmación.

### Qué existe hoy y qué es nuevo

- **Existe en el curso:** nombre, categoría (área del catálogo), duración, carga horaria, título que otorga, a quién va dirigido y qué se aprende, requisitos, imagen, publicación en el catálogo, modalidad, cupo, fechas de inscripción y precio de lista. Los últimos cuatro pasan a la comisión.
- **Existe aparte:** el programa de cada módulo, con versiones, unidades, temas y práctica; y el certificado, que se genera solo. «Plan de estudio» tiene que leer ese programa, no cargar otra lista.
- **Nuevo:** frase corta, dirección de la página, destacado, «Así se cursa», salida laboral con empresas y logos, comentarios, preguntas frecuentes, orden y visibilidad de secciones, y la vista previa de la web.

### Campos y acciones sumados tras cruzar con la web

- **Curso:** lugares de práctica, aclaración del plan de estudio, nombre que figura en el certificado, ícono de cada tarjeta de «Así se cursa» y «mostrar los cupos que quedan». Horarios, clases y horas por semana, cuota y cupos se calculan desde las comisiones.
- **Comisión:** enlace de la clase, inscriptos y lista de espera, duplicar, cerrar la inscripción y suspender. Cerrar y suspender piden motivo y confirmación.
- **Pendiente de decidir:** qué pasa con lo pagado al suspender (devolución o saldo a favor), la cuota en promoción y la inscripción que muestra la web (un curso no tiene matrícula según D-039).
- **Preinscripción:** los botones «Preinscribirme» quedan en la web. El formulario no se hace en este trabajo; cuando se haga, sale desde la carrera o el curso y le llega a quienes manejan el CRM.

## 4. Tamaño

Auditoría estática del backend: 8 puntos de base de datos, 14 consultas que perderían filas sin avisar y 32 lugares de Java que leen el período de un curso. Alrededor de 30 pantallas o columnas. **Es grande.** Sacar el `NOT NULL` de `term_id` sin adaptar antes las consultas rompe cosas en silencio, incluso de carreras (el control de horario superpuesto y el recordatorio de evaluaciones).

## 5. Fases

Se agregan columnas primero, se migra el uso y recién al final se quita lo viejo.

| Fase | Entrega visible | Complejidad | Riesgo | Sesiones de trabajo |
|---|---|---|---|---|
| 1 | La comisión de curso tiene sus tres fechas y el alta las pide; se ve cuándo empieza cada curso y cada una admite inscripciones | L | Medio: migración y contrato | 2 |
| 2 | Cuotas sobre las fechas de la edición y pago de lo transcurrido al entrar tarde | L | Alto: plata | 2 |
| 3 | Asistencia, cierre, evaluaciones, lista de espera, constancias y calendario usan las fechas del curso | L | Medio | 2 |
| 4 | Choques de aula y docente por fechas reales (función SQL, triggers, exclusiones) | L | Alto: datos existentes pueden violar la restricción | 1 |
| 5 | Calendario de inicios, catálogo, alumno, docente y filtros «Período» | M | Bajo | 2 |
| 6 | Quitar `term_id` de los cursos | S | Medio | 1 |

La columna de sesiones es una estimación gruesa, sin medición previa.

Las fases 1 a 4 conviven con `term_id` poblado, así que se pueden entregar de a una. La 3 sale completa: si la asistencia usa fechas del curso y el autocierre sigue mirando el período, quedan inconsistentes.

**Hallazgo al programar la fase 1:** hoy se permite una sola comisión no rechazada por curso y período (índice `uk_cycle_course_term_active`, V487, y la validación del alta). Sin cambiarlo no se pueden abrir varias comisiones en el año. Entra en la fase 1.

El seguimiento está en los issues #3166 a #3178, con el orden y las migraciones en #3179.

## 6. Riesgos

- Un curso corto ya cargado sobre el período anual queda con inicio en marzo: hay que corregir sus fechas después de migrar.
- «Pagar para quedar inscripto» no se puede exigir con la facturación apagada (D-546), como hoy en producción.
- Las carreras se controlan con sus tests actuales y la matriz de equivalencia del planificador, sin modificarlos.

## 7. Preguntas abiertas

1. En la baja, ¿se corta el cobro (hoy, D-204 y D-296) o se debe el curso entero?
2. Con la facturación apagada, ¿quien entra tarde queda inscripto sin pagar nada en el sistema?
3. El personal que inscribe a mano, ¿puede dejar al alumno inscripto sin que haya pagado lo atrasado?
4. Cambiar el inicio de una comisión con cuotas ya emitidas, ¿se bloquea (recomendado)?
5. ¿Los cursos oficiales tienen alguna exigencia de actas o mesas por año lectivo? El sistema hoy no distingue oficial de no oficial.

La maqueta actual de la web muestra además una cuota en promoción con fecha límite y los cupos que quedan. La promoción no está contemplada en esta spec ni en el registro de decisiones: falta decidir si entra.

## 8. Fuera de alcance

El pago único en una sola factura (D-361 a D-364).
