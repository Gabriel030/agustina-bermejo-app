import { useEffect, useState, useSyncExternalStore } from 'react';
import { API_BASE_URL } from '@/api/client';

let stamp = 0;
const listeners = new Set();

export function bumpBrandingStamp() {
  stamp = Date.now();
  listeners.forEach((listener) => listener());
}

function subscribe(listener) {
  listeners.add(listener);
  return () => listeners.delete(listener);
}

export function useBrandingStamp() {
  return useSyncExternalStore(subscribe, () => stamp);
}

export function brandingUrl(kind, { size, stamp: version } = {}) {
  const params = new URLSearchParams();
  if (version) params.set('v', version);
  if (size) params.set('size', size);
  const query = params.toString();
  return `${API_BASE_URL}/institution/branding/${kind}${query ? `?${query}` : ''}`;
}

export function useBrandingAvailable(kind) {
  const version = useBrandingStamp();
  const url = brandingUrl(kind, { stamp: version });
  const [state, setState] = useState({ url: null, ok: false });
  useEffect(() => {
    if (typeof Image === 'undefined') return undefined;
    let cancelled = false;
    const probe = new Image();
    probe.onload = () => !cancelled && setState({ url, ok: true });
    probe.onerror = () => !cancelled && setState({ url, ok: false });
    probe.src = url;
    return () => {
      cancelled = true;
    };
  }, [url]);
  return state.url === url ? state.ok : false;
}
