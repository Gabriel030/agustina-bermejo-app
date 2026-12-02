import { Label } from '@/components/ui/label';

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
        <p id={`${id}-warning`} role="status" className="rounded-lg bg-warning-bg px-2.5 py-1.5 text-size-13 text-ink">
          {warning}
        </p>
      )}
    </div>
  );
}
