import { formatMoney } from '@/lib/billing';

export const COURSE_OPENER_ROLES = ['preceptor', 'director', 'subdirector'];

export const EMPTY_COURSE_EDITION = {
  teachingMode: null,
  capacity: null,
  startDate: '',
  endDate: '',
  registrationStart: '',
  registrationEnd: '',
  preceptorIds: null,
};

export const editionValue = (chosen, fallback) => chosen ?? (fallback == null ? '' : String(fallback));

export function validateCourseEdition(state, course) {
  const capacity = editionValue(state.capacity, course?.capacity);
  if (capacity !== '' && !(Number.isInteger(Number(capacity)) && Number(capacity) > 0 && Number(capacity) <= 10000)) {
    return 'El cupo tiene que ser un número entero entre 1 y 10.000.';
  }
  if (state.startDate && state.endDate && state.endDate < state.startDate) {
    return 'El último día de cursada no puede ser anterior al inicio.';
  }
  if (state.registrationStart && state.registrationEnd && state.registrationEnd < state.registrationStart) {
    return 'El cierre de inscripción no puede ser anterior a la apertura.';
  }
  return null;
}

export function courseEditionBody(state, course) {
  const teachingMode = editionValue(state.teachingMode, course?.teachingMode);
  const capacity = editionValue(state.capacity, course?.capacity);
  return {
    ...(teachingMode && { teachingMode }),
    ...(capacity && { capacity: Number(capacity) }),
    ...(state.startDate && { startDate: state.startDate }),
    ...(state.endDate && { endDate: state.endDate }),
    ...(state.registrationStart && { registrationStart: `${state.registrationStart}T00:00:00` }),
    ...(state.registrationEnd && { registrationEnd: `${state.registrationEnd}T23:59:59` }),
  };
}

export const COURSE_PRICE_REASON = 'Es la cuota del curso: se cambia desde los datos del curso.';

export const coursePriceText = (course) => (course?.price ? formatMoney(course.price) : 'Sin cargar');
