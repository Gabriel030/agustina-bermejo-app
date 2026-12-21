export const EMPTY_ADMIN = { firstName: '', lastName: '', email: '', documentType: 'DNI', documentNumber: '' };

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

export function validateAdmin(admin) {
  const errors = {};
  if (!admin.firstName.trim()) errors.firstName = 'Ingresá el nombre.';
  if (!admin.lastName.trim()) errors.lastName = 'Ingresá el apellido.';
  if (!EMAIL_PATTERN.test(admin.email.trim())) errors.email = 'Ingresá un mail válido.';
  if (!admin.documentNumber.trim()) errors.documentNumber = 'Ingresá el número de documento.';
  return errors;
}

export function adminRequestOf(admin) {
  return {
    firstName: admin.firstName.trim(),
    lastName: admin.lastName.trim(),
    email: admin.email.trim(),
    documentType: admin.documentType,
    documentNumber: admin.documentNumber.trim(),
  };
}

export const COMMAND_TYPE_LABEL = {
  CREATE: 'Alta de ADMIN',
  DEACTIVATE: 'Baja de ADMIN',
  RESEND_ACCESS: 'Reenvío de acceso',
};

export const COMMAND_STATUS = {
  PENDING: { label: 'Cambio pendiente', tone: 'warning' },
  APPLIED: { label: 'Aplicado', tone: 'success' },
  REJECTED: { label: 'Rechazado por el instituto', tone: 'danger' },
};

export const REJECTION_MESSAGE = {
  EMAIL_IN_USE: 'Ese mail ya lo usa otra persona del instituto.',
  DOCUMENT_IN_USE: 'Ese documento ya está cargado en el instituto.',
  ADMIN_NOT_FOUND: 'El ADMIN ya no existe en el instituto.',
  LAST_ACTIVE_ADMIN: 'Era el único ADMIN activo del instituto.',
  INVALID_COMMAND: 'El pedido no es válido.',
};

export function rejectionText(code) {
  return REJECTION_MESSAGE[code] ?? 'El instituto no pudo aplicarlo.';
}
