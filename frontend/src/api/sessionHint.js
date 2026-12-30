import { roleToRequest } from '@/api/activeRoleSession';
import { PLATFORM_ROLE, ROLE_ORDER } from '@/lib/activeRole';

const HINT_KEY = 'sessionHint';
const LEGACY_REFRESH_KEY = 'refreshToken';

function safeStorage() {
  try {
    return globalThis.localStorage ?? null;
  } catch {
    return null;
  }
}

export function markSessionActive() {
  const storage = safeStorage();
  if (!storage) return;
  storage.setItem(HINT_KEY, '1');
  storage.removeItem(LEGACY_REFRESH_KEY);
}

export function clearSessionHint() {
  const storage = safeStorage();
  if (!storage) return;
  storage.removeItem(HINT_KEY);
  storage.removeItem(LEGACY_REFRESH_KEY);
}

export function readLegacyRefreshToken() {
  return safeStorage()?.getItem(LEGACY_REFRESH_KEY) ?? null;
}

export function hasSessionHint() {
  const storage = safeStorage();
  if (!storage) return false;
  return storage.getItem(HINT_KEY) === '1' || storage.getItem(LEGACY_REFRESH_KEY) !== null;
}

export function sessionRefreshRequest(accessToken = null) {
  const refreshToken = readLegacyRefreshToken();
  const activeRole = roleToRequest(accessToken, [...ROLE_ORDER, PLATFORM_ROLE]);
  const body = { ...(refreshToken && { refreshToken }), ...(activeRole && { activeRole }) };
  return Object.keys(body).length ? { method: 'POST', body: JSON.stringify(body) } : { method: 'POST' };
}
