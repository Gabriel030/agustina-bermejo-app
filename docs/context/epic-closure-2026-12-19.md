# Cierre de épicas viejas — verificación del 19-dic-2026

Verificado contra `origin/develop` @ `6b0db06a3` (19-dic-2026) con `git grep`, `git ls-files`, la API de GitHub
(Issues y PRs mergeados) y el registro de decisiones (`docs/cell/decisions.md`). **No se ejecutó la aplicación
ni la suite de tests**: lo «hecho» significa que el código, los tests y los PRs existen y que los issues y las
decisiones coinciden; no que hoy pasen en verde. Lo que no pude verificar está marcado como tal.

Criterio del porcentaje real:

- **Hecho**: todo lo que la épica prometía existe en `develop`.
- **Hecho + diferido**: lo activo está hecho y lo que falta fue diferido por decisión registrada.
- **Falta**: queda trabajo propio de la épica sin diferir.

Tipos de faltante: **(a)** faltante real que se puede hacer ya · **(b)** diferido por decisión (billing apagado,
#1603, DC-74) · **(c)** depende de infraestructura o del dueño · **(d)** ya hecho pero el issue o el tablero
está desactualizado.

Las épicas no tienen un issue «épica» propio abierto salvo E52 y E21: el índice de cada una vive en Obsidian
(`docs/context/specs.md`). Por eso «issue cerrado o abierto» refiere al seguimiento que sí existe en GitHub.

## Tabla por épica

| Épica | % real | Evidencia (archivo o PR) | Faltantes | Issue |
|---|---|---|---|---|
| **E2** Autoservicio del alumno | **100 % hecho** | Inicio `workspace/pages/AlumnoInicio.jsx`; cambio de comisión `graduation/procedures/components/ChangeMySectionFlow.jsx`; calendario `MeCalendarFeedController.java`; proyección de egreso `GraduationProjectionPolicy.java`; mapa curricular (2 archivos `CurriculumMap*`); specs #1089, #1099, #1105, #1174, #1335 y #1336 cerradas | ninguno | sin issue abierto |
| **E21** Certificados de egreso | **100 % hecho** | Verificación por spec en el cuerpo de #2360 (`MeGraduationCertificateController.java`, `MyCertificates.jsx`, `GraduationCertificateController.java`); vista previa del PDF arreglada en #2387; #1609 y #2150 cerrados | (d) #2360 seguía abierto con el cierre ya comentado el 18-dic. (c) recapturar #2204 con un egresado demo: comparación visual, sin código. Pasar a 100 % en Obsidian: coordinador | **#2360 cerrado** |
| **E22** Transacciones en especialistas | **100 % hecho** | #1147 cerrado el 26-nov; `docs/cell/progress/1147-22.11b-12.md` con todos los criterios marcados; #1384 (atomicidad de listeners); 2 archivos `ListenerAtomicity*` en `backend/src/test` | ninguno. No ejecuté los ITs | sin issue abierto |
| **E26** Revisión visual y sistema de diseño | **100 % hecho** | 16 PRs mergeados con «E26» en el título (#1280 a #1569: núcleo sin degradés, botones a `Button`, guardas de accesibilidad y contraste #1569, pastilla «Más columnas» #1564); #1124, #1317, #1407 y #1258 cerrados | (d) lo visual sigue en E36 (#1724), no en E26 | sin issue abierto |
| **E27** Auditoría de pantallas | **100 % de lo activo (hecho + diferido)** | La auditoría vive en Obsidian: no pude verificar los 7 lotes L1 a L7 en el repo. El tablero (#1730) y `.github/epic-board.json` los dan por hechos | (b) L8 y L9 y AD-14 a AD-16, con billing apagado: #1603 | sin issue abierto; diferidos en #1603 |
| **E23** Certificado de alumno regular | **100 % hecho** | #1523 cerrado el 2-dic; #1075 (excepción por reclamo ante organismo) cerrado; `graduation/certificate/regular/`: `OrganismKind.java`, `CertificateExceptionApproval.java`, `RequestCertificateExceptionRequest.java`, `RegularStandingGate.java` | (d) el pedido de «cerrar #1523» ya estaba hecho. «Decidir excepción por organismo»: está implementada (#1075); **no hay ninguna decisión pendiente registrada** en `decisions.md`. Si el dueño se refiere a otra cosa, hay que aclararlo | #1523 y #1075 ya cerrados |
| **E3** Paneles operativos de staff | **100 % hecho + diferido** | DC-37 (8-dic) la cierra con diferidos; #1906; `epic-board.json` | (b) Fase 6, correcciones de UI de facturación, hasta encender billing: #1603 | sin issue abierto; diferido en #1603 |
| **E24** Resiliencia, errores y seguridad | **100 % de lo activo (hecho + diferido)** | 26 PRs con «E24» en el título (#1352 Sentry inerte, #1573 audiencia del JWT, #1577 y #1587 ownership, #1698 y #1700 cobertura `/me/**`); #1126, #1146, #1152 y #1697 cerrados | (b) H13 (refresh token en `localStorage`) y H19 (CSRF) hasta el pentest 24.6b: #1603. (c) pruebas contra staging: no hay un staging, depende del servidor del dueño | sin issue abierto; diferidos en #1603 |
| **E5** Integraciones institucionales | **~87 % (7/8, falta)** | Código de WhatsApp por Brevo mergeado: #1774 (cliente), #1785 (estados de entrega), #1849 (pantalla del Director); E5-A (#1610, #1617) cerrado | (c) verificación real contra Brevo y estimación de costo: faltan plan de Brevo con WhatsApp, precio por mensaje y número de WhatsApp Business verificado con Meta (lo dice #995). Ninguno es código | **#995 queda abierto** |
| **E19** Venta multi-instituto | **~90 % (11/11 paquetes, falta)** | #1780 (versión desplegada y alta de instituto), #2000, #2001, #2040, #2042; #1606 y #1173 cerrados | (a) #2066: los avisos de facturación se resuelven por rol y no por la grilla de permisos (`NotificationTopic.java:9-11`, `notificationDestination.js:112-123`). (c) E19-10 (S1 a S8) espera instituto y contador | **#2066 abierto**; **abrí «E19: qué falta para el 100 %»** (ver abajo) |
| **E17** Observabilidad | **50 % (3/6, falta sin identificar)** | Existe el stack: `deploy/monitoring/{prometheus,alertmanager,grafana}`, `deploy/glitchtip/`, `docs/deploy/glitchtip.md`, SDK `frontend/src/lib/monitoring/` | DC-37 la cerró «con diferidos» pero **los 3 paquetes que faltan no están identificados en el repo ni en #1603**: no pude verificarlos. (c) GlitchTip en el servidor: #1462. Propuesta: absorber el resto en E59 (#2444, métricas y alertas de jobs) | **no se cierra**; #1462 abierto |
| **E52** Buscador global de personas | **100 % hecho (con una pregunta al dueño)** | Ver auditoría abajo | (c) pregunta sobre el Preceptor (decisión del dueño, issue aparte) | **#1966 cerrado** |

Resumen: se cierran **#2360 (E21)** y **#1966 (E52)**. No hay issue de seguimiento abierto que cerrar para
E2, E22, E26, E27, E23, E3 y E24 (sus issues ya estaban cerrados o la épica vive solo en Obsidian y en
`epic-board.json`). Quedan abiertas con razón E5 (#995), E17 (#1462) y E19 (#2066).

## Auditoría de E52 (#1966)

Alcance de #1966: A (caja de búsqueda de alumnos en la barra), B (contexto: carreras y estado), C (postulantes
y personal por tipo y por permiso).

| Punto | Resultado | Evidencia |
|---|---|---|
| Caja en barra de escritorio y móvil | Hecho | `frontend/src/components/TopNav.jsx:141`, `TopHeader.jsx:36` (`iconOnly`); `features/people-search/` |
| Endpoint con permiso | Hecho | `PeopleSearchController.java`: `GET /people/search` con `@PreAuthorize` por `identity.read_students`, `enrollment.read_prospects` o `identity.read_staff` |
| Grupos solo si hay permiso sobre cada tipo | Hecho | `PeopleSearchPermissions.java`, `PeopleSearchReader.java:47-49`; test `groupsWithoutPermissionAreOmittedAndHiddenMatchesAreNotReported` |
| El **Alumno** no la ve | Hecho | `authorization-matrix.csv:781` `/people/search` ALUMNO=DENY; `:782` `/me/people-search-access` devuelve todo en `false`; tests `searchWithoutReadPermissionIsForbidden`, `accessIsGrantedToPreceptorAndDeniedToTeacherAndStudent`, `doesNotRenderTheBoxWithoutAnyReadPermission` |
| El **Docente** no la ve | Hecho | misma matriz (DOCENTE=DENY) y mismos tests |
| El **Preceptor** no la ve | **No coincide con el pedido** | La matriz le da ALLOW (`:781`) y el test `accessIsGrantedToPreceptorAndDeniedToTeacherAndStudent` lo exige. #1966 pide al Preceptor como primer usuario («quiero escribir un apellido y abrir la ficha en el mostrador»). Lo dejé como está y lo pregunté (abajo) |
| Acentos, orden de palabras, DNI, mínimo 2 caracteres, tope de 8 | Hecho | `PeopleSearchControllerTest`: `searchIgnoresAccentsAndRequiresEveryWordInAnyOrder`, `searchFindsByDni`, `queryShorterThanTwoCharactersReturnsNoItems`, `resultsCapAtEightButReportTheTotal` |
| Contexto (B) y baja sin exponer el motivo | Hecho | `studentShowsEachEnrollmentWithItsStatus…`, `withdrawnStudentIsMarkedAndTheReasonIsNotExposed` |
| Personal y persona alumno+personal (C) | Hecho | `administrativeFindsStaffByNameAndSeesTheirRole`, `personWhoIsStudentAndStaffAppearsInEachGroupSeparately` |
| Ficha sin DNI en la URL, teclado, error con reintento | Hecho | `PeopleSearch.test.jsx` (`opensTheFichaByIdWithoutPuttingTheDniInTheUrl`, `opensWithTheKeyboardShortcut`, `showsTheErrorWithRetry…`) |
| Contrato y matriz | Hecho | `contracts/openapi.json`, `PermissionGateCoverageTest`, `MeEndpointsIsolationTest` |

No verificado: que los tests hoy pasen (no los ejecuté) y el comportamiento real en pantalla.

**Pregunta al dueño (abierta en un issue aparte).**
Contexto: el pedido de esta tarea decía que el Preceptor no debía ver el buscador; el código y #1966 se lo dan.
Pregunta: ¿el Preceptor ve el buscador global de personas?
Opciones: (1) sí, como está hoy (sin cambio); (2) no: se le quita `identity.read_students` solo para esta búsqueda o se agrega un permiso propio, y se cambian la matriz y el test.
Recomiendo (1), porque #1966 lo nombra como primer usuario y `V332__permission_identity.sql` ya le da `identity.read_students` para el padrón.
Mientras tanto: queda como está, que es lo reversible.

## Paquetes lanzables (faltante tipo a)

| Paquete | Qué | Archivos | Tamaño | Dependencias |
|---|---|---|---|---|
| **E19-N1** (#2066) | Avisos de facturación por permiso de la grilla y por solicitante, y destino del clic con `isScreenGranted` | `notification/domain/NotificationTopic.java`, `PersonRecipientFinder`, `notification/specialist/BillingOperationNotificationListener.java:61-75`, `frontend/src/features/notifications/lib/notificationDestination.js:112-123`, tests | M | Billing está congelado (DC-01); DC-42 deja pasar lo de seguridad y permisos, así que entra, pero conviene confirmarlo antes de lanzar |
| **E17-ID** | Identificar los 3 paquetes faltantes de E17 o absorberlos en E59 (#2444) | solo docs e issue | S | Los 3 no figuran en el repo: hace falta el índice de la épica en Obsidian (coordinador) |

No hay paquetes (a) para E5, E24, E22, E26, E23, E3, E2, E21 ni E52.

## Lo que no pude verificar

- Que los tests de las épicas pasen hoy (no se ejecutó la suite; esto es documentación).
- Los lotes L1 a L7 de E27 y el detalle de los 3 paquetes sin hacer de E17: viven en Obsidian.
- E2: verifiqué que existen los archivos y las specs cerradas, no cada criterio de aceptación.
- Qué es exactamente la «excepción por organismo» pendiente de E23 si no es #1075.
- El estado de #2204 (recaptura visual de E21).
