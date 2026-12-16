# Lista de verificación por pantalla (patrones transversales)

Origen: revisión pantalla por pantalla con el dueño (16/12). Cada patrón se verifica PRIMERO en cada pantalla (escritorio, móvil, claro, oscuro, PWA). Una decisión sobre un patrón se aplica a todas las pantallas que lo usan.

| # | Patrón | Regla decidida o propuesta | Estado | Pantallas donde se vio el desvío |
|---|---|---|---|---|
| P1 | Fila clickeable | Toda la fila navega y lleva chevron «>» al final | decidido | Mis comisiones, Listas de espera, Oferta académica, Gestión académica |
| P2 | Contenedor de tabla | Tabla = único recuadro, redondeado, padding horizontal 16 px; el buscador va FUERA del recuadro, corto (~1/3 del ancho), arriba a la izquierda | Buscador con fondo blanco (no gris/transparente). | decidido | Mis comisiones, Listas de espera, Oferta académica, Gestión académica, Auditoría |
| P3 | Columnas | Ordenables y filtrables en todas; ícono de orden visible | decidido | Mis comisiones, Pagos, Listas de espera, Oferta, Solicitudes, Corridas, Gestión, Auditoría |
| P4 | Pestañas y segmentado | Primer nivel = cinta subrayada; segundo nivel y filtros de vista = control segmentado RELLENO (con contadores). Nunca dos filas subrayadas | decidido | Mis carreras, Solicitudes, Gestión académica, Oferta académica, Corridas |
| P5 | Filas por página | 10 en escritorio y móvil; 5 para tarjetas altas en móvil | decidido | Pagos, Mis comisiones, Oferta, Corridas, Gestión, Auditoría |
| P6 | Móvil | Tarjetas con campos compactos; controles Ordenar por / filtros DENTRO del cuadro; sin botones a todo el ancho en listas | decidido | Mis comisiones, Solicitudes, Gestión, Auditoría, Oferta |
| P7 | Estado vacío | Ícono lucide en recuadro tintado (sin emoji) y texto; ya en #2133 | en curso | Inicio Alumno (Novedades), Tomar asistencia |
| P8 | Cabecera de página | Rótulo del rol sobre el saludo en el Inicio; título + bajada (subtítulo) en todas las pantallas | decidido | Inicio (todos los roles), Mis comisiones, Tomar asistencia, Oferta, Auditoría |
| P9 | Próximos eventos | Cada evento con recuadro gris completo, chevron, «Ver calendario», ⓘ junto al título | decidido (#2178) | Inicio Alumno, Preceptor, Administrativo |
| P10 | Barra superior | Indicador de campana único (punto o contador), sin «Ctrl K» ni chevron del avatar si el mock no los lleva, selector de tema en móvil, menú por rol sin cortes | parcial | todas |
| P11 | Textos | Todo en castellano, sin códigos técnicos visibles (COLLECTION_REMINDER_PLANNING, EMAIL/INSTITUTIONAL via PROFILE) | decidido | Corridas, Auditoría |
| P12 | Tarjetas de resumen | Estilo de la app (ícono + título); sin borde rojo; con texto de apoyo y enlace; tarjeta clickeable | decidido | Inicio Preceptor, Administrativo, Director |
| P13 | Botones | CTA principal relleno; acciones por fila alineadas (Aprobar primario, Rechazar secundario); destructivo no repetido en cada fila | decidido | Solicitudes, Gestión, Inicio |
| P14 | Filtros avanzados | Propuesta: buscador corto + filtros por columna; rango de fechas y otros campos en un «Filtros» (popover/Sheet) con selector de fecha del sistema de diseño (no el nativo dd/mm/aaaa) | decidido (16/12) | Auditoría |
| P15 | Bloques faltantes | DECIDIDO 16/12: entran ahora «Mesas que necesitan atención» (Inicio Preceptor) y «Facturación del mes» + «Alumnos con cuota vencida» (Inicio Administrativo, solo con facturación activa); verificar endpoint y, si falta backend, rebanada propia. Se QUITA «Próximos eventos» de Gestión académica. Menú del Director = el de la app, agrupado (#2200) | decidido | #2190, #2196, #2195, #2200 |
| P16 | Migas | Según D-T02: sin miga única por ahora | decidido | Listas de espera |
| P17 | Ruido de captura | Seed distinto, skeleton, «Estados de demo», aviso de términos: no son desvíos | - | todas |
| P18 | Montos | Sin decimales si son ,00; coma y centavos solo si existen; formateador Money compartido | decidido (16/12) | #2197 |
| P19 | Barra superior móvil | Izquierda: hamburguesa + logo AB (sin título de página); derecha: selector de tema, campana, avatar (avatar siempre último). También en la PWA | decidido (16/12) | todas, #2197 |
| P20 | Vistas del calendario | Mes / Semana / Agenda como segmentado relleno; en móvil abre en Semana; filtros con chips por tipo de evento; botón principal «Agregar a mi calendario» relleno | decidido (16/12) | Calendario, #2201 |
| P21 | Inicio del Docente | DECIDIDO 16/12: Calendario del Docente entra como rebanada propia (verificar /me/calendar con eventos del Docente, reutilizar la pantalla del Alumno); 3 tarjetas (Evaluaciones sin enviar, Notas sin publicar, Asistencia de hoy solo si hay clase hoy, si no «Al día»); eyebrow de rol sobre el saludo; tarjetas sin borde rojo, con texto de apoyo y enlace | decidido (16/12) | Inicio Docente, #2205 |
| P22 | Mesas de examen (Docente, Preceptor, Director) | DECIDIDO 16/12: lista + detalle como el lienzo: tabla con columnas ordenables/filtrables, fila clickeable con «>», segmentado relleno Todas/Agendadas/Cerradas/Canceladas con contadores, buscador corto afuera, 10 por página, móvil con tarjetas y «Ordenar y filtrar»; título «Mesas de examen» (plural) con bajada. Filtros de estado como botones rellenos alineados a la IZQUIERDA (no pestañas a la derecha); buscador con fondo blanco. Pantalla compartida: se alinean los tres roles juntos | decidido (16/12) | #2206b |
| P23 | Aprobaciones (Director) | DECIDIDO 16/12: bandeja única con cinta subrayada por tipo y contador (Egresos, Excepciones, Excepciones por reclamo, Config. de evaluación, Ciclos de oferta, Materias, Notas por publicar, Facturación), segmentado relleno Pendientes/Historial, buscador corto, tabla ordenable/filtrable con Aprobar y Rechazar en la fila; reemplaza el tablero de tarjetas y bloques apilados. Barra superior: atajo de bandeja con contador de pendientes (también móvil) | decidido (16/12) | Aprobaciones |

Orden de revisión por pantalla: 1) estructura y bloques, 2) P2/P3/P4/P1 (tabla y navegación), 3) botones y filtros, 4) textos, 5) cabecera y barra superior, 6) móvil/PWA, 7) datos.
