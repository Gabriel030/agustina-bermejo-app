import { RateLimitedError } from '@/api/client';
import { describeError } from '@/api/describeError';
import { GENERIC_ERROR_MESSAGE } from '@/features/identity/lib/loginErrors';

export const DEFAULT_MFA_LOCK_SECONDS = 900;

export function mfaErrorMessage(error) {
  return describeError(error, { fallback: GENERIC_ERROR_MESSAGE }).message;
}

export function mfaLockSeconds(error) {
  if (error instanceof RateLimitedError) return error.retryAfterSeconds ?? DEFAULT_MFA_LOCK_SECONDS;
  if (error?.code === 'MFA_TEMPORARILY_LOCKED') return DEFAULT_MFA_LOCK_SECONDS;
  return 0;
}

export function isChallengeExpired(error) {
  return error?.code === 'INVALID_MFA_CHALLENGE';
}

export function formatCountdown(totalSeconds) {
  const minutes = Math.floor(totalSeconds / 60);
  const seconds = totalSeconds % 60;
  return `${String(minutes).padStart(2, '0')}:${String(seconds).padStart(2, '0')}`;
}
