import { cn } from '@/lib/utils';

export function PageTitle({ className, children, ...props }) {
  return (
    <h1 className={cn('font-heading text-size-page-title font-bold tracking-tight text-ink', className)} {...props}>
      {children}
    </h1>
  );
}
