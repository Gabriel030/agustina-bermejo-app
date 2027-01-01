import { formatearDiaMes, plazoConfiguracionVencido, ROL_INSTRUCTOR_LABEL } from '@/lib/comisiones';

export const PENDING_STATES = {
  LATE: { label: 'Fuera de plazo', tone: 'danger', action: 'Enviar evaluación', rank: 0, needsAttention: true },
  REJECTED: { label: 'Rechazada', tone: 'danger', action: 'Corregir', rank: 1, needsAttention: true },
  GRADES_UNPUBLISHED: { label: 'Notas sin publicar', tone: 'warning', action: 'Publicar', rank: 2, needsAttention: true },
  ATTENDANCE_PENDING: { label: 'Asistencia sin tomar', tone: 'warning', action: 'Tomar', rank: 3, needsAttention: true },
  UNSENT: { label: 'Evaluación sin enviar', tone: 'warning', action: 'Configurar evaluación', rank: 4, needsAttention: true },
  SENT: { label: 'Esperando a Dirección', tone: 'accent', action: null, rank: 5, needsAttention: false },
  UP_TO_DATE: { label: 'Al día', tone: 'success', action: null, rank: 6, needsAttention: false },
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

function pendingStateWithProgress(configState, progress) {
  if (configState.rank < PENDING_STATES.GRADES_UNPUBLISHED.rank) return configState;
  if (progress?.unpublishedGradeCount > 0) return PENDING_STATES.GRADES_UNPUBLISHED;
  if (progress?.lastUntakenClassDate) return PENDING_STATES.ATTENDANCE_PENDING;
  return configState;
}

export function formatResult(result) {
  if (!result) return 'Sin resultado';
  const approved = `${result.approved} ${result.approved === 1 ? 'aprobado' : 'aprobados'}`;
  const free = `${result.free} ${result.free === 1 ? 'libre' : 'libres'}`;
  return `${approved} · ${result.toFinal} a final · ${free}`;
}

function pendingDetailOf(state, config, progress) {
  if (state === PENDING_STATES.GRADES_UNPUBLISHED) {
    const count = progress.unpublishedGradeCount;
    const notes = `${count} ${count === 1 ? 'nota' : 'notas'}`;
    return progress.unpublishedAssessmentName ? `${progress.unpublishedAssessmentName} · ${notes}` : notes;
  }
  if (state === PENDING_STATES.ATTENDANCE_PENDING) return `Clase del ${formatearDiaMes(progress.lastUntakenClassDate)}`;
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

function courseDatesOf(start, end) {
  if (!start || !end) return null;
  const [startDay, endDay] = [start, end].map((value) => value.slice(0, 10).split('-').reverse());
  const from = startDay[2] === endDay[2] ? startDay.slice(0, 2) : startDay;
  return `${from.join('/')} al ${endDay.join('/')}`;
}

function actionTargetOf(state, section, destination) {
  const isCourse = section.type === 'COURSE';
  if (state === PENDING_STATES.GRADES_UNPUBLISHED) {
    return `/mis-comisiones/${section.id}?${isCourse ? 'type=COURSE&' : ''}tab=notas`;
  }
  if (state === PENDING_STATES.ATTENDANCE_PENDING) return `/tomar-asistencia?seccion=${section.type}-${section.id}`;
  return destination;
}

function toRow(section, config, progress, progressLoaded) {
  const state = pendingStateWithProgress(pendingStateOf(config), progress);
  const isCourse = section.type === 'COURSE';
  const destination = `/mis-comisiones/${section.id}${isCourse ? '?type=COURSE' : ''}`;
  const closed = section.closed === true;
  const termEnded = Boolean(section.termEndDate && new Date() > new Date(section.termEndDate));
  return {
    key: `${section.type}-${section.id}`,
    destination,
    actionTo: actionTargetOf(state, section, destination),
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
    detail: pendingDetailOf(state, config, progress),
    resultLabel: progressLoaded ? formatResult(progress?.result) : null,
    period: isCourse ? courseDatesOf(section.termStartDate, section.termEndDate) : periodOf(section.termStartDate, section.termEndDate),
    termEndDate: section.termEndDate,
    closed,
    past: closed || termEnded,
  };
}

export function buildTeachingRows(configs, sections, progressList) {
  const progressLoaded = Array.isArray(progressList);
  const progressByKey = new Map((progressList ?? []).map((item) => [`${item.kind}-${item.sectionId}`, item]));
  const configByKey = new Map(configs.map((config) => [`${configKind(config)}-${configSectionId(config)}`, config]));
  const rows = sections.map((section) => {
    const key = `${section.type}-${section.id}`;
    const config = configByKey.get(key);
    configByKey.delete(key);
    return toRow(section, config, progressByKey.get(key), progressLoaded);
  });
  for (const config of configByKey.values()) {
    const section = { ...config, type: configKind(config), id: configSectionId(config), code: config.sectionCode };
    rows.push(toRow(section, config, progressByKey.get(`${section.type}-${section.id}`), progressLoaded));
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
