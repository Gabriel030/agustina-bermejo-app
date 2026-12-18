import { useEffect, useState } from 'react';
import { Skeleton } from '@/components/Skeleton';

export function MfaQrCode({ value }) {
  const [source, setSource] = useState(null);

  useEffect(() => {
    let active = true;
    import('qrcode')
      .then((module) => module.toDataURL(value, { margin: 2, width: 192 }))
      .then((url) => {
        if (active) setSource(url);
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [value]);

  if (!source) return <Skeleton className="size-48" aria-label="Generando el código QR" />;
  return <img src={source} alt="Código QR para activar la verificación en dos pasos" className="size-48 border border-border" />;
}
