import { Label } from '@/components/ui/label';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { OUTCOME_OPTIONS } from '@/features/evaluation/lib/gradingRuleSetLabels';
import { ruleOutcomeFieldId } from '@/features/evaluation/lib/gradingRuleSetForm';

export function GradingRuleOtherwiseCard({ rule, index, ruleNumber, disabled, onChange }) {
  const outcomeId = ruleOutcomeFieldId(index);
  return (
    <article className="flex flex-col gap-3 rounded-card border border-dashed border-border bg-table-head p-4" aria-label={`Regla ${ruleNumber}, en cualquier otro caso`}>
      <div className="grid grid-cols-[2rem_minmax(0,1fr)] items-start gap-3 md:grid-cols-[2rem_minmax(0,1fr)_minmax(0,14rem)]">
        <span aria-hidden="true" className="mt-7 flex size-6 items-center justify-center rounded-full bg-neutral-bg text-size-12 font-semibold text-neutral-ink">
          {ruleNumber}
        </span>
        <div className="flex flex-col gap-1">
          <span className="text-size-14 font-semibold text-ink">En cualquier otro caso</span>
          <span className="text-size-13 text-ink-soft">Se aplica cuando ninguna regla anterior se cumple. Siempre va última.</span>
        </div>
        <div className="flex flex-col gap-1.5 max-md:col-span-2">
          <Label htmlFor={outcomeId}>Resultado de la regla {ruleNumber}</Label>
          <NativeSelect id={outcomeId} value={rule.outcome} disabled={disabled} className="min-h-11 md:min-h-9" onChange={(event) => onChange({ ...rule, outcome: event.target.value })}>
            {OUTCOME_OPTIONS.map((option) => (
              <NativeSelectOption key={option.value} value={option.value}>
                {option.label}
              </NativeSelectOption>
            ))}
          </NativeSelect>
        </div>
      </div>
    </article>
  );
}
