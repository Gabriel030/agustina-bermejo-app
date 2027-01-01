import { sameIds } from '@/features/academic-structure/lib/sectionPreceptors';
import { formatSlot, hasScheduleChanges } from '@/features/academic-structure/lib/sectionScheduleRequest';
import { formatearFecha, parsearFecha } from '@/lib/comisiones';
import { TEACHING_MODE_LABELS } from '@/lib/teachingMode';

const DATE_LABELS = {
  startDate: 'Inicio de cursada',
  endDate: 'Último día de cursada',
  registrationStart: 'Apertura de inscripción',
  registrationEnd: 'Cierre de inscripción',
};
const DAY_END_TIME = { registrationStart: 'T00:00:00', registrationEnd: 'T23:59:59' };

export const EDITABLE_SCHEDULE_STATUSES = ['DRAFT', 'REJECTED'];

export function currentEditionValues(cycle) {
  return {
    teachingMode: cycle.teachingMode ?? '',
    capacity: cycle.capacity == null ? '' : String(cycle.capacity),
    startDate: cycle.startDate ?? '',
    endDate: cycle.endDate ?? '',
    registrationStart: cycle.registrationStart?.slice(0, 10) ?? '',
    registrationEnd: cycle.registrationEnd?.slice(0, 10) ?? '',
  };
}

export function hasEditionStarted(cycle, now = new Date()) {
  if (!['APPROVED', 'CLOSED'].includes(cycle.status) || !cycle.startDate) return false;
  return parsearFecha(cycle.startDate) <= new Date(now.getFullYear(), now.getMonth(), now.getDate());
}

export function needsDirectionForDates(cycle, permissionCodes) {
  return cycle.status === 'APPROVED' && !permissionCodes?.has('billing.apply_pricing_and_configuration_without_approval');
}

const DIRECTION_ONLY_REASON = 'Solo Dirección.';
const STARTED_REASON = 'La comisión ya empezó.';

export function lockedDateReasons(cycle, datesLocked = false) {
  if (datesLocked) return Object.fromEntries(Object.keys(DATE_LABELS).map((field) => [field, DIRECTION_ONLY_REASON]));
  return hasEditionStarted(cycle) ? { startDate: STARTED_REASON, registrationStart: STARTED_REASON } : {};
}

export function toSlotDrafts(slots) {
  return slots.map((slot) => ({
    classroomId: slot.classroomId,
    dayOfWeek: slot.dayOfWeek,
    startTime: slot.startTime.slice(0, 5),
    endTime: slot.endTime.slice(0, 5),
  }));
}

export function validateEditionChanges(values, enrolled, slotsBySection) {
  const capacity = Number(values.capacity);
  if (values.capacity !== '' && !(Number.isInteger(capacity) && capacity > 0 && capacity <= 10000)) {
    return 'El cupo tiene que ser un número entero entre 1 y 10.000.';
  }
  if (values.capacity !== '' && capacity < enrolled) {
    return `El cupo no puede ser menor que los ${enrolled} inscriptos.`;
  }
  if (values.startDate && values.endDate && values.endDate < values.startDate) {
    return 'El último día de cursada no puede ser anterior al inicio.';
  }
  if (values.registrationStart && values.registrationEnd && values.registrationEnd < values.registrationStart) {
    return 'El cierre de inscripción no puede ser anterior a la apertura.';
  }
  const invalidSlot = Object.values(slotsBySection)
    .flat()
    .some((slot) => !slot.classroomId || !slot.startTime || !slot.endTime || slot.endTime <= slot.startTime);
  return invalidSlot ? 'Cada horario necesita aula y una hora de fin posterior a la de inicio.' : null;
}

function settingsChanges(cycle, values) {
  const current = currentEditionValues(cycle);
  const changed = Object.keys(current).filter((field) => values[field] !== current[field] && values[field] !== '');
  const rows = changed.map((field) => {
    if (field === 'teachingMode') {
      return { key: field, label: 'Modalidad', today: TEACHING_MODE_LABELS[current[field]] ?? '—', next: TEACHING_MODE_LABELS[values[field]], difference: 'Modificado' };
    }
    if (field === 'capacity') {
      const delta = Number(values[field]) - Number(current[field] || 0);
      return { key: field, label: 'Cupo', today: current[field] || '—', next: values[field], difference: `${delta > 0 ? '+' : '−'} ${Math.abs(delta)}` };
    }
    return { key: field, label: DATE_LABELS[field], today: formatearFecha(current[field]) ?? '—', next: formatearFecha(values[field]), difference: 'Modificado' };
  });
  const body = Object.fromEntries(changed.map((field) => {
    if (field === 'capacity') return [field, Number(values[field])];
    return [field, DAY_END_TIME[field] ? `${values[field]}${DAY_END_TIME[field]}` : values[field]];
  }));
  return { rows, step: changed.length ? { kind: 'settings', cycleId: cycle.id, body } : null };
}

const slotsText = (slots, names) =>
  slots.length ? slots.map((slot) => formatSlot(slot, names[slot.classroomId])).join(', ') : 'Sin horario';
const namesText = (ids, names) => (ids.length ? ids.map((id) => names[id] ?? '—').join(', ') : 'Sin asignar');

function sectionChanges(section, draft, lookups) {
  const rows = [];
  const steps = [];
  const label = section.subjectName;
  if (draft.slots && hasScheduleChanges(section.slots, draft.slots)) {
    rows.push({ key: `slots-${section.id}`, label: `${label} · Aula y horario`, today: slotsText(section.slots, lookups.classrooms), next: slotsText(draft.slots, lookups.classrooms), difference: 'Modificado' });
    steps.push({ kind: 'schedule', sectionId: section.id, slots: draft.slots.map((slot) => ({ ...slot, startTime: `${slot.startTime}:00`, endTime: `${slot.endTime}:00` })) });
  }
  const leads = (lookups.assignments[section.id] ?? []).filter((assignment) => assignment.role === 'LEAD');
  if (draft.instructorId && !leads.some((lead) => lead.instructorId === draft.instructorId)) {
    rows.push({ key: `instructor-${section.id}`, label: `${label} · Docente titular`, today: leads[0]?.instructorNombre ?? 'Sin titular', next: lookups.instructors[draft.instructorId], difference: 'Modificado' });
    steps.push({ kind: 'instructor', sectionId: section.id, instructorId: draft.instructorId, replacedAssignmentIds: leads.map((lead) => lead.id) });
  }
  return { rows, steps };
}

function preceptorChanges(sections, personIds, names) {
  if (!personIds) return { rows: [], steps: [] };
  const changed = sections.filter((section) => !sameIds((section.preceptors ?? []).map((p) => p.personId), personIds));
  if (!changed.length) return { rows: [], steps: [] };
  const known = {
    ...names,
    ...Object.fromEntries(sections.flatMap((s) => s.preceptors ?? []).map((p) => [p.personId, p.personName])),
  };
  const current = [...new Set(sections.flatMap((s) => (s.preceptors ?? []).map((p) => p.personId)))];
  return {
    rows: [{ key: 'preceptors', label: 'Preceptores', today: namesText(current, known), next: namesText(personIds, known), difference: 'Modificado' }],
    steps: changed.map((section) => ({ kind: 'preceptors', sectionId: section.id, personIds })),
  };
}

export function buildEditionChanges({ cycle, values, sections, sectionDrafts, preceptorIds, lookups }) {
  const settings = settingsChanges(cycle, values);
  const perSection = sections.map((section) => sectionChanges(section, sectionDrafts[section.id] ?? {}, lookups));
  const preceptors = preceptorChanges(sections, preceptorIds, lookups.preceptors);
  return {
    rows: [...settings.rows, ...perSection.flatMap((change) => change.rows), ...preceptors.rows],
    steps: [...(settings.step ? [settings.step] : []), ...perSection.flatMap((change) => change.steps), ...preceptors.steps],
  };
}
