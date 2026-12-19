import { MODULE_MINUTES, formatMinutes, toMinutes } from './classroomModules';
import { SHIFT_LABELS } from './shifts';

export const SHIFT_ORDER = ['MORNING', 'AFTERNOON', 'EVENING'];
export const DAY_START_MINUTES = 6 * 60;
export const DAY_END_MINUTES = 24 * 60;
export const TIME_STEP_MINUTES = 15;

const FIELD_LABELS = { active: 'Estado', startTime: 'Desde', endTime: 'Hasta' };

export function trimSeconds(time) {
  return time ? time.slice(0, 5) : '';
}

export function toDraft(ranges) {
  return Object.fromEntries(
    SHIFT_ORDER.map((shift) => {
      const range = ranges.find((item) => item.shift === shift);
      return [shift, { active: range?.active ?? true, startTime: trimSeconds(range?.startTime), endTime: trimSeconds(range?.endTime) }];
    }),
  );
}

export function toPayload(draft) {
  return SHIFT_ORDER.map((shift) => ({
    shift,
    active: draft[shift].active,
    startTime: draft[shift].startTime,
    endTime: draft[shift].endTime,
  }));
}

function isComplete(range) {
  return Boolean(range.startTime && range.endTime) && toMinutes(range.startTime) < toMinutes(range.endTime);
}

export function validateShiftDraft(draft) {
  const errors = {};
  const active = SHIFT_ORDER.filter((shift) => draft[shift].active);
  active.forEach((shift) => {
    const range = draft[shift];
    if (!range.startTime || !range.endTime) errors[shift] = 'Completá desde y hasta.';
    else if (toMinutes(range.startTime) >= toMinutes(range.endTime)) errors[shift] = '«Hasta» tiene que ser posterior a «Desde».';
  });
  active.forEach((first, index) => {
    active.slice(index + 1).forEach((second) => {
      const a = draft[first];
      const b = draft[second];
      if (!isComplete(a) || !isComplete(b)) return;
      if (toMinutes(a.startTime) < toMinutes(b.endTime) && toMinutes(b.startTime) < toMinutes(a.endTime)) {
        errors[second] ??= `Se superpone con ${SHIFT_LABELS[first].toLowerCase()}.`;
        errors[first] ??= `Se superpone con ${SHIFT_LABELS[second].toLowerCase()}.`;
      }
    });
  });
  if (active.length === 0) errors.general = 'Tiene que haber al menos un turno activado.';
  return errors;
}

export function buildShiftChangeRows(saved, draft) {
  const rows = [];
  SHIFT_ORDER.forEach((shift) => {
    const before = saved[shift];
    const after = draft[shift];
    ['active', 'startTime', 'endTime'].forEach((field) => {
      if (before[field] === after[field]) return;
      const show = (value) => (field === 'active' ? (value ? 'Activado' : 'Apagado') : value);
      rows.push({ key: `${shift}-${field}`, label: `${SHIFT_LABELS[shift]} · ${FIELD_LABELS[field]}`, today: show(before[field]), next: show(after[field]) });
    });
  });
  return rows;
}

export function shiftChangeCount(saved, draft) {
  return buildShiftChangeRows(saved, draft).length;
}

export function moduleCount(range) {
  if (!isComplete(range)) return 0;
  return Math.floor((toMinutes(range.endTime) - toMinutes(range.startTime)) / MODULE_MINUTES);
}

export function activeSegments(draft) {
  return SHIFT_ORDER.filter((shift) => draft[shift].active && isComplete(draft[shift])).map((shift) => ({
    shift,
    label: SHIFT_LABELS[shift],
    start: toMinutes(draft[shift].startTime),
    end: toMinutes(draft[shift].endTime),
  }));
}

export function overlapSegments(segments) {
  const overlaps = [];
  segments.forEach((first, index) => {
    segments.slice(index + 1).forEach((second) => {
      const start = Math.max(first.start, second.start);
      const end = Math.min(first.end, second.end);
      if (start < end) overlaps.push({ start, end });
    });
  });
  return overlaps;
}

export function gapNotes(segments) {
  const ordered = [...segments].sort((a, b) => a.start - b.start);
  const notes = [];
  for (let index = 0; index < ordered.length - 1; index += 1) {
    const gap = ordered[index + 1].start - ordered[index].end;
    if (gap > 0) {
      const hours = (Math.round((gap / 60) * 10) / 10).toString().replace('.', ',');
      notes.push(`${hours} h sin turno entre ${ordered[index].label.toLowerCase()} y ${ordered[index + 1].label.toLowerCase()}`);
    }
  }
  return notes;
}

export function previewSummary(segments) {
  if (segments.length === 0) return 'Ningún turno activado';
  return segments.map((segment) => `${segment.label} ${formatMinutes(segment.start)}–${formatMinutes(segment.end)}`).join(' · ');
}

export function timeOptions(extra = []) {
  const options = [];
  for (let minutes = DAY_START_MINUTES - 60; minutes < DAY_END_MINUTES; minutes += TIME_STEP_MINUTES) options.push(formatMinutes(minutes));
  extra.filter((time) => time && !options.includes(time)).forEach((time) => options.push(time));
  return options.sort();
}

export function sectionsLeftWithoutShift(error) {
  const names = error?.details?.sectionNames;
  return Array.isArray(names) ? names : [];
}
