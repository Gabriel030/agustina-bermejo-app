import { Lock } from 'lucide-react';
import { Notice } from '@/components/Notice';
import { cn } from '@/lib/utils';

export function ReadOnlyNotice({ children, className, ...props }) {
  return (
    <Notice tone="neutral" className={cn('flex items-start gap-2', className)} {...props}>
      <Lock className="mt-0.5 size-3.5 shrink-0" aria-hidden="true" />
      <span>
        <b className="font-bold">Solo lectura.</b> {children}
      </span>
    </Notice>
  );
}
