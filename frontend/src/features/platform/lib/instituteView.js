import { describeError } from '@/api/describeError';
import { formatDateTime } from '@/lib/billing';
import { BILLING_CODE, FEATURE_CATALOG } from '@/features/platform/lib/featureCatalog';

export const CONNECTION_STATES = {
  CONNECTED: { label: 'Conectado', tone: 'success' },
  OFFLINE: { label: 'Sin conexión', tone: 'danger' },
  NEVER_CONNECTED: { label: 'Nunca se conectó', tone: 'neutral' },
};

export const CONNECTION_FILTER_OPTIONS = Object.values(CONNECTION_STATES).map((state) => state.label);

export const PLATFORM_BASE_PATH = '/platform_admin';

export const ENVIRONMENT_LABELS = { PROD: 'Producción', DEV: 'Desarrollo' };

const WEB_ADDRESS_PATTERN = /^https?:\/\/\S+$/;
const HOST_LABEL_PATTERN = /^[A-Za-z0-9._-]+$/;

export const HOST_LABEL_MAX_LENGTH = 60;

export function webAddressLine(institute) {
  return institute.hostLabel ? `${institute.webAddress} · ${institute.hostLabel}` : institute.webAddress;
}

export function siblingInstitute(institutes, institute) {
  const name = institute.name.toLowerCase();
  return institutes.find((item) => item.name.toLowerCase() === name && item.environment !== institute.environment) ?? null;
}

export function instituteFormErrors({ name, webAddress, hostLabel }) {
  const errors = {};
  if (!name.trim()) errors.name = 'Ingresá el nombre del instituto.';
  if (!WEB_ADDRESS_PATTERN.test(webAddress.trim())) errors.webAddress = 'Ingresá una dirección que empiece con http:// o https://';
  if (hostLabel.trim() && !HOST_LABEL_PATTERN.test(hostLabel.trim())) errors.hostLabel = 'El servidor solo puede tener letras, números, puntos, guiones y guiones bajos.';
  return errors;
}

export function instituteRequestOf({ name, webAddress, environment, hostLabel }) {
  const request = { name: name.trim(), webAddress: webAddress.trim(), environment };
  const trimmedHostLabel = hostLabel.trim();
  return trimmedHostLabel ? { ...request, hostLabel: trimmedHostLabel } : request;
}

export function connectionOf(institute) {
  return CONNECTION_STATES[institute.connectionState] ?? CONNECTION_STATES.NEVER_CONNECTED;
}

export function moduleLabel(code) {
  return FEATURE_CATALOG[code]?.label ?? 'Módulo sin nombre';
}

export function isBillingModule(code) {
  return code === BILLING_CODE;
}

export function activeModuleLabels(institute) {
  return institute.modules.filter((module) => module.enabled).map((module) => moduleLabel(module.code));
}

export function activeModulesText(institute) {
  const labels = activeModuleLabels(institute);
  return labels.length === 0 ? 'Sin módulos opcionales' : labels.join(' · ');
}

export function pendingText(institute) {
  const count = institute.pendingChanges.length;
  if (count === 0) return 'Sin cambios';
  return count === 1 ? '1 cambio pendiente' : `${count} cambios pendientes`;
}

export function lastSeenText(institute) {
  return institute.lastSeenAt ? formatDateTime(institute.lastSeenAt) : 'Sin comunicación';
}

export function moduleRowsOf(institute) {
  const reported = new Map(institute.modules.map((module) => [module.code, module]));
  const codes = [...new Set([...Object.keys(FEATURE_CATALOG), ...institute.modules.map((module) => module.code)])];
  return codes.map((code) => ({
    code,
    reported: reported.get(code) ?? null,
    enabled: reported.get(code)?.enabled ?? false,
    pending: institute.pendingChanges.find((change) => change.code === code) ?? null,
  }));
}

export const CHANGE_STATUS = {
  PENDING: { label: 'Pendiente', tone: 'warning' },
  APPLIED: { label: 'Aplicado', tone: 'success' },
  REJECTED: { label: 'Rechazado por el instituto', tone: 'danger' },
  SUPERSEDED: { label: 'Reemplazado por otro pedido', tone: 'neutral' },
};

export function instituteErrorMessage(error) {
  return describeError(error, { fallback: 'No pudimos completar la operación. Probá de nuevo.' }).message;
}

export function credentialErrorMessage(error) {
  if (error?.status === 403) return 'No tenés permiso para revocar esta credencial. Verificá tu sesión y la verificación en dos pasos.';
  if (error?.status === 409) return 'Otra persona ya cambió la credencial de este instituto. Recargá la pantalla para ver el estado actual.';
  return instituteErrorMessage(error);
}
