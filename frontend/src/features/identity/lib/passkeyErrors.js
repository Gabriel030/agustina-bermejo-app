import { RateLimitedError } from '@/api/client';
import { describeError } from '@/api/describeError';
import { GENERIC_ERROR_MESSAGE } from '@/features/identity/lib/loginErrors';

const RATE_LIMIT_MESSAGE = 'Demasiados intentos. Esperá un momento antes de reintentar.';

const PASSKEY_MESSAGES = {
  PASSKEY_CANCELLED: 'Cancelaste la confirmación. Podés reintentar.',
  PASSKEY_TIMEOUT: 'Se venció el tiempo. Probá de nuevo.',
  PASSKEY_UNSUPPORTED: 'Este dispositivo o esta página no permite el ingreso con huella.',
  INVALID_CURRENT_PASSWORD: 'La contraseña no es correcta.',
  PASSWORD_CHANGE_REQUIRED: 'Primero cambiá tu contraseña temporal. Después vas a poder activar la huella.',
};

const NEUTRAL_CODES = new Set(['PASSKEY_CANCELLED']);
const WARNING_CODES = new Set(['PASSKEY_ALREADY_REGISTERED', 'PASSKEY_LIMIT_REACHED', 'PASSWORD_CHANGE_REQUIRED']);
const NON_RETRYABLE_CODES = new Set(['PASSKEY_ALREADY_REGISTERED', 'PASSKEY_LIMIT_REACHED', 'PASSKEY_UNSUPPORTED', 'PASSWORD_CHANGE_REQUIRED']);

export function passkeyErrorMessage(error) {
  if (error instanceof RateLimitedError) return RATE_LIMIT_MESSAGE;
  const override = PASSKEY_MESSAGES[error?.code];
  if (override) return override;
  return describeError(error, { fallback: GENERIC_ERROR_MESSAGE }).message;
}

export function passkeyErrorTone(error) {
  if (NEUTRAL_CODES.has(error?.code)) return 'neutral';
  if (WARNING_CODES.has(error?.code)) return 'warning';
  return 'danger';
}

export function isPasskeyRetryable(error) {
  return !NON_RETRYABLE_CODES.has(error?.code);
}

export function isPasswordChangeRequired(error) {
  return error?.code === 'PASSWORD_CHANGE_REQUIRED';
}

export function isPasskeyLimitReached(error) {
  return error?.code === 'PASSKEY_LIMIT_REACHED';
}

export function isPasskeyChallengeExpired(error) {
  return error?.code === 'INVALID_PASSKEY_CHALLENGE';
}
