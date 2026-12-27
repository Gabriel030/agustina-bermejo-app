import { useId } from 'react';
import { Label } from '@/components/ui/label';

export function ReportFilterField({ label, children }) {
  const id = useId();
  return (
    <div className="flex min-w-0 flex-col gap-1.5">
      <Label htmlFor={id} className="text-size-13 font-semibold text-ink-soft">
        {label}
      </Label>
      {children(id)}
    </div>
  );
}
