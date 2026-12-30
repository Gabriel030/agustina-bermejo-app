import { useState } from 'react';
import { offeringImageSrc } from '@/lib/offeringImage';
import { cn } from '@/lib/utils';

export function OfferingImage({ imageUrl, className, fallback = null }) {
  const [failedUrl, setFailedUrl] = useState(null);
  if (!imageUrl || failedUrl === imageUrl) return fallback;
  return (
    <img
      src={offeringImageSrc(imageUrl)}
      alt=""
      loading="lazy"
      data-testid="offering-image"
      onError={() => setFailedUrl(imageUrl)}
      className={cn('aspect-video w-full object-cover', className)}
    />
  );
}
