import { afterEach, describe, expect, it, vi } from 'vitest';
import { base64UrlToBuffer, bufferToBase64Url, createPasskeyCredential, isPasskeySupported, suggestPasskeyDeviceName } from '@/features/identity/lib/passkeyBrowser';

const publicKey = { challenge: 'AQID', user: { id: 'BAUG', name: 'a', displayName: 'a' }, excludeCredentials: [{ type: 'public-key', id: 'Bwg' }] };

function stubSupport(create) {
  vi.stubGlobal('isSecureContext', true);
  vi.stubGlobal('PublicKeyCredential', function PublicKeyCredential() {});
  Object.defineProperty(navigator, 'credentials', { value: { create }, configurable: true });
}

afterEach(() => {
  vi.unstubAllGlobals();
  vi.useRealTimers();
});

describe('passkeyBrowser', () => {
  it('roundTripsBase64UrlWithoutPaddingOrUnsafeCharacters', () => {
    const bytes = new Uint8Array([251, 255, 254, 1, 2]);
    const encoded = bufferToBase64Url(bytes.buffer);
    expect(encoded).toBe('-__-AQI');
    expect(Array.from(new Uint8Array(base64UrlToBuffer(encoded)))).toEqual(Array.from(bytes));
  });

  it('reportsUnsupportedWithoutSecureContext', () => {
    vi.stubGlobal('isSecureContext', false);
    vi.stubGlobal('PublicKeyCredential', function PublicKeyCredential() {});
    expect(isPasskeySupported()).toBe(false);
  });

  it('convertsOptionsAndSerializesTheCreatedCredential', async () => {
    const create = vi.fn().mockResolvedValue({
      id: 'abc',
      rawId: new Uint8Array([1]).buffer,
      type: 'public-key',
      authenticatorAttachment: 'platform',
      getClientExtensionResults: () => ({}),
      response: { clientDataJSON: new Uint8Array([2]).buffer, attestationObject: new Uint8Array([3]).buffer, getTransports: () => ['internal'] },
    });
    stubSupport(create);
    const result = await createPasskeyCredential(publicKey);
    const sent = create.mock.calls[0][0].publicKey;
    expect(sent.challenge).toBeInstanceOf(ArrayBuffer);
    expect(sent.excludeCredentials[0].id).toBeInstanceOf(ArrayBuffer);
    expect(result).toMatchObject({ id: 'abc', rawId: 'AQ', response: { clientDataJSON: 'Ag', attestationObject: 'Aw', transports: ['internal'] } });
  });

  it.each([
    ['NotAllowedError', 'PASSKEY_CANCELLED'],
    ['InvalidStateError', 'PASSKEY_ALREADY_REGISTERED'],
    ['NotSupportedError', 'PASSKEY_UNSUPPORTED'],
  ])('maps %s to %s', async (name, code) => {
    stubSupport(vi.fn().mockRejectedValue(Object.assign(new Error(name), { name })));
    await expect(createPasskeyCredential(publicKey)).rejects.toMatchObject({ code });
  });

  it('mapsAbortByTimeoutToTimeoutError', async () => {
    stubSupport(vi.fn((options) => new Promise((_, reject) => options.signal.addEventListener('abort', () => reject(Object.assign(new Error('x'), { name: 'AbortError' }))))));
    await expect(createPasskeyCredential(publicKey, { timeoutMs: 5 })).rejects.toMatchObject({ code: 'PASSKEY_TIMEOUT' });
  });

  it('suggestsNameFromBrowserAndSystem', () => {
    expect(suggestPasskeyDeviceName('Mozilla/5.0 (Linux; Android 14) Chrome/120 Mobile Safari/537.36')).toBe('Chrome en Android');
  });
});
