import { REASON_MAX, REASON_MIN } from '@/features/billing';

export { REASON_MAX, REASON_MIN };

export const WHATSAPP_API_CODE = 'WHATSAPP_API';

export const DAILY_LIMIT_MIN = 1;
export const DAILY_LIMIT_MAX = 1000;

const USAGE_LABELS = {
  COLLECTIONS: 'Cobranza',
  ACADEMIC: 'Académico',
  ADMISSION: 'Admisión',
  INSTITUTIONAL: 'Institucional',
};

const TEMPLATE_STATUS = {
  APPROVED: { tone: 'success', label: 'Aprobada' },
  PENDING: { tone: 'warning', label: 'En revisión' },
  REJECTED: { tone: 'danger', label: 'Rechazada' },
};

export function usageLabel(usage) {
  return USAGE_LABELS[usage] ?? 'Sin dato';
}

export function parseDailyLimit(text) {
  const trimmed = String(text).trim();
  if (!/^\d+$/.test(trimmed)) return null;
  const value = Number(trimmed);
  return value >= DAILY_LIMIT_MIN && value <= DAILY_LIMIT_MAX ? value : null;
}

export function dailyLimitProblem(draft) {
  if (draft === null) return null;
  return parseDailyLimit(draft) === null ? `Ingresá un número entero entre ${DAILY_LIMIT_MIN} y ${DAILY_LIMIT_MAX}.` : null;
}

export function pendingDailyLimit(setting, draft) {
  const value = draft === null ? null : parseDailyLimit(draft);
  return value !== null && value !== setting.dailyLimit ? value : null;
}

export function templateStatus(status) {
  return TEMPLATE_STATUS[status] ?? { tone: 'neutral', label: status };
}

export function stateLabel(enabled) {
  return enabled ? 'Activado' : 'Desactivado';
}

export function isUnavailable(setting) {
  return setting.pendingRequirements.length > 0;
}

export function approvedCount(mappings) {
  return mappings.filter((mapping) => mapping.status === 'APPROVED').length;
}

export function templateUsage(mapping) {
  return usageLabel(mapping.usage);
}

export function whatsAppChanges(history) {
  return history.filter((change) => change.code === WHATSAPP_API_CODE);
}

export const DAILY_LIMIT_AUDIT_ACTION = 'WHATSAPP_DAILY_LIMIT_CHANGED';

export function dailyLimitChanges(events) {
  return events.map((event) => ({
    id: `daily-limit-${event.id}`,
    kind: 'dailyLimit',
    before: event.beforeValue,
    after: event.afterValue,
    changedAt: event.occurredAt,
    actor: { fullName: event.actorName },
    reason: event.reason,
  }));
}

export function historyEntries(switchChanges, limitChanges) {
  const switches = switchChanges.map((change) => ({ ...change, kind: 'switch' }));
  return [...switches, ...limitChanges].sort((first, second) => second.changedAt.localeCompare(first.changedAt));
}

export function whatsAppHistory(audit, limitAudit) {
  if (!audit.data) return null;
  const limitChanges = limitAudit.data ? dailyLimitChanges(limitAudit.data.items) : [];
  return historyEntries(whatsAppChanges(audit.data.content), limitChanges);
}

export function buildChangeRows(setting, { toggled, nextDailyLimit }) {
  const next = !setting.enabled;
  const limitChanges = nextDailyLimit !== null;
  return [
    {
      key: 'channel',
      label: 'Envío por WhatsApp',
      today: stateLabel(setting.enabled),
      next: stateLabel(toggled ? next : setting.enabled),
      difference: toggled ? (next ? 'Se activa' : 'Se detienen') : 'Sin cambio',
      unchanged: !toggled,
    },
    {
      key: 'dailyLimit',
      label: 'Tope diario',
      today: String(setting.dailyLimit),
      next: String(limitChanges ? nextDailyLimit : setting.dailyLimit),
      difference: limitChanges ? (nextDailyLimit > setting.dailyLimit ? 'Sube' : 'Baja') : 'Sin cambio',
      unchanged: !limitChanges,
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
  if (error?.code === 'WHATSAPP_DAILY_LIMIT_UNCHANGED') return 'El tope ya tenía ese valor: otra persona lo cambió antes. Recargá para ver cómo quedó.';
  if (error?.code === 'FEATURE_CHANGE_REASON_INVALID') return `El motivo debe tener entre ${REASON_MIN} y ${REASON_MAX} caracteres.`;
  if (error?.status === 403) return 'No tenés permiso para cambiar esta configuración. Consultá con Administración.';
  return error?.message || 'No pudimos guardar el cambio. Probá de nuevo.';
}

export function toDailyLimitRequest(dailyLimit, reason) {
  return { dailyLimit, reason: reason.trim() };
}

export function toWhatsAppChangeRequest(setting, reason) {
  return { enabled: !setting.enabled, reason: reason.trim() };
}
