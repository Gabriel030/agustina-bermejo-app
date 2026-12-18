import { OptionalMark } from '@/components/OptionalMark';
import { Label } from '@/components/ui/label';
import { cn } from '@/lib/utils';

export function FormField({ id, label, optional, error, hint, className, children }) {
  return (
    <div className={cn('flex flex-col gap-1.5', className)}>
      <Label htmlFor={id}>
        {label}
        {optional && <OptionalMark />}
      </Label>
      {children}
      {error ? (
        <p id={`${id}-error`} className="text-xs font-semibold text-danger">{error}</p>
      ) : (
        hint && <p className="text-xs text-ink-faint">{hint}</p>
      )}
    </div>
  );
}
