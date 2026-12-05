import { Label } from '@/components/ui/label';
import { Notice } from '@/components/Notice';

export function ExamBoardField({ id, label, optional = false, error, warning, hint, children }) {
  return (
    <div className="flex flex-col gap-1.5">
      <Label htmlFor={id}>
        {label}
        {optional && <span className="font-normal text-ink-faint">(opcional)</span>}
      </Label>
      {children}
      {hint && (
        <p id={`${id}-hint`} className="text-size-12 text-ink-faint">
          {hint}
        </p>
      )}
      {error && (
        <p id={`${id}-error`} role="alert" className="text-size-13 text-danger">
          {error}
        </p>
      )}
      {!error && warning && (
        <Notice tone="warning" id={`${id}-warning`} role="status" className="text-size-13">
          {warning}
        </Notice>
      )}
    </div>
  );
}
