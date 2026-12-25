export const CONFIGURE_EXAM_BOARD_SETTINGS_PERMISSION = 'evaluation.configure_exam_board_settings';
export const MIN_CLOSE_DAYS = 0;
export const MAX_CLOSE_DAYS = 60;

export const PRESIDENT_MODE_LABEL = {
  SUBJECT_LEAD_INSTRUCTOR: 'Docente titular de la materia',
  NONE: 'Sin presidente por defecto',
};

export function examBoardSettingsDraft(settings) {
  return { registrationClosesDaysBefore: String(settings.registrationClosesDaysBefore), defaultPresidentMode: settings.defaultPresidentMode };
}

export function validateCloseDays(text) {
  const value = text.trim();
  if (!/^\d+$/.test(value)) return `Ingresá un número entero entre ${MIN_CLOSE_DAYS} y ${MAX_CLOSE_DAYS}.`;
  const days = Number(value);
  return days < MIN_CLOSE_DAYS || days > MAX_CLOSE_DAYS ? `Tiene que estar entre ${MIN_CLOSE_DAYS} y ${MAX_CLOSE_DAYS}.` : null;
}

function describeDays(days) {
  return `${days} ${days === 1 ? 'día' : 'días'}`;
}

function describeDaysDifference(today, next) {
  if (today === next) return 'Sin cambio';
  const delta = next - today;
  return `${delta > 0 ? '+' : '−'}${describeDays(Math.abs(delta))}`;
}

export function examBoardSettingsChangeRows(settings, draft) {
  const nextDays = Number(draft.registrationClosesDaysBefore);
  const daysChanged = nextDays !== settings.registrationClosesDaysBefore;
  const modeChanged = draft.defaultPresidentMode !== settings.defaultPresidentMode;
  return [
    {
      key: 'registrationClosesDaysBefore',
      label: 'Días de antelación',
      today: describeDays(settings.registrationClosesDaysBefore),
      next: describeDays(nextDays),
      difference: describeDaysDifference(settings.registrationClosesDaysBefore, nextDays),
      unchanged: !daysChanged,
    },
    {
      key: 'defaultPresidentMode',
      label: 'Presidente por defecto',
      today: PRESIDENT_MODE_LABEL[settings.defaultPresidentMode],
      next: PRESIDENT_MODE_LABEL[draft.defaultPresidentMode],
      difference: modeChanged ? 'Cambia' : 'Sin cambio',
      unchanged: !modeChanged,
    },
  ].filter((row) => !row.unchanged);
}

export function examBoardSettingsPayload(draft) {
  return { registrationClosesDaysBefore: Number(draft.registrationClosesDaysBefore), defaultPresidentMode: draft.defaultPresidentMode };
}
