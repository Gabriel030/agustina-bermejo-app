import { RateLimitedError } from '@/api/client';
import { messageForAuthError } from '@/features/identity/lib/loginErrors';

const RATE_LIMIT_MESSAGE = 'Demasiados intentos. Esperá un momento antes de reintentar.';

const PASSKEY_LOGIN_MESSAGES = {
  PASSKEY_CANCELLED: 'Cancelaste el ingreso con huella o rostro. Podés reintentar o usar tu contraseña.',
  PASSKEY_TIMEOUT: 'Se venció el tiempo. Probá de nuevo.',
  PASSKEY_UNSUPPORTED: 'Este dispositivo o esta página no permite el ingreso con huella o rostro. Ingresá con tu contraseña.',
  INVALID_PASSKEY: 'Este dispositivo no tiene activado el ingreso con huella o rostro. Ingresá con tu contraseña y activalo en Mi perfil.',
  PASSKEY_PASSWORD_REQUIRED: 'Por seguridad, ingresá con tu contraseña.',
  PASSKEY_NOT_AVAILABLE: 'El ingreso con huella o rostro no está disponible. Ingresá con tu contraseña.',
};

const SILENT_CODES = new Set(['PASSKEY_ABORTED']);

export function isSilentPasskeyLoginError(error) {
  return SILENT_CODES.has(error?.code);
}

export function passkeyLoginErrorMessage(error) {
  if (error instanceof RateLimitedError) return RATE_LIMIT_MESSAGE;
  return PASSKEY_LOGIN_MESSAGES[error?.code] ?? messageForAuthError(error);
}

export function passkeyLoginErrorTone(error) {
  if (error?.code === 'PASSKEY_CANCELLED') return 'neutral';
  if (error?.code === 'PASSKEY_PASSWORD_REQUIRED') return 'warning';
  return 'danger';
}
