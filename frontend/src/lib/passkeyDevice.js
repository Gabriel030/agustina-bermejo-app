const DEVICE_KEY = 'passkeyDevice';
const OFFER_KEY = 'passkeyOffer';
const PASSWORD_LOGINS_KEY = 'passwordLogins';
const SNOOZE_DAYS = 30;
const LOGINS_BEFORE_OFFER = 2;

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

export function isPasskeyDevice() {
  return read(DEVICE_KEY) !== null;
}

export function markPasskeyDevice(passkeyId = null) {
  write(DEVICE_KEY, { passkeyId: passkeyId ?? read(DEVICE_KEY)?.passkeyId ?? null });
}

export function forgetPasskeyDevice() {
  write(DEVICE_KEY, null);
}

export function forgetPasskeyDeviceIfRemoved(passkeyId, remaining) {
  if (remaining === 0 || read(DEVICE_KEY)?.passkeyId === passkeyId) forgetPasskeyDevice();
}

export function recordPasswordLogin() {
  write(PASSWORD_LOGINS_KEY, Math.min((read(PASSWORD_LOGINS_KEY) ?? 0) + 1, LOGINS_BEFORE_OFFER));
}

export function snoozePasskeyOffer(now = Date.now()) {
  write(OFFER_KEY, { until: now + SNOOZE_DAYS * 24 * 60 * 60 * 1000 });
}

export function dismissPasskeyOfferOnThisDevice() {
  write(OFFER_KEY, { never: true });
}

export function shouldOfferPasskey(now = Date.now()) {
  return (read(PASSWORD_LOGINS_KEY) ?? 0) >= LOGINS_BEFORE_OFFER && canOfferPasskeyAtLogin(now);
}

export function canOfferPasskeyAtLogin(now = Date.now()) {
  if (isPasskeyDevice()) return false;
  const offer = read(OFFER_KEY);
  return !offer?.never && !(offer?.until > now);
}
