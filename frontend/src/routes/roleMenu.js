import { Inbox, Target, DoorOpen, Siren, UsersRound, Calculator, UserRoundCheck, PenLine, Megaphone, History, BadgeDollarSign, BellRing, BookMarked, BookOpen, CalendarCheck, CalendarClock, CalendarDays, CalendarRange, CheckCircle2, ClipboardCheck, ClipboardList, CreditCard, FileCheck2, FileChartColumn, FileSignature, FileText, GraduationCap, Home, LayoutGrid, Receipt, ShieldAlert, ShieldCheck, Tag, UserCog, UserPlus, Users, BarChart2, Puzzle, SlidersHorizontal, Wallet, ScrollText, Upload, ListOrdered, LogOut, DatabaseBackup, KeyRound, Award, FileKey, MailPlus, MessageCircle, TriangleAlert, Contact, ListChecks, HandCoins, MessageSquareText, Building2, Newspaper, Clock, CircleDollarSign, Percent } from 'lucide-react';
import { appPath, isCustomStaffRoleBase, isStaffRoleBase, rolePrefix } from '@/lib/appPaths';
import { STAFF_ROUTE_PATHS, roleRoutesFor } from '@/routes/featureRoutes';

const inicio = { slug: 'inicio', label: 'Inicio', icon: Home };
const alumnos = { slug: 'alumnos', label: 'Alumnos', icon: Users };
const personal = { slug: 'personal', label: 'Personal', icon: UserCog };
const solicitudes = { slug: 'solicitudes-de-asistencia', label: 'Solicitudes de asistencia', icon: CalendarCheck };
const cohortRetention = { slug: 'analitica/retencion-por-cohorte', label: 'Retención por cohorte', icon: UsersRound };
const combinedRisk = { slug: 'analitica/riesgo-combinado', label: 'Riesgo combinado', icon: Siren };
const atRiskAttendance = { slug: 'asistencia/en-riesgo', label: 'Alumnos en riesgo', icon: TriangleAlert };
const calendar = { slug: 'calendario', label: 'Calendario', icon: CalendarDays };
const aulas = { slug: 'aulas', label: 'Aulas', icon: DoorOpen };
const periodos = { slug: 'periodos', label: 'Períodos', icon: CalendarRange };
const holidays = { slug: 'feriados', label: 'Feriados', icon: CalendarDays };
const academicManagement = { slug: 'gestion-academica', label: 'Carreras y materias', icon: BookOpen, menuPermission: 'menu.show_academic_management' };
const billingItems = [
  { slug: 'facturacion', label: 'Estados de cuenta', icon: Receipt },
  { slug: 'descuentos', label: 'Descuentos', icon: Tag },
  { slug: 'precios', label: 'Precios', icon: BadgeDollarSign },
  { slug: 'recordatorios-de-pago', label: 'Recordatorios de pago', icon: BellRing },
  { slug: 'corridas-de-facturacion', label: 'Corridas de facturación', icon: Receipt, hidden: true },
  { slug: 'emision-mensual', label: 'Emisión mensual', icon: CalendarClock },
];
const [invoicing, discounts, prices, reminders, runs, monthlyRun] = billingItems;
const feedbackInbox = { slug: 'feedback', label: 'Feedback', icon: Inbox };
const debtBlock = { slug: 'bloqueo-por-deuda', label: 'Bloqueo por deuda', icon: ShieldAlert };
const feeSimulator = { slug: 'simulador-de-cuota', label: 'Simulador de cuota', icon: Calculator };
const paymentMethods = { slug: 'medios-de-pago', label: 'Medios de pago', icon: Wallet };
const annualTerms = { slug: 'terminos-del-pago-anual', label: 'Términos del pago anual', icon: ScrollText };
const financial = { slug: 'financiero', label: 'Balance financiero', icon: BarChart2 };
const certificates = { slug: 'constancias', label: 'Constancias', icon: FileText };
const debtExceptionCertificates = { slug: 'constancias-por-excepcion', label: 'Constancia por excepción de deuda', icon: FileKey, menuPermission: 'menu.show_debt_exception_certificates' };
const enrollmentApplications = { slug: 'solicitudes-de-ingreso', label: 'Solicitudes de ingreso', icon: UserPlus, menuPermission: 'menu.show_enrollment_applications' };
const shifts = { slug: 'turnos', label: 'Turnos de cursada', icon: Clock };
const informativeSessionsManagement = { slug: 'reuniones-informativas', label: 'Reuniones informativas', icon: CalendarClock };
const crmSummary = { slug: 'crm/resumen', label: 'Resumen', icon: BarChart2 };
const crmBoard = { slug: 'crm/tablero', label: 'Tablero', icon: LayoutGrid };
const crmProspects = { slug: 'crm/interesados', label: 'Interesados', icon: Contact };
const crmMyTasks = { slug: 'crm/mis-tareas', label: 'Mis tareas', icon: ListChecks };
const crmContacts = { slug: 'crm/contactos', label: 'Contactos', icon: MessageSquareText };
const crmOffers = { slug: 'crm/ofertas', label: 'Ofertas', icon: Percent };
const crmCampaigns = { slug: 'crm/campanias', label: 'Campañas', icon: Target };
const crmBudget = { slug: 'crm/presupuesto', label: 'Presupuesto de descuentos', icon: HandCoins };
const crmCollection = { slug: 'crm/cobranza', label: 'Cobranza', icon: CircleDollarSign };
const waitlists = { slug: 'inscripciones/listas-de-espera', label: 'Listas de espera', icon: ListOrdered };
const courseWithdrawals = { slug: 'inscripciones/bajas-de-curso', label: 'Bajas de curso', icon: LogOut };
const graduationVerification = { slug: 'egresos-por-verificar', label: 'Egresos por verificar', icon: ShieldCheck, menuPermission: 'menu.show_graduation_verification' };
const graduationCertificates = { slug: 'egresos', label: 'Egresos', icon: GraduationCap };
const certificateTemplate = { slug: 'plantilla-de-certificados', label: 'Plantilla de certificados', icon: FileSignature };
const graduationSignatories = { slug: 'firmantes', label: 'Firmantes', icon: PenLine };
const reports = { slug: 'reportes', label: 'Reportes', icon: FileChartColumn };
const academicOffering = { slug: 'oferta-academica', label: 'Ciclos y comisiones', icon: BookMarked, menuPermission: 'menu.show_course_offering' };
const closures = { slug: 'cierres-de-comision', label: 'Cierres de comisión', icon: FileSignature };
const examBoards = { slug: 'mesas-de-examen', label: 'Mesas de examen (finales)', icon: FileCheck2 };
const approvalRules = { slug: 'reglas-de-aprobacion', label: 'Reglas de aprobación', icon: ListChecks, menuPermission: 'menu.show_approval_rules' };
const preceptorCoverage = { slug: 'preceptores', label: 'Cobertura de preceptores', icon: UserRoundCheck, menuPermission: 'menu.show_preceptor_coverage' };
const broadcasts = { slug: 'comunicaciones', label: 'Comunicaciones', icon: Megaphone };
const invitations = { slug: 'invitaciones', label: 'Invitaciones para activar la cuenta', icon: MailPlus };
const audit = { slug: 'auditoria', label: 'Auditoría', icon: History };
const permissions = { slug: 'permisos', label: 'Roles y permisos', icon: KeyRound };
const backups = { slug: 'backups', label: 'Backups', icon: DatabaseBackup };
const news = { slug: 'gestion-de-novedades', label: 'Novedades para alumnos', icon: Newspaper };
const approvals = { slug: 'aprobaciones', label: 'Aprobaciones', icon: CheckCircle2 };

const STAFF_MENU = [
  inicio,
  calendar,
  { slug: 'mis-comisiones', label: 'Mis comisiones', icon: ClipboardList, menuPermission: 'menu.show_my_sections' },
  { slug: 'tomar-asistencia', label: 'Tomar asistencia', icon: CalendarCheck, menuPermission: 'menu.show_take_attendance' },
  alumnos,
  personal,
  enrollmentApplications,
  waitlists,
  courseWithdrawals,
  crmSummary,
  crmBoard,
  crmProspects,
  crmMyTasks,
  crmContacts,
  crmOffers,
  crmCampaigns,
  crmBudget,
  crmCollection,
  informativeSessionsManagement,
  academicOffering,
  examBoards,
  closures,
  invoicing,
  feeSimulator,
  discounts,
  prices,
  reminders,
  paymentMethods,
  debtBlock,
  annualTerms,
  runs,
  monthlyRun,
  approvals,
  graduationVerification,
  graduationCertificates,
  certificateTemplate,
  graduationSignatories,
  financial,
  certificates,
  debtExceptionCertificates,
  reports,
  solicitudes,
  atRiskAttendance,
  cohortRetention,
  combinedRisk,
  academicManagement,
  { slug: 'esquemas-evaluacion', label: 'Esquemas de evaluación', icon: ClipboardCheck, menuPermission: 'menu.show_evaluation_schemes' },
  preceptorCoverage,
  { slug: 'ajustes-del-instituto', label: 'Ajustes del instituto', icon: SlidersHorizontal, menuPermission: 'menu.show_institute_settings' },
  { slug: 'configuracion-de-asistencia', label: 'Configuración de asistencia', icon: ListChecks },
  { slug: 'whatsapp', label: 'WhatsApp', icon: MessageCircle },
  aulas,
  periodos,
  holidays,
  shifts,
  broadcasts,
  invitations,
  news,
  { slug: 'importacion-inicial', label: 'Importar alumnos', icon: Upload },
  audit,
  approvalRules,
  permissions,
  backups,
];

const STUDENT_MENU = [
  inicio,
  calendar,
  { slug: 'mis-cursos', label: 'Mis comisiones y notas', icon: BookOpen },
  { slug: 'mis-carreras', label: 'Mis carreras y notas', icon: GraduationCap },
  { to: '/alumno/mis-carreras?tab=mesas-de-examen', label: 'Mesas de examen (finales)', icon: FileCheck2 },
  { slug: 'mis-certificados', label: 'Mis certificados', icon: Award },
  { slug: 'pagos', label: 'Pagos', icon: CreditCard },
  { to: '/catalogo', label: 'Carreras y cursos disponibles', icon: LayoutGrid },
  { slug: 'reuniones-informativas', label: 'Reuniones informativas', icon: Megaphone },
];

const PLATFORM_MENU = [{ ...inicio, hidden: true }, { slug: 'institutos', label: 'Institutos', icon: Building2 }, { slug: 'modulos', label: 'Módulos', icon: Puzzle }, feedbackInbox, { slug: 'primer-director', label: 'Primer director', icon: UserPlus, hidden: true }, audit, backups];

const OWN_MENUS = { alumno: STUDENT_MENU, platform_admin: PLATFORM_MENU };

function entriesFor(role) {
  if (OWN_MENUS[role]) return OWN_MENUS[role];
  const mounted = new Set(isCustomStaffRoleBase(role) ? STAFF_ROUTE_PATHS : roleRoutesFor(role).map((route) => route.path));
  return STAFF_MENU.filter((entry) => mounted.has(entry.slug));
}

export function pagesFor(role) {
  return entriesFor(role).filter((entry) => entry.slug).map((entry) => entry.slug);
}

export function menuItemsFor(role) {
  return toMenuItems(role, entriesFor(role));
}

export function grantableMenuItemsFor(role) {
  return toMenuItems(role, isStaffRoleBase(role) ? STAFF_MENU : entriesFor(role));
}

function toMenuItems(role, entries) {
  return entries
    .filter((entry) => !entry.hidden)
    .map(({ slug, to, label, icon, menuPermission }) => ({ to: to ?? appPath(role, slug), label, icon, ...(menuPermission && { menuPermission }) }));
}

const SECTION_LABELS_MIN_ITEMS = 5;

const administrativeBillingSections = [
  { id: 'collection', label: 'Cobrar', slugs: ['facturacion', 'emision-mensual', 'recordatorios-de-pago', 'medios-de-pago'] },
  { id: 'pricing', label: 'Precios y descuentos', slugs: ['simulador-de-cuota', 'precios', 'descuentos'] },
  { id: 'balance', label: 'Balance', slugs: ['financiero'] },
];

const administrativeCourseworkSections = [
  { id: 'attendance', label: 'Asistencia', slugs: ['solicitudes-de-asistencia', 'asistencia/en-riesgo'] },
  { id: 'exams', label: 'Exámenes y cierres', slugs: ['mesas-de-examen', 'cierres-de-comision'] },
  { id: 'follow-up', label: 'Seguimiento', slugs: ['reportes', 'analitica/retencion-por-cohorte'] },
];

const administrativeIntakeSections = [
  { id: 'requests', label: 'Solicitudes y espera', slugs: ['solicitudes-de-ingreso', 'inscripciones/listas-de-espera', 'inscripciones/bajas-de-curso'] },
  { id: 'crm', label: 'Interesados (CRM)', slugs: ['crm/mis-tareas', 'crm/interesados', 'crm/resumen', 'crm/tablero', 'crm/contactos', 'crm/ofertas', 'crm/campanias', 'crm/presupuesto', 'crm/cobranza'] },
];

const administrativeOfferingSections = [
  { id: 'curriculum', label: 'Qué se dicta', slugs: ['gestion-academica', 'aulas'] },
  { id: 'calendar', label: 'Calendario', slugs: ['periodos', 'feriados', 'calendario'] },
];

const subdirectorOfferingSections = [
  { id: 'curriculum', label: 'Qué se dicta', slugs: ['gestion-academica', 'aulas', 'reglas-de-aprobacion'] },
  administrativeOfferingSections[1],
];

const administrativeGraduationSections = [
  { id: 'certificates', label: 'Constancias', slugs: ['constancias', 'constancias-por-excepcion'] },
  { id: 'graduations', label: 'Egresos', slugs: ['egresos-por-verificar', 'egresos', 'plantilla-de-certificados', 'firmantes'] },
];

const MENU_GROUPS = {
  preceptor: [
    { id: 'main', label: null, slugs: ['inicio'] },
    { id: 'people', label: 'Personas', slugs: ['alumnos'] },
    {
      id: 'intake',
      label: 'Ingreso',
      sections: [
        { id: 'requests', label: 'Solicitudes y espera', slugs: ['solicitudes-de-ingreso', 'inscripciones/listas-de-espera', 'inscripciones/bajas-de-curso', 'reuniones-informativas'] },
        { id: 'crm', label: 'Interesados (CRM)', slugs: ['crm/mis-tareas', 'crm/interesados', 'crm/resumen', 'crm/tablero', 'crm/contactos', 'crm/ofertas', 'crm/campanias', 'crm/presupuesto', 'crm/cobranza'] },
      ],
    },
    {
      id: 'coursework',
      label: 'Cursada',
      sections: [
        { id: 'attendance', label: 'Asistencia', slugs: ['solicitudes-de-asistencia', 'asistencia/en-riesgo'] },
        { id: 'exams', label: 'Exámenes y cierres', slugs: ['mesas-de-examen'] },
      ],
    },
    {
      id: 'offering',
      label: 'Oferta y calendario',
      sections: [
        { id: 'curriculum', label: 'Qué se dicta', slugs: ['oferta-academica', 'aulas'] },
        { id: 'calendar', label: 'Calendario', slugs: ['periodos', 'calendario'] },
      ],
    },
  ],
  administrativo: [
    { id: 'main', label: null, slugs: ['inicio'] },
    {
      id: 'people',
      label: 'Personas',
      sections: [
        { id: 'roster', label: 'Padrón', slugs: ['alumnos', 'invitaciones'] },
        { id: 'team', label: 'Equipo', slugs: ['personal', 'preceptores'] },
        { id: 'communication', label: 'Comunicación', slugs: ['comunicaciones', 'gestion-de-novedades'] },
      ],
    },
    { id: 'intake', label: 'Ingreso', sections: administrativeIntakeSections },
    { id: 'coursework', label: 'Cursada', sections: administrativeCourseworkSections },
    { id: 'billing', label: 'Cobranza', sections: administrativeBillingSections },
    { id: 'offering', label: 'Oferta y calendario', sections: administrativeOfferingSections },
    { id: 'graduation', label: 'Títulos', sections: administrativeGraduationSections },
    { id: 'approvals', label: null, slugs: ['aprobaciones'] },
  ],
  subdirector: [
    { id: 'main', label: null, slugs: ['inicio'] },
    {
      id: 'people',
      label: 'Personas',
      sections: [
        { id: 'roster', label: 'Padrón', slugs: ['alumnos', 'invitaciones'] },
        { id: 'team', label: 'Equipo', slugs: ['personal'] },
        { id: 'communication', label: 'Comunicación', slugs: ['comunicaciones', 'gestion-de-novedades'] },
      ],
    },
    { id: 'intake', label: 'Ingreso', sections: administrativeIntakeSections },
    {
      id: 'coursework',
      label: 'Cursada',
      sections: [
        ...administrativeCourseworkSections.slice(0, 2),
        { id: 'follow-up', label: 'Seguimiento', slugs: ['reportes', 'analitica/retencion-por-cohorte', 'analitica/riesgo-combinado'] },
      ],
    },
    { id: 'billing', label: 'Cobranza', sections: administrativeBillingSections },
    { id: 'offering', label: 'Oferta y calendario', sections: subdirectorOfferingSections },
    {
      id: 'graduation',
      label: 'Títulos',
      sections: [
        { id: 'certificates', label: 'Constancias', slugs: ['constancias'] },
        administrativeGraduationSections[1],
      ],
    },
    { id: 'approvals', label: null, slugs: ['aprobaciones'] },
    { id: 'institute', label: 'Instituto', slugs: ['permisos'] },
  ],
  alumno: [
    { id: 'main', label: null, slugs: ['inicio'] },
    { id: 'studies', label: 'Mis estudios', slugs: ['calendario', 'mis-cursos', 'mis-carreras', 'mis-carreras?tab=mesas-de-examen', 'mis-certificados'] },
    { id: 'payments', label: null, slugs: ['pagos'] },
    { id: 'catalog', label: null, slugs: ['catalogo'], panel: 'catalog' },
    { id: 'informative-sessions', label: null, slugs: ['reuniones-informativas'] },
  ],
  director: [
    { id: 'main', label: null, slugs: ['inicio'] },
    {
      id: 'people',
      label: 'Personas',
      sections: [
        { id: 'roster', label: 'Padrón', slugs: ['alumnos', 'invitaciones', 'importacion-inicial'] },
        { id: 'team', label: 'Equipo', slugs: ['personal', 'preceptores'] },
        { id: 'communication', label: 'Comunicación', slugs: ['comunicaciones', 'gestion-de-novedades'] },
      ],
    },
    {
      id: 'intake',
      label: 'Ingreso',
      sections: [
        { id: 'requests', label: 'Solicitudes y espera', slugs: ['inscripciones/listas-de-espera', 'inscripciones/bajas-de-curso', 'reuniones-informativas'] },
        { id: 'crm', label: 'Interesados (CRM)', slugs: ['crm/mis-tareas', 'crm/interesados', 'crm/resumen', 'crm/tablero', 'crm/contactos', 'crm/ofertas', 'crm/campanias', 'crm/presupuesto', 'crm/cobranza'] },
      ],
    },
    {
      id: 'coursework',
      label: 'Cursada',
      sections: [
        { id: 'attendance', label: 'Asistencia', slugs: ['solicitudes-de-asistencia', 'asistencia/en-riesgo'] },
        { id: 'exams', label: 'Exámenes y cierres', slugs: ['mesas-de-examen', 'cierres-de-comision'] },
        { id: 'follow-up', label: 'Seguimiento', slugs: ['analitica/retencion-por-cohorte', 'analitica/riesgo-combinado', 'reportes'] },
      ],
    },
    {
      id: 'billing',
      label: 'Cobranza',
      sections: [
        { id: 'collection', label: 'Cobrar', slugs: ['facturacion', 'emision-mensual', 'recordatorios-de-pago', 'bloqueo-por-deuda', 'medios-de-pago'] },
        { id: 'pricing', label: 'Precios y descuentos', slugs: ['simulador-de-cuota', 'precios', 'descuentos', 'terminos-del-pago-anual'] },
        { id: 'balance', label: 'Balance', slugs: ['financiero'] },
      ],
    },
    {
      id: 'offering',
      label: 'Oferta y calendario',
      sections: [
        { id: 'curriculum', label: 'Qué se dicta', slugs: ['oferta-academica', 'gestion-academica', 'aulas', 'esquemas-evaluacion', 'reglas-de-aprobacion'] },
        { id: 'calendar', label: 'Calendario', slugs: ['periodos', 'feriados', 'turnos', 'calendario'] },
      ],
    },
    {
      id: 'graduation',
      label: 'Títulos',
      sections: [
        { id: 'certificates', label: 'Constancias', slugs: ['constancias', 'constancias-por-excepcion'] },
        { id: 'graduations', label: 'Egresos', slugs: ['egresos', 'plantilla-de-certificados', 'firmantes'] },
      ],
    },
    {
      id: 'institute',
      label: 'Instituto',
      sections: [
        { id: 'settings', label: 'Ajustes', slugs: ['ajustes-del-instituto', 'whatsapp', 'configuracion-de-asistencia', 'permisos'] },
        { id: 'security', label: 'Seguridad y datos', slugs: ['backups', 'auditoria'] },
      ],
    },
    { id: 'approvals', label: null, slugs: ['aprobaciones'] },
  ],
};

function groupDefinitionsFor(role) {
  return MENU_GROUPS[isCustomStaffRoleBase(role) ? 'director' : role];
}

export function menuGroupSlugs(role) {
  return (groupDefinitionsFor(role) ?? []).flatMap((group) => group.sections?.flatMap((section) => section.slugs) ?? group.slugs);
}

const slugsOfGroup = (group) => group.sections?.flatMap((section) => section.slugs) ?? group.slugs;

const TEACHING_PLACEMENT = { group: { id: 'coursework', label: 'Cursada' }, section: { id: 'teaching', label: 'Dictado' } };

function placementOf(slug) {
  const group = [...MENU_GROUPS.director, ...MENU_GROUPS.administrativo].find((candidate) => slugsOfGroup(candidate).includes(slug));
  return group ? { group, section: group.sections?.find((candidate) => candidate.slugs.includes(slug)) } : TEACHING_PLACEMENT;
}

function withSlugInSection(sections, section, slug) {
  if (!sections.some((candidate) => candidate.id === section.id)) return [...sections, { ...section, slugs: [slug] }];
  return sections.map((candidate) => (candidate.id === section.id ? { ...candidate, slugs: [...candidate.slugs, slug] } : candidate));
}

function withForeignSlug(definitions, slug) {
  const { group, section } = placementOf(slug);
  const existing = definitions.find((candidate) => candidate.id === group.id);
  if (!existing) {
    const added = section ? { ...group, sections: [{ ...section, slugs: [slug] }] } : { ...group, slugs: [slug] };
    return [...definitions, added];
  }
  const extended = existing.sections
    ? { ...existing, sections: withSlugInSection(existing.sections, section ?? { id: group.id, label: group.label }, slug) }
    : { ...existing, slugs: [...existing.slugs, slug] };
  return definitions.map((candidate) => (candidate === existing ? extended : candidate));
}

function labelOfGroup(group, itemCount) {
  return itemCount === 1 ? null : group.label;
}

function groupWithSections(group, pick) {
  const sections = group.sections
    .map((section) => ({ id: section.id, label: section.label, items: pick(section.slugs) }))
    .filter((section) => section.items.length > 0);
  const items = sections.flatMap((section) => section.items);
  if (items.length < SECTION_LABELS_MIN_ITEMS) return { id: group.id, label: labelOfGroup(group, items.length), items };
  return { id: group.id, label: group.label, sections, items };
}

export function groupMenuItems(role, items) {
  const definitions = groupDefinitionsFor(role);
  if (!definitions) return null;
  const prefix = `${rolePrefix(role)}/`;
  const slugOf = (item) => (item.to.startsWith(prefix) ? item.to.slice(prefix.length) : item.to.replace(/^\//, ''));
  const known = new Set(menuGroupSlugs(role));
  const staffSlugs = new Set(STAFF_MENU.map((entry) => entry.slug));
  const extended = items.map(slugOf).filter((slug) => !known.has(slug) && staffSlugs.has(slug)).reduce(withForeignSlug, definitions);
  extended.flatMap(slugsOfGroup).forEach((slug) => known.add(slug));
  return extended
    .map((group, index) => {
      const pick = (slugs) => slugs.flatMap((slug) => items.filter((item) => slugOf(item) === slug));
      if (group.sections) return groupWithSections(group, pick);
      const unmapped = index === 0 ? items.filter((item) => !known.has(slugOf(item))) : [];
      const groupItems = [...pick(group.slugs), ...unmapped];
      return { id: group.id, label: labelOfGroup(group, groupItems.length), panel: group.panel, items: groupItems };
    })
    .filter((group) => group.items.length > 0);
}

export function pageLabels() {
  return Object.fromEntries(
    [...STAFF_MENU, ...STUDENT_MENU, ...PLATFORM_MENU].filter((entry) => entry.slug).map((entry) => [entry.slug, entry.label]),
  );
}
