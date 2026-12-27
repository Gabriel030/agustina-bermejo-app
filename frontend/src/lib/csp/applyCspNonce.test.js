import { describe, expect, it } from 'vitest';
import { applyCspNonce, readCspNonce } from './applyCspNonce';

function documentWithNonceMeta(content) {
  const doc = document.implementation.createHTMLDocument('csp');
  if (content !== undefined) {
    const meta = doc.createElement('meta');
    meta.setAttribute('name', 'csp-nonce');
    meta.setAttribute('content', content);
    doc.head.appendChild(meta);
  }
  return doc;
}

describe('applyCspNonce', () => {
  it('givenAResolvedNonceMeta_whenApplied_thenTheBundlerNonceGlobalCarriesIt', () => {
    const target = {};

    const nonce = applyCspNonce(documentWithNonceMeta('6f1c2a9e-0d3b-4c1f-9a77-1b2c3d4e5f60'), target);

    expect(nonce).toBe('6f1c2a9e-0d3b-4c1f-9a77-1b2c3d4e5f60');
    expect(target.__webpack_nonce__).toBe('6f1c2a9e-0d3b-4c1f-9a77-1b2c3d4e5f60');
  });

  it('givenNoNonceMeta_whenApplied_thenNothingIsSet', () => {
    const target = {};

    const nonce = applyCspNonce(documentWithNonceMeta(undefined), target);

    expect(nonce).toBeNull();
    expect(target).not.toHaveProperty('__webpack_nonce__');
  });

  it('givenAnUnresolvedCaddyTemplate_whenRead_thenItIsIgnored', () => {
    expect(readCspNonce(documentWithNonceMeta('{{placeholder "http.request.uuid"}}'))).toBeNull();
  });

  it('givenABlankNonce_whenRead_thenItIsIgnored', () => {
    expect(readCspNonce(documentWithNonceMeta('   '))).toBeNull();
  });
});
