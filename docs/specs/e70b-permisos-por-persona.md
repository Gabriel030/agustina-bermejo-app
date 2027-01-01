# E70-B · Permisos extendidos por persona: estado y enmienda del 1-ene-2027

La spec base es el texto del issue #2933, aprobada el 24-dic-2026 junto con el mockup M4 y registrada como DC-210 a DC-212. **El 1-ene-2027 el dueño reemplazó M4** por el mockup https://claude.ai/artifact/YXE8yKBhTXLxjwmdzWaUay, con las decisiones comentadas en #2933: donde se diga M4, rige el nuevo. Este documento no la repite: dice qué está hecho, qué cambió en `develop` desde entonces y qué hay que decidir antes de seguir. Verificado contra `origin/develop` `f72ea286c`.

## 1. Estado

| Rebanada | Estado | Evidencia |
|---|---|---|
| R22 modelo expand | Hecha | #2962 |
| R23 evaluación, caché, `/me/permissions`, destinatarios | Hecha | #2995 |
| R24 API para ampliar, reducir, revocar, restaurar y vencer | Falta | No hay controller ni casos de uso de permisos por persona |
| R25 pestaña «Permisos» en la persona (mockup del 1-ene-2027) | Falta | No existe en el front |
| R26 coherencia con la grilla de roles | Falta, depende además de E70 R21 | |

## 2. Qué cambió desde la aprobación

| # | Cambio | Efecto en la spec base |
|---|---|---|
| C1 | E70 R18a: la sesión autoriza solo con el rol activo | La fórmula de 3.2 ya no une roles. El párrafo «hasta que E70 R18…» y el criterio 5 de R23 quedan sin efecto |
| C2 | E70 R18b: una persona puede tener varios roles de personal | El selector de rol de la pestaña se llama «Permisos como» |
| C3 | DC-225: el Director asigna Docente y Preceptor | El tope «gestionar el rol destino» de 3.5 alcanza a los cuatro roles de personal |
| C4 | E70 R17 (V777): once ítems del menú exigen además un permiso `menu.show_*` | Ampliar el permiso de una pantalla no alcanza para verla en el menú |
| C5 | Las rutas del front se siguen montando por rol (`AppRouter.jsx`, `roleRoutesFor`) | Ampliar un permiso cuya pantalla no está en las rutas del rol habilita la API pero no abre la pantalla |

## 3. Preguntas y recomendaciones

| # | Pregunta | Opciones | Recomendación | Bloquea |
|---|---|---|---|---|
| P1 | Al ampliar un permiso de una pantalla que el rol no tiene, ¿tiene que aparecer la pantalla? | (a) sí: antes de R25 se montan las rutas de personal por permiso y no por rol, y el permiso de menú se amplía junto con el de la pantalla; (b) solo se pueden ampliar permisos de pantallas que el rol ya tiene montadas; (c) queda como está | (a). Sin eso, ampliar no se nota (C4 y C5), y el mismo cambio lo necesita E70 R21 para los roles nuevos | R25 |
| P2 | Si a la persona se le quita el rol o se le da de baja, ¿qué pasa con sus extensiones de ese rol? | (a) se archivan en la misma transacción, con auditoría; si el rol vuelve, empieza sin extensiones; (b) quedan guardadas y reviven | (a). Evita que un permiso reaparezca sin que nadie lo haya vuelto a decidir | R24 |
| P3 | La spec obliga a poner vencimiento al ampliar un permiso de dinero, pero no fija un máximo. ¿Hay tope? | (a) 12 meses, renovable; (b) sin tope; (c) 90 días | (a). Cubre un ciclo lectivo y obliga a revisarlo una vez por año | R24 |
| P4 | ¿Se empieza R24 ahora? | (a) sí, R24 ahora y R25 después del cambio de P1; (b) recién cuando E70 termine R20 y R21 | (a). R24 es solo API, no depende de las pantallas y sus dependencias (R23 y R5) ya están en `develop` | R24 |

## 4. Respuestas del dueño (1-ene-2027)

| # | Respuesta | Qué cambia en la spec base |
|---|---|---|
| P1 | (a) Las pantallas se montan por permiso (DC-234) | Rebanada nueva antes de R25: montar las rutas de personal por permiso; ampliar una pantalla amplía también su `menu.show_*` |
| P2 | (a) Se archivan (DC-235) | Criterio nuevo de R24: al quitar un rol o dar de baja, las extensiones vigentes de ese rol se archivan en la misma transacción, con auditoría |
| P3 | Sin máximo, distinto de la recomendación (DC-236) | Se mantiene vencimiento obligatorio para dinero; vale cualquier fecha futura |
| P4 | (a) R24 ahora (DC-237) | Enmienda aprobada |

## 5. Lo que falta de E70 (verificado contra `f72ea286c`)

Hechas: R0 a R5b, R7a, R10 a R15, R16 (direcciones sin prefijo), R17 (menú), R18a, R18b, R22 y R23.

| Rebanada | Qué falta | Evidencia | ¿Decisión pendiente? |
|---|---|---|---|
| R5 (resto) | Segmento de destinatarios con lista fija de roles | `StaffRoleSegmentStrategy.STAFF_ROLES` | No |
| R6 | Docente por rasgo y audiencia de novedades para cualquier rol | 10 `hasRole('DOCENTE')` en tres controllers. Hay trabajo sin commitear en el worktree `e70/r6-docente-capability`; su número V780 está ocupado | No |
| R7b | Endpoints de cobro y otros sin permiso ni `@OpenToAuthenticated`, e informe de propiedad de `/me/**` | Listas de exención en `PermissionGateCoverageTest`; #2951 | No |
| R8 | Destinatarios de avisos por permiso | `NotificationTopic` usa `RoleRecipient`; brecha H2 en `role-readiness-gaps.txt` | No (D6) |
| R9 | Responsables por rasgo `assignable_as_owner` | `ELIGIBLE_ROLES` en `CollectionCaseKeeper` y `ProspectAssigneePolicy` | No |
| R16 (resto) | Rutas montadas por permiso y no por rol | `AppRouter.jsx`; respuesta P1 | No |
| R17 (resto) | Inicio, ayuda y primeros pasos por permiso | `canReadHelp(roleBase)`, `roles:` en `setupSteps.js`; #3198 | No: Inicio único por permisos (DC-238) |
| R19 | Selección de varios roles en alta y cambio de rol | #3139 la dejó en un solo rol | Mockup |
| R20 | Alta, edición y baja de roles | `RoleController` solo tiene `GET`; no existe `identity.manage_roles` | Depende de R6, R8 y R9 |
| R21, R21b | Grilla alimentada por datos, «Nuevo rol», «Restaurar base» | `GRID_ROLES` en `permissionGrid.js` | No |
| R20-bis | Contracción | Un release después de R21 | No |
