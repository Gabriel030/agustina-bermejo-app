import { BRANDING_SLOTS } from '@/lib/brandingSlots';

const SLOT_TEXT = {
  LIGHT: { title: 'Logo principal', subtitle: 'Para fondo claro', removable: false },
  DARK: { title: 'Logo oscuro', subtitle: 'Para fondo oscuro, opcional', removable: true },
  ICON: { title: 'Ícono de la app', subtitle: 'PWA y pestaña', removable: false },
};

const ICON_SAFE_AREA = ' Dejá el dibujo dentro del 80 % central: Android lo recorta.';

export const INSTITUTE_BRANDING_SLOTS = BRANDING_SLOTS.map((slot) => ({
  ...slot,
  ...SLOT_TEXT[slot.kind],
  hint: slot.kind === 'ICON' ? `${slot.hint}${ICON_SAFE_AREA}` : slot.hint,
}));

export const DARK_LOGO_FALLBACK = 'Sin logo oscuro, el instituto usa el principal';

export const BRANDING_STATE = {
  NONE: { label: 'Sin pedidos', tone: 'neutral' },
  PENDING: { label: 'Cambio pendiente', tone: 'warning' },
  APPLIED: { label: 'Aplicado', tone: 'success' },
  REJECTED: { label: 'Rechazado', tone: 'danger' },
};

export const BRANDING_ACTION_LABEL = {
  SET: 'Se pidió un archivo nuevo',
  REMOVE: 'Se pidió quitar',
};

const REJECTION_MESSAGE = {
  INVALID_IMAGE: 'El instituto no pudo leer la imagen. Probá con otro archivo.',
  INVALID_COMMAND: 'El pedido no es válido.',
};

export function brandingRejectionText(code) {
  return REJECTION_MESSAGE[code] ?? 'El instituto no pudo aplicarlo.';
}

export function brandingStateOf(kinds, kind) {
  return kinds.find((entry) => entry.kind === kind) ?? { kind, state: 'NONE' };
}
