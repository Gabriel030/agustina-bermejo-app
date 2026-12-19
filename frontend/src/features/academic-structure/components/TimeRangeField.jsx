import { Label } from '@/components/ui/label';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { timeOptions } from '@/features/academic-structure/lib/shiftRanges';

function TimeSelect({ id, label, value, disabled, invalid, onChange }) {
  return (
    <div className="flex w-36 flex-col gap-1.5">
      <Label htmlFor={id}>{label}</Label>
      <Select value={value || undefined} onValueChange={onChange} disabled={disabled}>
        <SelectTrigger id={id} aria-invalid={invalid || undefined} className="h-10 w-full">
          <SelectValue placeholder="--:--" />
        </SelectTrigger>
        <SelectContent className="max-h-72">
          {timeOptions([value]).map((time) => (
            <SelectItem key={time} value={time}>
              {time}
            </SelectItem>
          ))}
        </SelectContent>
      </Select>
    </div>
  );
}

export function TimeRangeField({ idPrefix, start, end, disabled = false, invalid = false, onChange }) {
  return (
    <div className="flex flex-wrap gap-3">
      <TimeSelect id={`${idPrefix}-start`} label="Desde" value={start} disabled={disabled} invalid={invalid} onChange={(value) => onChange({ startTime: value })} />
      <TimeSelect id={`${idPrefix}-end`} label="Hasta" value={end} disabled={disabled} invalid={invalid} onChange={(value) => onChange({ endTime: value })} />
    </div>
  );
}
