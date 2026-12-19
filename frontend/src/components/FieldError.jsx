import { cn } from '@/lib/utils';

export function FieldError({ id, className, children }) {
  if (!children) return null;
  return (
    <p id={id} role="alert" className={cn('text-size-12-5 text-danger', className)}>
      {children}
    </p>
  );
}
