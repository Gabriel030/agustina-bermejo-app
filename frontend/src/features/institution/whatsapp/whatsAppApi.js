import { REASON_MAX, REASON_MIN } from '@/features/billing';

export { REASON_MAX, REASON_MIN };

export const WHATSAPP_API_CODE = 'WHATSAPP_API';

const LANGUAGE_LABELS = {
  es_AR: 'Español (Argentina)',
  es_ES: 'Español (España)',
  es: 'Español',
  en_US: 'Inglés (Estados Unidos)',
  pt_BR: 'Portugués (Brasil)',
};

const TEMPLATE_STATUS = {
  APPROVED: { tone: 'success', label: 'Aprobada' },
  PENDING: { tone: 'warning', label: 'En revisión' },
  REJECTED: { tone: 'danger', label: 'Rechazada' },
};

export function languageLabel(code) {
  return LANGUAGE_LABELS[code] ?? code;
}

export function templateStatus(status) {
  return TEMPLATE_STATUS[status] ?? { tone: 'neutral', label: status };
}

export function stateLabel(enabled) {
  return enabled ? 'Encendido' : 'Apagado';
}

export function isUnavailable(setting) {
  return setting.pendingRequirements.length > 0;
}

export function approvedCount(mappings) {
  return mappings.filter((mapping) => mapping.status === 'APPROVED').length;
}

export function templateTitle(mapping, messageTemplates) {
  const template = messageTemplates?.find((candidate) => candidate.id === mapping.messageTemplateId);
  return template?.name || `Mensaje #${mapping.messageTemplateId}`;
}

export function whatsAppChanges(history) {
  return history.filter((change) => change.code === WHATSAPP_API_CODE);
}

export function buildChangeRows(setting) {
  const next = !setting.enabled;
  return [
    {
      key: 'channel',
      label: 'Envío por WhatsApp',
      today: stateLabel(setting.enabled),
      next: stateLabel(next),
      difference: next ? 'Se activa' : 'Se detienen los envíos',
      unchanged: false,
    },
    {
      key: 'dailyLimit',
      label: 'Tope diario',
      today: String(setting.dailyLimit),
      next: String(setting.dailyLimit),
      difference: 'Sin cambio',
      unchanged: true,
    },
  ];
}

export function isAlreadyInRequestedState(error) {
  return error?.status === 409 && error.code === 'INSTITUTE_SETTING_ALREADY_IN_REQUESTED_STATE';
}

export function isProviderNotConfigured(error) {
  return error?.status === 409 && error.code === 'WHATSAPP_PROVIDER_NOT_CONFIGURED';
}

export function isPermanentFailure(error) {
  return isProviderNotConfigured(error) || error?.status === 403;
}

export function whatsAppErrorMessage(error) {
  if (isAlreadyInRequestedState(error)) return 'Ya estaba en ese estado: otra persona lo cambió antes. Recargá para ver cómo quedó; tu motivo se conserva.';
  if (isProviderNotConfigured(error)) return 'El proveedor de WhatsApp todavía no está configurado, por eso no se puede habilitar el canal.';
  if (error?.code === 'FEATURE_CHANGE_REASON_INVALID') return `El motivo debe tener entre ${REASON_MIN} y ${REASON_MAX} caracteres.`;
  if (error?.status === 403) return 'No tenés permiso para cambiar esta configuración. Consultá con Administración.';
  return error?.message || 'No pudimos guardar el cambio. Probá de nuevo.';
}

export function toWhatsAppChangeRequest(setting, reason) {
  return { enabled: !setting.enabled, reason: reason.trim() };
}
