export const STUDENT_GUIDE_KEY = 'onboarding.alumno-guia';

const PROFILE_STEP = {
  id: 'profile',
  title: 'Completá tu perfil',
  text: 'Revisá tus datos de contacto y cargá lo que falte para que el instituto pueda avisarte.',
  cta: 'Ir a mi perfil',
  to: '/alumno/perfil',
};

const CALENDAR_STEP = {
  id: 'calendar',
  title: 'Mirá tu calendario',
  text: 'Clases, exámenes y fechas importantes en un solo lugar.',
  cta: 'Ver el calendario',
  to: '/alumno/calendario',
};

const PAYMENTS_STEP = {
  id: 'payments',
  title: 'Revisá tus pagos',
  text: 'Qué cuotas tenés y cuándo vencen.',
  cta: 'Ver mis pagos',
  to: '/alumno/pagos',
};

const SUBJECTS_STEP = {
  id: 'subjects',
  title: 'Mirá tus materias',
  text: 'Las que cursás ahora y las que siguen.',
  cta: 'Ver mis materias',
  to: '/alumno/mis-carreras',
};

export function studentGuideSteps({ billingEnabled }) {
  return [PROFILE_STEP, CALENDAR_STEP, billingEnabled ? PAYMENTS_STEP : SUBJECTS_STEP];
}

export function isGuideDismissed(saved) {
  return saved?.dismissed === true;
}
