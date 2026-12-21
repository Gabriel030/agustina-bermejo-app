import { DoorOpen, Siren, UsersRound, Calculator, UserRoundCheck, PenLine, Megaphone, History, BadgeDollarSign, BellRing, BookMarked, BookOpen, CalendarCheck, CalendarClock, CalendarDays, CalendarRange, CheckCircle2, ClipboardCheck, ClipboardList, CreditCard, FileCheck2, FileChartColumn, FileSignature, FileText, GraduationCap, Home, LayoutGrid, Receipt, ShieldAlert, ShieldCheck, Tag, UserCog, UserPlus, Users, BarChart2, Puzzle, SlidersHorizontal, Wallet, ScrollText, Upload, ListOrdered, DatabaseBackup, KeyRound, Award, FileKey, MailPlus, MessageCircle, TriangleAlert, Contact, ListChecks, HandCoins, MessageSquareText, Building2, Newspaper, Clock, CircleDollarSign } from 'lucide-react';

const inicio = { slug: 'inicio', label: 'Inicio', icon: Home };
const alumnos = { slug: 'alumnos', label: 'Alumnos', icon: Users };
const personal = { slug: 'personal', label: 'Personal', icon: UserCog };
const solicitudes = { slug: 'solicitudes-de-asistencia', label: 'Solicitudes de asistencia', icon: CalendarCheck };
const cohortRetention = { slug: 'analitica/retencion-por-cohorte', label: 'Retención por cohorte', icon: UsersRound };
const combinedRisk = { slug: 'analitica/riesgo-combinado', label: 'Riesgo combinado', icon: Siren };
const atRiskAttendance = { slug: 'asistencia/en-riesgo', label: 'Alumnos en riesgo', icon: TriangleAlert };
const aulas = { slug: 'aulas', label: 'Aulas', icon: DoorOpen };
const periodos = { slug: 'periodos', label: 'Períodos', icon: CalendarRange };
const calendar = { slug: 'calendario', label: 'Calendario', icon: CalendarDays };
const holidays = { slug: 'feriados', label: 'Feriados', icon: CalendarDays };
const academicManagement = { slug: 'gestion-academica', label: 'Gestión académica', icon: BookOpen };
const billingItems = [
  { slug: 'facturacion', label: 'Estados de cuenta', icon: Receipt },
  { slug: 'descuentos', label: 'Descuentos', icon: Tag },
  { slug: 'precios', label: 'Precios', icon: BadgeDollarSign },
  { slug: 'recordatorios-de-pago', label: 'Recordatorios de pago', icon: BellRing },
  { slug: 'corridas-de-facturacion', label: 'Corridas de facturación', icon: Receipt, hidden: true },
  { slug: 'emision-mensual', label: 'Emisión mensual', icon: CalendarClock },
];
const [invoicing, discounts, prices, reminders, runs, monthlyRun] = billingItems;
const debtBlock = { slug: 'bloqueo-por-deuda', label: 'Bloqueo por deuda', icon: ShieldAlert };
const feeSimulator = { slug: 'simulador-de-cuota', label: 'Simulador de cuota', icon: Calculator };
const paymentMethods = { slug: 'medios-de-pago', label: 'Medios de pago', icon: Wallet };
const annualTerms = { slug: 'terminos-del-pago-anual', label: 'Términos del pago anual', icon: ScrollText };
const financial ={ slug: 'financiero', label: 'Financiero', icon: BarChart2 };
const certificates = { slug: 'constancias', label: 'Constancias', icon: FileText };
const debtExceptionCertificates = { slug: 'constancias-por-excepcion', label: 'Emitir por excepción', icon: FileKey };
const enrollmentApplications = { slug: 'solicitudes-de-ingreso', label: 'Solicitudes de ingreso', icon: UserPlus };
const shifts = { slug: 'turnos', label: 'Turnos', icon: Clock };
const informativeSessionsManagement = { slug: 'reuniones-informativas', label: 'Reuniones informativas', icon: CalendarClock };
const crmSummary = { slug: 'crm/resumen', label: 'Resumen', icon: BarChart2 };
const crmBoard = { slug: 'crm/tablero', label: 'Tablero', icon: LayoutGrid };
const crmProspects = { slug: 'crm/interesados', label: 'Interesados', icon: Contact };
const crmMyTasks = { slug: 'crm/mis-tareas', label: 'Mis tareas', icon: ListChecks };
const crmContacts = { slug: 'crm/contactos', label: 'Contactos', icon: MessageSquareText };
const crmBudget = { slug: 'crm/presupuesto', label: 'Presupuesto', icon: HandCoins };
const crmCollection = { slug: 'crm/cobranza', label: 'Cobranza', icon: CircleDollarSign };
const waitlists = { slug: 'inscripciones/listas-de-espera', label: 'Listas de espera', icon: ListOrdered };
const graduationVerification = { slug: 'egresos-por-verificar', label: 'Egresos por verificar', icon: ShieldCheck };
const graduationCertificates = { slug: 'egresos', label: 'Egresos', icon: GraduationCap };
const certificateTemplate = { slug: 'plantilla-de-certificados', label: 'Plantilla de certificados', icon: FileSignature };
const graduationSignatories = { slug: 'firmantes', label: 'Firmantes', icon: PenLine };
const reports = { slug: 'reportes', label: 'Reportes', icon: FileChartColumn };
const academicOffering = { slug: 'oferta-academica', label: 'Oferta académica', icon: BookMarked };
const closures = { slug: 'cierres-de-comision', label: 'Cierres de comisión', icon: FileSignature };
const preceptorCoverage = { slug: 'preceptores', label: 'Preceptores', icon: UserRoundCheck };
const broadcasts = { slug: 'comunicaciones', label: 'Comunicaciones', icon: Megaphone };
const invitations = { slug: 'invitaciones', label: 'Invitaciones', icon: MailPlus };
const audit = { slug: 'auditoria', label: 'Auditoría', icon: History };
const permissions = { slug: 'permisos', label: 'Roles y permisos', icon: KeyRound };
const backups = { slug: 'backups', label: 'Backups', icon: DatabaseBackup };
const news = { slug: 'novedades', label: 'Novedades', icon: Newspaper };
const approvals = { slug: 'aprobaciones', label: 'Aprobaciones', icon: CheckCircle2 };

const administrativeMenu = [
  inicio,
  calendar,
  alumnos,
  personal,
  enrollmentApplications,
  waitlists,
  crmSummary,
  crmBoard,
  crmProspects,
  crmMyTasks,
  crmContacts,
  crmBudget,
  crmCollection,
  { slug: 'mesas-de-examen', label: 'Mesas de examen', icon: FileCheck2 },
  closures,
  invoicing,
  feeSimulator,
  discounts,
  prices,
  reminders,
  paymentMethods,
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
  academicManagement,
  preceptorCoverage,
  aulas,
  periodos,
  holidays,
  broadcasts,
  invitations,
  news,
];

export const ROLE_MENU = {
  alumno: [
    inicio,
    calendar,
    { slug: 'mis-cursos', label: 'Mis cursos', icon: BookOpen },
    { slug: 'mis-carreras', label: 'Mis carreras', icon: GraduationCap },
    { slug: 'mis-certificados', label: 'Mis certificados', icon: Award },
    { slug: 'pagos', label: 'Pagos', icon: CreditCard },
    { to: '/catalogo', label: 'Oferta académica', icon: LayoutGrid },
    { slug: 'reuniones-informativas', label: 'Reuniones informativas', icon: Megaphone },
  ],
  docente: [
    inicio,
    calendar,
    { slug: 'mis-comisiones', label: 'Mis comisiones', icon: ClipboardList },
    { slug: 'tomar-asistencia', label: 'Tomar asistencia', icon: CalendarCheck },
    { slug: 'mesas-de-examen', label: 'Mesas de examen', icon: FileCheck2 },
  ],
  preceptor: [
    inicio,
    calendar,
    alumnos,
    enrollmentApplications,
    waitlists,
    crmSummary,
    crmBoard,
    crmProspects,
    crmMyTasks,
    crmContacts,
    crmBudget,
    informativeSessionsManagement,
    academicOffering,
    { slug: 'mesas-de-examen', label: 'Mesas de examen', icon: FileCheck2 },
    solicitudes,
    atRiskAttendance,
    aulas,
    periodos,
  ],
  administrativo: administrativeMenu,
  subdirector: [
    ...administrativeMenu
      .filter((entry) => entry !== debtExceptionCertificates && entry !== preceptorCoverage)
      .flatMap((entry) => (entry === cohortRetention ? [entry, combinedRisk] : [entry])),
    permissions,
  ],
  director: [
    inicio,
    calendar,
    alumnos,
    waitlists,
    crmSummary,
    crmBoard,
    crmProspects,
    crmMyTasks,
    crmContacts,
    crmBudget,
    crmCollection,
    informativeSessionsManagement,
    broadcasts,
    invitations,
    academicOffering,
    personal,
    approvals,
    graduationCertificates,
    certificateTemplate,
    graduationSignatories,
    academicManagement,
    { slug: 'esquemas-evaluacion', label: 'Esquemas de evaluación', icon: ClipboardCheck },
    { slug: 'mesas-de-examen', label: 'Mesas de examen', icon: FileCheck2 },
    closures,
    solicitudes,
    atRiskAttendance,
    cohortRetention,
    combinedRisk,
    preceptorCoverage,
    { slug: 'ajustes-del-instituto', label: 'Ajustes del instituto', icon: SlidersHorizontal },
    { slug: 'configuracion-de-asistencia', label: 'Configuración de asistencia', icon: ListChecks },
    { slug: 'whatsapp', label: 'WhatsApp', icon: MessageCircle },
    news,
    { slug: 'importacion-inicial', label: 'Importación inicial', icon: Upload },
    audit,
    permissions,
    backups,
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
    financial,
    certificates,
    debtExceptionCertificates,
    reports,
    aulas,
    periodos,
    holidays,
    shifts,
  ],
  platform_admin: [{ ...inicio, hidden: true }, { slug: 'institutos', label: 'Institutos', icon: Building2 }, { slug: 'modulos', label: 'Módulos', icon: Puzzle }, { slug: 'primer-director', label: 'Primer director', icon: UserPlus, hidden: true }, audit, backups],
};

export function pagesFor(role) {
  return ROLE_MENU[role].filter((entry) => entry.slug).map((entry) => entry.slug);
}

export function menuItemsFor(role) {
  return ROLE_MENU[role]
    .filter((entry) => !entry.hidden)
    .map(({ slug, to, label, icon }) => ({ to: to ?? `/${role}/${slug}`, label, icon }));
}

const administrativeGroups = [
  { id: 'main', label: null, slugs: ['inicio'] },
  { id: 'people', label: 'Personas', slugs: ['alumnos', 'personal', 'preceptores', 'invitaciones', 'comunicaciones', 'novedades'] },
  { id: 'enrollment', label: 'Inscripciones', slugs: ['solicitudes-de-ingreso', 'inscripciones/listas-de-espera'] },
  {
    id: 'crm',
    label: 'CRM',
    sections: [
      { id: 'follow-up', label: 'Seguimiento', slugs: ['crm/resumen', 'crm/tablero', 'crm/interesados'] },
      { id: 'daily', label: 'Trabajo diario', slugs: ['crm/mis-tareas', 'crm/contactos'] },
      { id: 'discounts', label: 'Descuentos', slugs: ['crm/presupuesto'] },
      { id: 'students', label: 'Alumnos', slugs: ['crm/cobranza'] },
    ],
  },
  {
    id: 'academic',
    label: 'Académico',
    sections: [
      { id: 'offering', label: 'Oferta y períodos', slugs: ['gestion-academica', 'aulas', 'periodos', 'feriados', 'calendario'] },
      { id: 'coursework', label: 'Cursada', slugs: ['mesas-de-examen', 'cierres-de-comision', 'solicitudes-de-asistencia', 'asistencia/en-riesgo'] },
      { id: 'reports', label: 'Reportes', slugs: ['reportes', 'analitica/retencion-por-cohorte'] },
    ],
  },
  {
    id: 'billing',
    label: 'Facturación',
    slugs: ['facturacion', 'simulador-de-cuota', 'emision-mensual', 'recordatorios-de-pago', 'medios-de-pago', 'precios', 'descuentos', 'financiero', 'aprobaciones'],
  },
  {
    id: 'graduation',
    label: 'Titulaciones',
    slugs: ['egresos-por-verificar', 'egresos', 'constancias', 'constancias-por-excepcion', 'plantilla-de-certificados', 'firmantes'],
  },
];

const subdirectorReportsExtra = combinedRisk.slug;
const subdirectorExcluded = [debtExceptionCertificates.slug, preceptorCoverage.slug];

const subdirectorGraduationSection = {
  id: 'graduation',
  label: 'Egresos y certificados',
  slugs: ['egresos-por-verificar', 'egresos', 'plantilla-de-certificados', 'firmantes', 'constancias'],
};

const subdirectorGroups = [
  ...administrativeGroups
    .filter((group) => group.id !== 'graduation')
    .map((group) => {
      if (group.sections) {
        const sections = group.sections.map((section) => ({
          ...section,
          slugs: section.slugs.filter((slug) => !subdirectorExcluded.includes(slug)).flatMap((slug) => (slug === cohortRetention.slug ? [slug, subdirectorReportsExtra] : [slug])),
        }));
        if (group.id !== 'academic') return { ...group, sections };
        const reportsIndex = sections.findIndex((section) => section.id === 'reports');
        return { ...group, sections: [...sections.slice(0, reportsIndex), subdirectorGraduationSection, ...sections.slice(reportsIndex)] };
      }
      const slugs = group.slugs.filter((slug) => !subdirectorExcluded.includes(slug) && (group.id !== 'billing' || slug !== approvals.slug));
      return { ...group, slugs };
    }),
  { id: 'approvals', label: null, slugs: ['aprobaciones'] },
  { id: 'permissions', label: null, slugs: ['permisos'] },
];

const preceptorGroups = [
  { id: 'main', label: null, slugs: ['inicio', 'calendario', 'alumnos'] },
  {
    id: 'enrollment',
    label: 'Inscripciones',
    slugs: ['solicitudes-de-ingreso', 'inscripciones/listas-de-espera', 'reuniones-informativas'],
  },
  {
    id: 'crm',
    label: 'CRM',
    sections: [
      { id: 'follow-up', label: 'Seguimiento', slugs: ['crm/resumen', 'crm/tablero', 'crm/interesados'] },
      { id: 'daily', label: 'Trabajo diario', slugs: ['crm/mis-tareas', 'crm/contactos'] },
      { id: 'discounts', label: 'Descuentos', slugs: ['crm/presupuesto'] },
    ],
  },
  {
    id: 'academic',
    label: 'Académico',
    sections: [
      { id: 'offering', label: 'Oferta y períodos', slugs: ['oferta-academica', 'aulas', 'periodos'] },
      { id: 'coursework', label: 'Cursada', slugs: ['mesas-de-examen', 'solicitudes-de-asistencia', 'asistencia/en-riesgo'] },
    ],
  },
];

const MENU_GROUPS = {
  preceptor: preceptorGroups,
  administrativo: administrativeGroups,
  subdirector: subdirectorGroups,
  alumno: [
    { id: 'main', label: null, slugs: ['inicio'] },
    { id: 'studies', label: 'Estudios', slugs: ['calendario', 'mis-cursos', 'mis-carreras', 'mis-certificados'] },
    { id: 'payments', label: null, slugs: ['pagos'] },
    { id: 'catalog', label: null, slugs: ['catalogo'], panel: 'catalog' },
    { id: 'informative-sessions', label: null, slugs: ['reuniones-informativas'] },
  ],
  director: [
    { id: 'main', label: null, slugs: ['inicio'] },
    { id: 'people', label: 'Personas', slugs: ['alumnos', 'personal', 'preceptores', 'invitaciones'] },
    {
      id: 'admission',
      label: 'Admisión',
      sections: [
        { id: 'enrollment', label: 'Inscripciones', slugs: ['inscripciones/listas-de-espera', 'reuniones-informativas'] },
        { id: 'communication', label: 'Comunicación', slugs: ['comunicaciones'] },
        { id: 'crm', label: 'CRM', slugs: ['crm/resumen', 'crm/tablero', 'crm/interesados', 'crm/mis-tareas', 'crm/contactos', 'crm/presupuesto', 'crm/cobranza'] },
      ],
    },
    {
      id: 'academic',
      label: 'Académico',
      sections: [
        { id: 'offering', label: 'Oferta', slugs: ['oferta-academica', 'gestion-academica', 'aulas', 'periodos', 'turnos', 'feriados', 'calendario'] },
        { id: 'evaluation', label: 'Evaluación', slugs: ['esquemas-evaluacion', 'mesas-de-examen', 'cierres-de-comision', 'solicitudes-de-asistencia'] },
        { id: 'follow-up', label: 'Seguimiento', slugs: ['asistencia/en-riesgo', 'analitica/retencion-por-cohorte', 'analitica/riesgo-combinado', 'reportes'] },
      ],
    },
    {
      id: 'billing',
      label: 'Facturación',
      sections: [
        { id: 'collection', label: 'Cobranza', slugs: ['facturacion', 'recordatorios-de-pago', 'bloqueo-por-deuda', 'simulador-de-cuota', 'medios-de-pago'] },
        { id: 'pricing', label: 'Precios', slugs: ['precios', 'descuentos', 'terminos-del-pago-anual'] },
        { id: 'issuance', label: 'Emisión y balance', slugs: ['emision-mensual', 'financiero'] },
      ],
    },
    { id: 'graduation', label: 'Titulación', slugs: ['constancias', 'constancias-por-excepcion', 'egresos', 'plantilla-de-certificados', 'firmantes'] },
    { id: 'institute', label: 'Instituto', slugs: ['ajustes-del-instituto', 'configuracion-de-asistencia', 'whatsapp', 'novedades', 'importacion-inicial', 'backups', 'auditoria', 'permisos'] },
    { id: 'approvals', label: null, slugs: ['aprobaciones'] },
  ],
};

export function menuGroupSlugs(role) {
  return (MENU_GROUPS[role] ?? []).flatMap((group) => group.sections?.flatMap((section) => section.slugs) ?? group.slugs);
}

export function groupMenuItems(role, items) {
  const definitions = MENU_GROUPS[role];
  if (!definitions) return null;
  const prefix = `/${role}/`;
  const slugOf = (item) => (item.to.startsWith(prefix) ? item.to.slice(prefix.length) : item.to.replace(/^\//, ''));
  const known = new Set(menuGroupSlugs(role));
  return definitions
    .map((group, index) => {
      const pick = (slugs) => slugs.flatMap((slug) => items.filter((item) => slugOf(item) === slug));
      const unmapped = index === 0 ? items.filter((item) => !known.has(slugOf(item))) : [];
      if (group.sections) {
        const sections = group.sections
          .map((section) => ({ id: section.id, label: section.label, items: pick(section.slugs) }))
          .filter((section) => section.items.length > 0);
        return { id: group.id, label: group.label, sections, items: sections.flatMap((section) => section.items) };
      }
      return { id: group.id, label: group.label, panel: group.panel, items: [...pick(group.slugs), ...unmapped] };
    })
    .filter((group) => group.items.length > 0);
}

export function pageLabels() {
  return Object.fromEntries(
    Object.values(ROLE_MENU).flat().filter((entry) => entry.slug).map((entry) => [entry.slug, entry.label]),
  );
}
