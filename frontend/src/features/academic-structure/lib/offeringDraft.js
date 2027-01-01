import { CATEGORY_OPTIONS } from '@/features/academic-structure/lib/categoryOptions';
import { validateCourseBasics, validateCourseDetail, validateProgramFields } from '@/features/academic-structure/lib/offeringForm';
import { TEACHING_MODE_OPTIONS } from '@/lib/teachingMode';
import { formatDateTime, formatMoney } from '@/lib/billing';
import { moneyValue } from '@/lib/utils';

export const LEVEL_OPTIONS = [
  { value: '', label: 'Sin especificar' },
  { value: 'UNDERGRADUATE', label: 'Pregrado' },
  { value: 'BACHELOR', label: 'De grado' },
  { value: 'GRADUATE', label: 'Posgrado' },
  { value: 'EXTENSION', label: 'Extensión' },
  { value: 'DIPLOMA', label: 'Diplomatura' },
];

const CREDIT_OPTIONS = [
  { value: 'yes', label: 'Sí' },
  { value: 'no', label: 'No' },
];

const usesCreditsDraft = (draft) => draft.usesCredits === 'yes';

export const PROGRAM_SECTIONS = [
  {
    title: 'Datos de la carrera',
    fields: [
      { key: 'name', label: 'Nombre', wide: true },
      { key: 'totalYears', label: 'Duración (años)', type: 'number' },
      { key: 'usesCredits', label: 'Usa créditos', options: CREDIT_OPTIONS },
      { key: 'totalCreditsRequired', label: 'Créditos requeridos', type: 'number', visible: usesCreditsDraft },
      { key: 'totalHoursRequired', label: 'Horas requeridas', type: 'number' },
      { key: 'level', label: 'Nivel', options: LEVEL_OPTIONS },
      { key: 'teachingMode', label: 'Modalidad', options: TEACHING_MODE_OPTIONS },
      { key: 'area', label: 'Categoría', options: CATEGORY_OPTIONS },
    ],
  },
  {
    title: 'Título y perfil',
    fields: [
      { key: 'awardedTitle', label: 'Título que otorga', wide: true, maxLength: 200 },
      { key: 'graduationProfile', label: 'Perfil del egresado', type: 'area', wide: true },
      { key: 'admissionRequirements', label: 'Requisitos de admisión', type: 'area', wide: true },
    ],
  },
];

export const COURSE_SECTIONS = [
  {
    title: 'Datos del curso',
    fields: [
      { key: 'name', label: 'Nombre', wide: true },
      { key: 'capacity', label: 'Cupo del curso', type: 'number', hint: 'Al llenarse, las inscripciones nuevas pasan a lista de espera.' },
      { key: 'price', label: 'Cuota mensual', type: 'number', format: (value) => formatMoney({ amount: value, currency: 'ARS' }) },
      { key: 'teachingMode', label: 'Modalidad', options: TEACHING_MODE_OPTIONS },
      { key: 'area', label: 'Categoría', options: CATEGORY_OPTIONS },
      { key: 'durationMonths', label: 'Duración (meses)', type: 'number' },
      { key: 'durationHours', label: 'Carga horaria (horas)', type: 'number' },
    ],
  },
  {
    title: 'Título y perfil',
    fields: [
      { key: 'awardedTitle', label: 'Título que otorga', wide: true, maxLength: 200 },
      { key: 'audienceAndOutcomes', label: 'A quién va dirigido y qué se aprende', type: 'area', wide: true, maxLength: 5000 },
      { key: 'admissionRequirements', label: 'Requisitos de admisión', type: 'area', wide: true, maxLength: 5000 },
    ],
  },
  {
    title: 'Inscripción y catálogo',
    fields: [
      { key: 'schedule', label: 'Horario que muestra el catálogo', wide: true, hint: 'Texto que ve el alumno; no reemplaza el horario de la comisión.' },
      { key: 'registrationStart', label: 'Inicio de inscripción', type: 'datetime-local', format: formatDateTime },
      { key: 'registrationEnd', label: 'Cierre de inscripción', type: 'datetime-local', format: formatDateTime },
    ],
  },
];

const text = (value) => value?.toString() ?? '';
const dateTimeLocal = (iso) => (iso ? iso.slice(0, 16) : '');

export function toProgramDraft(program) {
  return {
    name: text(program.name),
    totalYears: text(program.totalYears),
    usesCredits: program.usesCredits === false ? 'no' : 'yes',
    totalCreditsRequired: text(program.totalCreditsRequired),
    totalHoursRequired: text(program.totalHoursRequired),
    level: text(program.level),
    teachingMode: text(program.teachingMode),
    area: text(program.area),
    awardedTitle: text(program.awardedTitle),
    graduationProfile: text(program.graduationProfile),
    admissionRequirements: text(program.admissionRequirements),
  };
}

export function toProgramPayload(draft) {
  const usesCredits = usesCreditsDraft(draft);
  return {
    name: draft.name.trim(),
    totalYears: parseInt(draft.totalYears),
    level: draft.level || null,
    teachingMode: draft.teachingMode || null,
    ...(draft.area && { area: draft.area }),
    usesCredits,
    ...(usesCredits && draft.totalCreditsRequired && { totalCreditsRequired: parseInt(draft.totalCreditsRequired) }),
    totalHoursRequired: draft.totalHoursRequired ? parseInt(draft.totalHoursRequired) : null,
    awardedTitle: draft.awardedTitle.trim() || null,
    graduationProfile: draft.graduationProfile.trim() || null,
    admissionRequirements: draft.admissionRequirements.trim() || null,
  };
}

export function validateProgramDraft(draft) {
  return validateProgramFields(draft, { requireCredits: false, usesCredits: usesCreditsDraft(draft) });
}

export function toCourseDraft(course) {
  return {
    name: text(course.name),
    capacity: text(course.capacity),
    price: course.price ? String(moneyValue(course.price)) : '',
    teachingMode: text(course.teachingMode),
    area: text(course.area),
    schedule: text(course.schedule),
    durationMonths: text(course.durationMonths),
    durationHours: text(course.durationHours),
    registrationStart: dateTimeLocal(course.registrationStart),
    registrationEnd: dateTimeLocal(course.registrationEnd),
    awardedTitle: text(course.awardedTitle),
    audienceAndOutcomes: text(course.audienceAndOutcomes),
    admissionRequirements: text(course.admissionRequirements),
    priceEffectiveFrom: '',
  };
}

export function toCoursePayload(draft, currency = 'ARS', { needsStartDate = false } = {}) {
  return {
    name: draft.name.trim(),
    capacity: parseInt(draft.capacity),
    ...(draft.price && { price: { amount: String(parseFloat(draft.price)), currency } }),
    ...(draft.price && needsStartDate && { priceEffectiveFrom: draft.priceEffectiveFrom }),
    ...(draft.teachingMode && { teachingMode: draft.teachingMode }),
    ...(draft.area && { area: draft.area }),
    schedule: draft.schedule.trim() || null,
    durationMonths: parseInt(draft.durationMonths),
    durationHours: draft.durationHours.trim() ? parseInt(draft.durationHours) : null,
    registrationStart: draft.registrationStart || null,
    registrationEnd: draft.registrationEnd || null,
    awardedTitle: draft.awardedTitle.trim(),
    audienceAndOutcomes: draft.audienceAndOutcomes.trim(),
    admissionRequirements: draft.admissionRequirements.trim(),
  };
}

export function validateCourseDraft(draft, course) {
  const { name, capacity, price } = draft;
  const errors = { ...validateCourseBasics({ name, capacity, price }), ...validateCourseDetail(draft) };
  if (!course.price && price === '') delete errors.price;
  if (course.teachingMode && !draft.teachingMode) {
    errors.teachingMode = 'No se puede quitar la modalidad una vez definida: elegí otra.';
  }
  return errors;
}

export function displayValue(field, value) {
  if (value === '' || value == null) return '';
  if (field.options) return field.options.find((option) => option.value === value)?.label ?? value;
  return field.format ? field.format(value) : value;
}

function difference(field, today, next) {
  if (!today) return 'Se agrega';
  if (!next) return 'Se quita';
  if (field.type === 'number') {
    const delta = Number(next) - Number(today);
    return `${delta > 0 ? '+' : ''}${Number(delta.toFixed(2))}`;
  }
  return 'Cambia';
}

export function changedFields(sections, base, draft) {
  return sections
    .flatMap((section) => section.fields)
    .filter((field) => (field.visible?.(draft) ?? true) && draft[field.key] !== base[field.key]);
}

export function buildChangeRows(fields, base, draft) {
  return fields.map((field) => ({
    key: field.key,
    label: field.label,
    today: displayValue(field, base[field.key]) || null,
    next: displayValue(field, draft[field.key]) || null,
    difference: difference(field, base[field.key], draft[field.key]),
  }));
}
