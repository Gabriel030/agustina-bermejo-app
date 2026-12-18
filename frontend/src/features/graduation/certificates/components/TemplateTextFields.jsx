import { InfoTip } from '@/components/InfoTip';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Textarea } from '@/components/ui/textarea';
import { cn } from '@/lib/utils';
import { REQUIRED_MESSAGE, fieldError, markersOf, textFieldsOf } from '@/features/graduation/certificates/lib/certificateTemplate';

export function TemplateTextFields({ templateKey, allowedMarkers, form, readOnly, showRequired, onChange }) {
  const markers = markersOf(templateKey, allowedMarkers);
  const fields = textFieldsOf(templateKey);
  const markerHost = (fields.find((field) => field.multiline) ?? fields[0]).name;
  return (
    <div className="flex flex-col gap-4">
      {fields.map((field) => {
        const value = form[field.name];
        const trimmed = value.trim();
        const requiredMissing = field.required && trimmed === '';
        const error = requiredMissing ? (showRequired ? REQUIRED_MESSAGE : null) : fieldError(field, trimmed, markers);
        const errorId = `${field.name}-error`;
        const Control = field.multiline ? Textarea : Input;
        return (
          <div key={field.name} className="flex flex-col gap-1.5">
            <div className="flex items-center gap-1">
              <Label htmlFor={`template-${field.name}`}>{field.label}</Label>
              {field.name === markerHost && (
                <InfoTip label="Marcadores permitidos">
                  Podés usar estos marcadores: se reemplazan al emitir. {markers.map((marker) => `{${marker}}`).join(' ')}
                </InfoTip>
              )}
            </div>
            <Control
              id={`template-${field.name}`}
              value={value}
              readOnly={readOnly}
              aria-required={field.required ? true : undefined}
              aria-invalid={error ? true : undefined}
              aria-describedby={error ? errorId : undefined}
              className={cn(!field.multiline && 'min-h-11 md:min-h-8', readOnly && 'cursor-default')}
              onChange={(event) => onChange({ ...form, [field.name]: event.target.value })}
            />
            <div className="flex items-start justify-between gap-3 text-size-12">
              {error ? (
                <span id={errorId} role="alert" className="font-medium text-danger">
                  {error}
                </span>
              ) : (
                <span />
              )}
              <span className="shrink-0 text-ink-faint">
                {value.length}/{field.max}
              </span>
            </div>
          </div>
        );
      })}
    </div>
  );
}
