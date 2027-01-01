import { z } from 'zod';

export const CHANNEL_LABELS = { EMAIL: 'Correo', WHATSAPP_LINK: 'WhatsApp manual', WHATSAPP_API: 'WhatsApp (automático)' };

export const WHATSAPP_API_CHANNEL = 'WHATSAPP_API';

export const EXCLUSION_REASON_LABELS = {
  NO_VERIFIED_EMAIL: 'Correo sin verificar',
  OPTED_OUT: 'Dado de baja',
  NO_CONSENT: 'Sin consentimiento',
  NO_VALID_PHONE: 'Teléfono inválido',
  NO_CHANNEL_ADDRESS: 'Sin dato de contacto',
  MISSING_TEMPLATE_VARIABLE: 'Falta un dato del mensaje',
};

export const ENROLLMENT_STATUS_LABELS = {
  IN_COURSE: 'Cursando',
  REGULAR: 'Cursada regular',
  GRADUATED: 'Egresado',
  WITHDRAWN: 'De baja',
};

const STAFF_AUDIENCE_LABELS = {
  DIRECTOR: 'ADMIN',
  ADMINISTRATIVO: 'Administración',
  PRECEPTOR: 'Preceptoría',
  DOCENTE: 'Docencia',
};

export function staffAudienceOptions(customRoles = []) {
  const custom = customRoles.filter((role) => role.staff).map((role) => [role.code, role.label]);
  return [...Object.entries(STAFF_AUDIENCE_LABELS), ...custom];
}

export const CAMPAIGN_STATUS_LABELS = { ACTIVE: 'Activa', DRAFT: 'Borrador' };

export const CAMPAIGN_FILTER_RULES_HINT = 'Solo campañas en borrador o activas, con interesados atribuidos por comunicación.';

export const CAMPAIGN_FILTER_LOADING_REASON = 'Cargando campañas…';

export const CAMPAIGN_FILTER_EMPTY_REASON = 'No hay campañas vigentes para filtrar.';

export const CAMPAIGN_FILTER_ERROR_REASON = 'No pudimos cargar las campañas.';

export const CAMPAIGN_WITHOUT_RECIPIENTS_NOTICE_ID = 'broadcast-campaign-without-recipients';

export const CAMPAIGN_WITHOUT_RECIPIENTS_TEXT = 'Esta campaña todavía no tiene interesados atribuidos por comunicación.';

export const TEMPLATE_VARIABLES = ['nombre', 'apellido', 'carrera', 'materia', 'comision', 'institucion', 'linkBaja'];

export const INITIAL_WIZARD_STATE = {
  step: 1,
  name: '',
  channel: 'EMAIL',
  criteria: {
    programIds: [],
    subjectId: null,
    statuses: [],
    overdueDebt: false,
    staffRoles: [],
    campaignId: null,
  },
  excludeMissingVariables: false,
  templateId: null,
  subject: '',
  bodyText: '',
};

export const SEGMENT_SPEC_VERSION = 1;

export function toSegmentSpec(criteria, catalogKeys) {
  const spec = [];
  criteria.programIds.forEach((id) => spec.push({ key: 'PROGRAM', value: String(id) }));
  if (criteria.subjectId) spec.push({ key: 'SUBJECT', value: String(criteria.subjectId) });
  criteria.statuses.forEach((status) => spec.push({ key: 'ENROLLMENT_STATUS', value: status }));
  if (criteria.overdueDebt && catalogKeys.includes('OVERDUE_DEBT')) spec.push({ key: 'OVERDUE_DEBT', value: '' });
  criteria.staffRoles.forEach((role) => spec.push({ key: 'STAFF_ROLE', value: role }));
  if (criteria.campaignId != null && catalogKeys.includes('CAMPAIGN')) spec.push({ key: 'CAMPAIGN', value: String(criteria.campaignId) });
  return { version: SEGMENT_SPEC_VERSION, quantifier: 'ALL', criteria: spec };
}

export function campaignFilterOptions(campaigns) {
  return campaigns.map((campaign) => ({
    value: campaign.id,
    label: `${campaign.name} · ${CAMPAIGN_STATUS_LABELS[campaign.status]}`,
  }));
}

export function campaignHasNoRecipients(criteria, catalogKeys, preview) {
  return criteria.campaignId != null && catalogKeys.includes('CAMPAIGN') && preview?.total === 0;
}

export function findUnknownVariables(text) {
  const used = [...text.matchAll(/\{\{\s*(\w+)\s*\}\}/g)].map((match) => match[1]);
  return [...new Set(used.filter((name) => !TEMPLATE_VARIABLES.includes(name)))];
}

export const messageSchema = z
  .object({
    channel: z.string(),
    subject: z.string().max(300, 'El asunto admite hasta 300 caracteres.'),
    bodyText: z.string().trim().min(1, 'Escribí el cuerpo del mensaje.').max(5000, 'El cuerpo admite hasta 5000 caracteres.'),
  })
  .superRefine((value, ctx) => {
    if (value.channel === 'EMAIL' && !value.subject.trim()) {
      ctx.addIssue({ code: 'custom', path: ['subject'], message: 'El asunto es obligatorio en los correos.' });
    }
    const unknown = findUnknownVariables(`${value.subject} ${value.bodyText}`);
    if (unknown.length) {
      ctx.addIssue({ code: 'custom', path: ['bodyText'], message: `La variable {{${unknown[0]}}} no existe.` });
    }
  });

export function validateMessage(state) {
  const result = messageSchema.safeParse(state);
  if (result.success) return {};
  return Object.fromEntries(result.error.issues.map((issue) => [issue.path[0], issue.message]));
}

const draftKey = (userId) => `broadcast-draft:${userId}`;

export function loadDraft(userId) {
  try {
    const raw = window.localStorage.getItem(draftKey(userId));
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

export function saveDraft(userId, state) {
  try {
    window.localStorage.setItem(draftKey(userId), JSON.stringify(state));
  } catch {
    return;
  }
}

export function clearDraft(userId) {
  try {
    window.localStorage.removeItem(draftKey(userId));
  } catch {
    return;
  }
}

export const DAILY_EMAIL_CAPACITY = 200;

export function estimateSendingDays(recipients) {
  return Math.max(1, Math.ceil(recipients / DAILY_EMAIL_CAPACITY));
}

export function buildCreatePayload(state, segmentSpec) {
  const base = {
    name: state.name.trim(),
    channel: state.channel,
    category: 'INSTITUTIONAL',
    segmentSpec,
  };
  if (state.templateId != null) return { ...base, templateId: state.templateId };
  return { ...base, subject: state.subject, bodyText: state.bodyText };
}
