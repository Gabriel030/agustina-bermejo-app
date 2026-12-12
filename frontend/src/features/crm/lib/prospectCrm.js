export const STAGE_LABEL = {
  NEW: 'Nuevo',
  CONTACTED: 'Contactado',
  MEETING: 'Reunión',
  DOCUMENTATION: 'Documentación',
  APPLICATION_SUBMITTED: 'Solicitud enviada',
  ENROLLED: 'Inscripto',
  LOST: 'Perdido',
};

export const STAGE_TONE = {
  NEW: 'neutral',
  CONTACTED: 'accent',
  MEETING: 'accent',
  DOCUMENTATION: 'warning',
  APPLICATION_SUBMITTED: 'highlight',
  ENROLLED: 'success',
  LOST: 'danger',
};

export const SELECTABLE_STAGES = ['NEW', 'CONTACTED', 'MEETING', 'DOCUMENTATION', 'APPLICATION_SUBMITTED'];

export const SOURCE_LABEL = {
  WEB: 'Sitio web',
  INFORMATIVE_SESSION: 'Reunión informativa',
  SOCIAL_MEDIA: 'Redes sociales',
  REFERRAL: 'Recomendación',
  WALK_IN: 'Visita en persona',
  OTHER: 'Otro',
};

export const CONTACT_TYPE_LABEL = {
  CALL: 'Llamada',
  MESSAGE: 'Mensaje',
  VISIT: 'Visita',
  NOTE: 'Nota',
};

export const TASK_FILTER_LABEL = {
  OVERDUE: 'Vencidas',
  TODAY: 'Hoy',
  UPCOMING: 'Próximas',
};

export const ASSIGNABLE_ROLES = ['PRECEPTOR', 'ADMINISTRATIVO', 'SUBDIRECTOR', 'DIRECTOR'];

export function totalPagesOf(data) {
  if (!data || !data.size) return 1;
  return Math.max(1, Math.ceil(data.totalElements / data.size));
}

export function fullName(prospect) {
  return `${prospect.apellido}, ${prospect.nombre}`;
}
