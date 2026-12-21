import { useEffect } from 'react';
import { brandingUrl, useBrandingAvailable, useBrandingStamp } from '@/lib/brandingAssets';

function setLink(rel, href, type) {
  let link = document.head.querySelector(`link[rel="${rel}"][data-branding]`);
  if (!link) {
    link = document.createElement('link');
    link.rel = rel;
    link.dataset.branding = 'true';
    document.head.appendChild(link);
  }
  if (type) link.type = type;
  link.href = href;
}

export function useBrandingIcons() {
  const available = useBrandingAvailable('ICON');
  const stamp = useBrandingStamp();
  useEffect(() => {
    if (!available) return;
    setLink('icon', brandingUrl('ICON', { size: 64, stamp }), 'image/png');
    setLink('apple-touch-icon', brandingUrl('ICON', { size: 180, stamp }));
  }, [available, stamp]);
}
