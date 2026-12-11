import { formatearDiaMes, plazoConfiguracionVencido, ROL_INSTRUCTOR_LABEL } from '@/lib/comisiones';

export const PENDING_STATES = {
  LATE: { label: 'Fuera de plazo', tone: 'danger', action: 'Enviar evaluación', rank: 0, needsAttention: true },
  REJECTED: { label: 'Rechazada', tone: 'danger', action: 'Corregir', rank: 1, needsAttention: true },
  UNSENT: { label: 'Evaluación sin enviar', tone: 'warning', action: 'Configurar evaluación', rank: 2, needsAttention: true },
  SENT: { label: 'Esperando a Dirección', tone: 'accent', action: null, rank: 3, needsAttention: false },
  UP_TO_DATE: { label: 'Al día', tone: 'success', action: null, rank: 4, needsAttention: false },
};

const DAY_LABELS = {
  MONDAY: 'Lun',
  TUESDAY: 'Mar',
  WEDNESDAY: 'Mié',
  THURSDAY: 'Jue',
  FRIDAY: 'Vie',
  SATURDAY: 'Sáb',
  SUNDAY: 'Dom',
};

const EVALUATION_DATES = [
  ['tp1DueDate', 'TP 1'],
  ['tp2DueDate', 'TP 2'],
  ['tp3DueDate', 'TP 3'],
  ['exam1Date', '1er parcial'],
  ['exam2Date', '2º parcial'],
  ['exam3Date', '3er parcial'],
  ['exam4Date', '4º parcial'],
  ['finalCall1Date', 'Final'],
  ['finalCall2Date', 'Final (2º llamado)'],
];

function configKind(config) {
  return config.sectionKind ?? (config.courseSectionId ? 'COURSE' : 'PROGRAM');
}

function configSectionId(config) {
  return config.courseSectionId ?? config.subjectSectionId;
}

function pendingStateOf(config) {
  if (!config) return PENDING_STATES.UP_TO_DATE;
  if (config.status === 'REJECTED') return PENDING_STATES.REJECTED;
  if (config.status === 'PENDING_APPROVAL') return PENDING_STATES.SENT;
  if (config.status !== 'DRAFT') return PENDING_STATES.UP_TO_DATE;
  const overdue = config.evaluationConfigDeadline && plazoConfiguracionVencido(config.evaluationConfigDeadline);
  return overdue ? PENDING_STATES.LATE : PENDING_STATES.UNSENT;
}

function pendingDetailOf(state, config) {
  if (state === PENDING_STATES.REJECTED) return config.rejectionReason ?? null;
  const deadline = config?.evaluationConfigDeadline;
  if (!deadline) return null;
  if (state === PENDING_STATES.LATE) return `Venció el ${formatearDiaMes(deadline)}`;
  if (state === PENDING_STATES.UNSENT) return `Completala antes del ${formatearDiaMes(deadline)}`;
  return null;
}

function todayIso() {
  const now = new Date();
  const month = String(now.getMonth() + 1).padStart(2, '0');
  const day = String(now.getDate()).padStart(2, '0');
  return `${now.getFullYear()}-${month}-${day}`;
}

function nextEvaluationOf(config) {
  if (!config) return null;
  const today = todayIso();
  const [next] = EVALUATION_DATES.map(([field, label]) => ({ date: config[field], label }))
    .filter(({ date }) => date && date >= today)
    .sort((a, b) => a.date.localeCompare(b.date));
  return next ? `${next.label} · ${formatearDiaMes(next.date)}` : null;
}

function scheduleOf(slots = []) {
  return slots.map((slot) => `${DAY_LABELS[slot.dayOfWeek]} ${slot.startTime.slice(0, 5)} · ${slot.classroomName}`);
}

function periodOf(start, end) {
  if (!start) return null;
  const startYear = start.slice(0, 4);
  if (!end) return startYear;
  if (end.slice(0, 4) !== startYear) return `${startYear}–${end.slice(0, 4)}`;
  const startMonth = Number(start.slice(5, 7));
  if (Number(end.slice(5, 7)) - startMonth >= 8) return `Anual ${startYear}`;
  return `${startMonth <= 6 ? '1er' : '2º'} cuatr. ${startYear}`;
}

function toRow(section, config) {
  const state = pendingStateOf(config);
  const isCourse = section.type === 'COURSE';
  const closed = section.closed === true;
  const termEnded = Boolean(section.termEndDate && new Date() > new Date(section.termEndDate));
  return {
    key: `${section.type}-${section.id}`,
    destination: `/docente/mis-comisiones/${section.id}${isCourse ? '?type=COURSE' : ''}`,
    subjectName: section.subjectName,
    sectionName: section.sectionName,
    code: section.code ?? null,
    role: ROL_INSTRUCTOR_LABEL[section.instructorRole] ?? null,
    career: section.offeringName ?? (isCourse ? 'Curso' : 'Carrera'),
    schedule: scheduleOf(section.slots),
    nextEvaluation: nextEvaluationOf(config),
    students: section.studentCount ?? null,
    repeating: section.repeatingStudentCount ?? 0,
    state,
    detail: pendingDetailOf(state, config),
    period: periodOf(section.termStartDate, section.termEndDate),
    termEndDate: section.termEndDate,
    closed,
    past: closed || termEnded,
  };
}

export function buildTeachingRows(configs, sections) {
  const configByKey = new Map(configs.map((config) => [`${configKind(config)}-${configSectionId(config)}`, config]));
  const rows = sections.map((section) => {
    const key = `${section.type}-${section.id}`;
    const config = configByKey.get(key);
    configByKey.delete(key);
    return toRow(section, config);
  });
  for (const config of configByKey.values()) {
    const section = { ...config, type: configKind(config), id: configSectionId(config), code: config.sectionCode };
    rows.push(toRow(section, config));
  }
  return rows.sort((a, b) => a.state.rank - b.state.rank || a.subjectName.localeCompare(b.subjectName));
}

function normalize(text) {
  return (text ?? '').normalize('NFD').replace(/\p{Diacritic}/gu, '').toLowerCase();
}

export function searchTeachingRows(rows, query) {
  const needle = normalize(query).trim();
  if (!needle) return rows;
  return rows.filter((row) => normalize(`${row.subjectName} ${row.sectionName} ${row.code ?? ''}`).includes(needle));
}
