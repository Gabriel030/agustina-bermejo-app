export const NAME_MAX_LENGTH = 80;
export const REINSTATEMENT_REASON_MAX_LENGTH = 500;

export const WEIGHT_PRESETS = [
  { key: 'none', value: 0, label: 'No cuenta', help: 'No suma al límite de inasistencias.' },
  { key: 'half', value: 0.5, label: 'Media falta', help: 'Suma la mitad de una falta.' },
  { key: 'full', value: 1, label: 'Falta completa', help: 'Suma una falta entera.' },
];

const weightFormatter = new Intl.NumberFormat('es-AR', { minimumFractionDigits: 0, maximumFractionDigits: 2 });

export function formatWeight(weight) {
  return weightFormatter.format(Number(weight));
}

export function describeWeight(weight) {
  const preset = WEIGHT_PRESETS.find((candidate) => candidate.value === Number(weight));
  return preset ? preset.label : `${formatWeight(weight)} de falta`;
}

export function parseWeight(text) {
  const normalized = String(text).trim().replace(',', '.');
  if (!/^\d+(\.\d{1,2})?$/.test(normalized)) return null;
  const value = Number(normalized);
  return value >= 0 && value <= 1 ? value : null;
}

export function validateTypeName(name) {
  const trimmed = name.trim();
  if (!trimmed) return 'Escribí un nombre.';
  if (trimmed.length > NAME_MAX_LENGTH) return `El nombre no puede superar los ${NAME_MAX_LENGTH} caracteres.`;
  return null;
}

export function validateCustomWeight(text) {
  if (parseWeight(text) === null) return 'Ingresá un valor entre 0 y 1, con hasta 2 decimales.';
  return null;
}

export function presetKeyOf(weight) {
  return WEIGHT_PRESETS.find((candidate) => candidate.value === Number(weight))?.key ?? 'other';
}

export function weightOfDraft(presetKey, customText) {
  const preset = WEIGHT_PRESETS.find((candidate) => candidate.key === presetKey);
  return preset ? preset.value : parseWeight(customText);
}

export function validateReinstatementCap(text) {
  const normalized = String(text).trim();
  if (!/^\d+$/.test(normalized) || Number(normalized) < 1) return 'Ingresá un número entero de 1 o más.';
  return null;
}

export function validateRiskThreshold(text) {
  const normalized = String(text).trim();
  if (!/^\d+$/.test(normalized)) return 'Ingresá un número entero entre 1 y 100.';
  const value = Number(normalized);
  if (value < 1 || value > 100) return 'Ingresá un número entero entre 1 y 100.';
  return null;
}

export function validateReinstatementReason(reason) {
  if (!reason.trim()) return 'Indicá el motivo de la reincorporación.';
  if (reason.length > REINSTATEMENT_REASON_MAX_LENGTH) return `El motivo no puede superar los ${REINSTATEMENT_REASON_MAX_LENGTH} caracteres.`;
  return null;
}

export function filterTypes(types, filter) {
  if (filter === 'active') return types.filter((type) => type.active);
  if (filter === 'inactive') return types.filter((type) => !type.active);
  return types;
}

export function countTypes(types) {
  return {
    all: types.length,
    active: types.filter((type) => type.active).length,
    inactive: types.filter((type) => !type.active).length,
  };
}

export function assignableOptions(types, currentTypeId) {
  return types
    .filter((type) => type.active || type.id === currentTypeId)
    .map((type) => ({ id: type.id, label: `${type.name} · ${describeWeight(type.weight)}`, disabled: !type.active }));
}

export function describeAssignmentEffect(types, selectedId) {
  const type = types.find((candidate) => candidate.id === selectedId);
  if (!type) return 'Sin tipo, la inasistencia cuenta como una falta completa.';
  const weight = Number(type.weight);
  if (weight === 0) return 'Esta inasistencia no suma al límite de inasistencias.';
  if (weight === 1) return 'Esta inasistencia cuenta como una falta completa.';
  return `Esta inasistencia suma ${formatWeight(weight)} de falta al límite.`;
}
