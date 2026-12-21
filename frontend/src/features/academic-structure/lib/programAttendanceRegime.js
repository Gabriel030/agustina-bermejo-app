export const PER_CLASS = 'PER_CLASS';
export const PER_HOUR = 'PER_HOUR';
export const DEFAULT_CLASS_HOUR_MINUTES = 40;
const MIN_MINUTES = 1;
const MAX_MINUTES = 240;

export const REGIME_LABELS = {
  [PER_CLASS]: 'Por clase',
  [PER_HOUR]: 'Por hora cátedra',
};

export function toRegimeDraft(saved) {
  return {
    regime: saved.regime,
    minutes: saved.classHourMinutes == null ? String(DEFAULT_CLASS_HOUR_MINUTES) : String(saved.classHourMinutes),
  };
}

function draftMinutes(draft) {
  return draft.regime === PER_HOUR ? Number(draft.minutes) : null;
}

function savedMinutes(saved) {
  return saved.regime === PER_HOUR ? saved.classHourMinutes : null;
}

export function validateRegimeDraft(draft) {
  if (draft.regime !== PER_HOUR) return null;
  const raw = draft.minutes.trim();
  const minutes = Number(raw);
  if (raw === '' || !Number.isInteger(minutes) || minutes < MIN_MINUTES || minutes > MAX_MINUTES) {
    return `La hora cátedra tiene que durar entre ${MIN_MINUTES} y ${MAX_MINUTES} minutos.`;
  }
  return null;
}

export function regimeChangeCount(saved, draft) {
  const regimeChanged = saved.regime !== draft.regime ? 1 : 0;
  const minutesChanged = draft.regime === PER_HOUR && saved.regime === PER_HOUR && savedMinutes(saved) !== draftMinutes(draft) ? 1 : 0;
  return regimeChanged + minutesChanged;
}

function formatMinutes(minutes) {
  return minutes == null ? 'No aplica' : `${minutes} min`;
}

function minutesDifference(today, next) {
  if (today === next) return 'Sin cambio';
  if (today == null) return 'Se agrega';
  if (next == null) return 'Se quita';
  const delta = next - today;
  return `${delta > 0 ? '+' : ''}${delta} min`;
}

export function buildRegimeChangeRows(saved, draft) {
  const today = savedMinutes(saved);
  const next = draftMinutes(draft);
  const regimeUnchanged = saved.regime === draft.regime;
  return [
    {
      key: 'regime',
      label: 'Régimen de asistencia',
      today: REGIME_LABELS[saved.regime],
      next: REGIME_LABELS[draft.regime],
      difference: regimeUnchanged ? 'Sin cambio' : 'Cambia',
      unchanged: regimeUnchanged,
    },
    {
      key: 'minutes',
      label: 'Duración de la hora cátedra',
      today: formatMinutes(today),
      next: formatMinutes(next),
      difference: minutesDifference(today, next),
      unchanged: today === next,
    },
  ];
}

export function toRegimePayload(draft) {
  return { regime: draft.regime, classHourMinutes: draftMinutes(draft) };
}
