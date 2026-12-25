import { X } from 'lucide-react';
import { FieldError } from '@/components/FieldError';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { OPERATOR_OPTIONS, instanceLabelOfValue } from '@/features/evaluation/lib/gradingRuleSetLabels';

export function GradingRuleConditionRow({
  condition,
  connectorWord,
  ruleNumber,
  conditionNumber,
  instanceOptions,
  thresholdId,
  thresholdError,
  disabled,
  onChange,
  onRemove,
}) {
  const place = `regla ${ruleNumber}, condición ${conditionNumber}`;
  const errorId = `${thresholdId}-error`;
  return (
    <div className="grid grid-cols-[3.5rem_minmax(0,1.3fr)_minmax(0,1.2fr)_7rem_2.75rem] items-start gap-2 max-md:grid-cols-[3.5rem_minmax(0,1fr)_2.75rem]">
      <span className="pt-2.5 text-size-13 font-semibold text-ink-soft">{connectorWord}</span>
      <NativeSelect
        aria-label={`Dato, ${place}`}
        value={condition.instance}
        disabled={disabled}
        onChange={(event) => onChange({ instance: event.target.value })}
      >
        {instanceOptions.map((option) => (
          <NativeSelectOption key={option.value} value={option.value}>
            {instanceLabelOfValue(option.value)}
          </NativeSelectOption>
        ))}
      </NativeSelect>
      <NativeSelect
        aria-label={`Comparación, ${place}`}
        value={condition.operator}
        disabled={disabled}
        className="max-md:col-span-3"
        onChange={(event) => onChange({ operator: event.target.value })}
      >
        {OPERATOR_OPTIONS.map((option) => (
          <NativeSelectOption key={option.value} value={option.value}>
            {option.label}
          </NativeSelectOption>
        ))}
      </NativeSelect>
      <div className="flex flex-col gap-1">
        <Input
          id={thresholdId}
          type="number"
          min={1}
          max={10}
          step={0.01}
          inputMode="decimal"
          aria-label={`Nota, ${place}`}
          aria-invalid={thresholdError ? true : undefined}
          aria-describedby={thresholdError ? errorId : undefined}
          className="min-h-11 tabular-nums md:min-h-9"
          value={condition.threshold}
          disabled={disabled}
          onChange={(event) => onChange({ threshold: event.target.value })}
        />
        <FieldError id={errorId}>{thresholdError}</FieldError>
      </div>
      {!disabled && (
        <Button variant="ghost" size="icon" aria-label={`Quitar ${place}`} className="size-11 md:size-9" onClick={onRemove}>
          <X aria-hidden="true" />
        </Button>
      )}
    </div>
  );
}
