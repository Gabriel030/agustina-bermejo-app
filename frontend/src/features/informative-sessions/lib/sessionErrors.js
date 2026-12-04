import { NetworkError } from '@/api/client';
import { describeError } from '@/api/describeError';

export const FORBIDDEN_SESSION_MESSAGE = 'No tenés permiso para gestionar reuniones. Tus datos siguen acá; consultá con Administración.';
export const SAVE_FAILED_MESSAGE = 'No pudimos guardar. Probá de nuevo.';
export const CANCEL_FAILED_MESSAGE = 'No pudimos cancelar. Probá de nuevo.';

export function describeMutationFailure(error, fallback) {
  if (error?.status === 403) return FORBIDDEN_SESSION_MESSAGE;
  if (error instanceof NetworkError || !error?.status) return fallback;
  return describeError(error, { fallback }).message;
}
