const NONCE_META_SELECTOR = 'meta[name="csp-nonce"]';
const UNRESOLVED_TEMPLATE_MARK = '{{';

export function readCspNonce(doc = document) {
  const content = doc.querySelector(NONCE_META_SELECTOR)?.getAttribute('content') ?? '';
  const nonce = content.trim();
  const resolved = nonce !== '' && !nonce.includes(UNRESOLVED_TEMPLATE_MARK);
  return resolved ? nonce : null;
}

export function applyCspNonce(doc = document, target = globalThis) {
  const nonce = readCspNonce(doc);
  if (nonce) {
    target.__webpack_nonce__ = nonce;
  }
  return nonce;
}
