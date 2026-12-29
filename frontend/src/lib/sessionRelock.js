const PROFILE_KEY = 'relockProfile';
const SEEN_KEY = 'relockSeenAt';
const TAB_KEY = 'relockTab';

export const RELOCK_AFTER_HIDDEN_MS = 5 * 60 * 1000;
export const RELOCK_HEARTBEAT_MS = 30 * 1000;

function read(key) {
  try {
    return JSON.parse(localStorage.getItem(key));
  } catch {
    return null;
  }
}

function write(key, value) {
  try {
    if (value === null) localStorage.removeItem(key);
    else localStorage.setItem(key, JSON.stringify(value));
  } catch {
    return;
  }
}

export function readRelockProfile() {
  return read(PROFILE_KEY);
}

export function hasTabMarker() {
  try {
    return sessionStorage.getItem(TAB_KEY) === '1';
  } catch {
    return false;
  }
}

export function touchRelockSeen(now = Date.now()) {
  write(SEEN_KEY, now);
}

export function confirmRelockTab(now = Date.now()) {
  try {
    sessionStorage.setItem(TAB_KEY, '1');
  } catch {
    return;
  }
  touchRelockSeen(now);
}

export function rememberRelockProfile(perfil) {
  const previous = readRelockProfile();
  write(PROFILE_KEY, {
    name: [perfil?.nombre, perfil?.apellido].filter(Boolean).join(' '),
    role: perfil?.roles?.[0] ?? null,
    locked: previous?.locked === true,
  });
}

export function markRelockLocked(locked) {
  write(PROFILE_KEY, { ...readRelockProfile(), locked });
}

export function isRelockMarkedLocked() {
  return readRelockProfile()?.locked === true;
}

export function forgetRelock() {
  write(PROFILE_KEY, null);
  write(SEEN_KEY, null);
}

export function isHiddenTooLong(now = Date.now()) {
  const seenAt = read(SEEN_KEY);
  return typeof seenAt === 'number' && now - seenAt >= RELOCK_AFTER_HIDDEN_MS;
}

export function isRelockDue(now = Date.now()) {
  if (!readRelockProfile()) return false;
  return isRelockMarkedLocked() || !hasTabMarker() || isHiddenTooLong(now);
}
