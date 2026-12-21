export const PASSKEY_CREATION_TIMEOUT_MS = 120000;

export class PasskeyBrowserError extends Error {
  constructor(code) {
    super(code);
    this.name = 'PasskeyBrowserError';
    this.code = code;
  }
}

export function isPasskeySupported() {
  return typeof window !== 'undefined' && window.isSecureContext === true && typeof window.PublicKeyCredential !== 'undefined';
}

export function base64UrlToBuffer(value) {
  const base64 = value.replace(/-/g, '+').replace(/_/g, '/');
  const padded = base64 + '='.repeat((4 - (base64.length % 4)) % 4);
  const binary = atob(padded);
  const bytes = new Uint8Array(binary.length);
  for (let index = 0; index < binary.length; index += 1) bytes[index] = binary.charCodeAt(index);
  return bytes.buffer;
}

export function bufferToBase64Url(buffer) {
  const bytes = new Uint8Array(buffer);
  let binary = '';
  for (let index = 0; index < bytes.length; index += 1) binary += String.fromCharCode(bytes[index]);
  return btoa(binary).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
}

function toCreationOptions(publicKey) {
  return {
    ...publicKey,
    challenge: base64UrlToBuffer(publicKey.challenge),
    user: { ...publicKey.user, id: base64UrlToBuffer(publicKey.user.id) },
    excludeCredentials: (publicKey.excludeCredentials ?? []).map((descriptor) => ({ ...descriptor, id: base64UrlToBuffer(descriptor.id) })),
  };
}

function toRegistrationResponseJson(credential) {
  const response = credential.response;
  return {
    id: credential.id,
    rawId: bufferToBase64Url(credential.rawId),
    type: credential.type,
    authenticatorAttachment: credential.authenticatorAttachment ?? undefined,
    clientExtensionResults: credential.getClientExtensionResults?.() ?? {},
    response: {
      clientDataJSON: bufferToBase64Url(response.clientDataJSON),
      attestationObject: bufferToBase64Url(response.attestationObject),
      transports: response.getTransports?.() ?? [],
    },
  };
}

export async function createPasskeyCredential(publicKey, { timeoutMs = PASSKEY_CREATION_TIMEOUT_MS } = {}) {
  if (!isPasskeySupported() || !navigator.credentials?.create) throw new PasskeyBrowserError('PASSKEY_UNSUPPORTED');
  const controller = new AbortController();
  let timedOut = false;
  const timer = setTimeout(() => {
    timedOut = true;
    controller.abort();
  }, timeoutMs);
  try {
    const credential = await navigator.credentials.create({ publicKey: toCreationOptions(publicKey), signal: controller.signal });
    if (!credential) throw new PasskeyBrowserError('PASSKEY_CANCELLED');
    return toRegistrationResponseJson(credential);
  } catch (error) {
    if (error instanceof PasskeyBrowserError) throw error;
    if (timedOut) throw new PasskeyBrowserError('PASSKEY_TIMEOUT');
    if (error?.name === 'InvalidStateError') throw new PasskeyBrowserError('PASSKEY_ALREADY_REGISTERED');
    if (error?.name === 'NotAllowedError' || error?.name === 'AbortError') throw new PasskeyBrowserError('PASSKEY_CANCELLED');
    if (error?.name === 'NotSupportedError' || error?.name === 'SecurityError') throw new PasskeyBrowserError('PASSKEY_UNSUPPORTED');
    throw error;
  } finally {
    clearTimeout(timer);
  }
}

function toRequestOptions(publicKey) {
  return {
    ...publicKey,
    challenge: base64UrlToBuffer(publicKey.challenge),
    allowCredentials: (publicKey.allowCredentials ?? []).map((descriptor) => ({ ...descriptor, id: base64UrlToBuffer(descriptor.id) })),
  };
}

function toAssertionResponseJson(credential) {
  const response = credential.response;
  return {
    id: credential.id,
    rawId: bufferToBase64Url(credential.rawId),
    type: credential.type,
    authenticatorAttachment: credential.authenticatorAttachment ?? undefined,
    clientExtensionResults: credential.getClientExtensionResults?.() ?? {},
    response: {
      clientDataJSON: bufferToBase64Url(response.clientDataJSON),
      authenticatorData: bufferToBase64Url(response.authenticatorData),
      signature: bufferToBase64Url(response.signature),
      userHandle: response.userHandle ? bufferToBase64Url(response.userHandle) : undefined,
    },
  };
}

export async function isPasskeyConditionalLoginAvailable() {
  if (!isPasskeySupported() || typeof window.PublicKeyCredential.isConditionalMediationAvailable !== 'function') return false;
  try {
    return (await window.PublicKeyCredential.isConditionalMediationAvailable()) === true;
  } catch {
    return false;
  }
}

export async function getPasskeyAssertion(publicKey, { mediation, signal, timeoutMs = PASSKEY_CREATION_TIMEOUT_MS } = {}) {
  if (!isPasskeySupported() || !navigator.credentials?.get) throw new PasskeyBrowserError('PASSKEY_UNSUPPORTED');
  const controller = new AbortController();
  let timedOut = false;
  const abortFromCaller = () => controller.abort();
  signal?.addEventListener('abort', abortFromCaller);
  const timer = mediation === 'conditional'
    ? null
    : setTimeout(() => {
        timedOut = true;
        controller.abort();
      }, timeoutMs);
  try {
    const credential = await navigator.credentials.get({ publicKey: toRequestOptions(publicKey), mediation, signal: controller.signal });
    if (!credential) throw new PasskeyBrowserError('PASSKEY_CANCELLED');
    return toAssertionResponseJson(credential);
  } catch (error) {
    if (error instanceof PasskeyBrowserError) throw error;
    if (signal?.aborted) throw new PasskeyBrowserError('PASSKEY_ABORTED');
    if (timedOut) throw new PasskeyBrowserError('PASSKEY_TIMEOUT');
    if (error?.name === 'NotAllowedError' || error?.name === 'AbortError') throw new PasskeyBrowserError('PASSKEY_CANCELLED');
    if (error?.name === 'NotSupportedError' || error?.name === 'SecurityError') throw new PasskeyBrowserError('PASSKEY_UNSUPPORTED');
    throw error;
  } finally {
    if (timer) clearTimeout(timer);
    signal?.removeEventListener('abort', abortFromCaller);
  }
}

export function suggestPasskeyDeviceName(userAgent = typeof navigator === 'undefined' ? '' : navigator.userAgent) {
  const browser = /Edg\//.test(userAgent) ? 'Edge' : /Firefox\//.test(userAgent) ? 'Firefox' : /Chrome\//.test(userAgent) ? 'Chrome' : /Safari\//.test(userAgent) ? 'Safari' : 'Navegador';
  const system = /Android/.test(userAgent)
    ? 'Android'
    : /iPhone|iPad|iPod/.test(userAgent)
      ? 'iPhone'
      : /Mac OS X|Macintosh/.test(userAgent)
        ? 'Mac'
        : /Windows/.test(userAgent)
          ? 'Windows'
          : /Linux/.test(userAgent)
            ? 'Linux'
            : null;
  return system ? `${browser} en ${system}` : browser;
}
