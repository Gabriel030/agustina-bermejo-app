import { ArrowDown, ArrowUp, X } from 'lucide-react';
import { FieldError } from '@/components/FieldError';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { GradingRuleConditionRow } from '@/features/evaluation/components/GradingRuleConditionRow';
import { CONNECTOR_OPTIONS, OUTCOME_OPTIONS } from '@/features/evaluation/lib/gradingRuleSetLabels';
import {
  addConditionFieldId,
  addConditionTo,
  removeConditionFrom,
  replaceCondition,
  ruleNameFieldId,
  ruleOutcomeFieldId,
  ruleSentenceOf,
  thresholdFieldId,
} from '@/features/evaluation/lib/gradingRuleSetForm';

const EMPTY_PLACEHOLDER = 'Elegí un resultado';

function connectorWordOf(connector, conditionIndex) {
  if (conditionIndex === 0) return 'Si';
  return connector === 'AND' ? 'y' : 'o';
}

export function GradingRuleEditorCard({ rule, index, ruleNumber, canMoveUp, canMoveDown, instanceOptions, messageFor, disabled, onChange, onMove, onRemove }) {
  const nameId = ruleNameFieldId(index);
  const outcomeId = ruleOutcomeFieldId(index);
  const nameError = messageFor(nameId);
  const outcomeError = messageFor(outcomeId);
  const addConditionError = messageFor(addConditionFieldId(index));
  const shownName = rule.name.trim() === '' ? 'sin nombre' : rule.name;
  const sentence = ruleSentenceOf(rule);
  return (
    <article className="flex flex-col gap-3 rounded-card border border-border bg-surface p-4" aria-label={`Regla ${ruleNumber}`}>
      <div className="grid grid-cols-[2rem_minmax(0,1fr)_minmax(0,14rem)_auto] items-start gap-3 max-md:grid-cols-[2rem_minmax(0,1fr)] max-md:gap-x-2">
        <span
          aria-hidden="true"
          className="mt-7 flex size-6 items-center justify-center rounded-full bg-neutral-bg text-size-12 font-semibold text-neutral-ink"
        >
          {ruleNumber}
        </span>
        <div className="flex flex-col gap-1.5">
          <Label htmlFor={nameId}>Nombre de la regla {ruleNumber}</Label>
          <Input
            id={nameId}
            type="text"
            value={rule.name}
            disabled={disabled}
            className="min-h-11 md:min-h-9"
            aria-invalid={nameError ? true : undefined}
            aria-describedby={nameError ? `${nameId}-error` : undefined}
            onChange={(event) => onChange({ ...rule, name: event.target.value })}
          />
          <FieldError id={`${nameId}-error`}>{nameError}</FieldError>
        </div>
        <div className="flex flex-col gap-1.5 max-md:col-span-2">
          <Label htmlFor={outcomeId}>Resultado de la regla {ruleNumber}</Label>
          <NativeSelect
            id={outcomeId}
            value={rule.outcome}
            disabled={disabled}
            className="min-h-11 md:min-h-9"
            aria-invalid={outcomeError ? true : undefined}
            aria-describedby={outcomeError ? `${outcomeId}-error` : undefined}
            onChange={(event) => onChange({ ...rule, outcome: event.target.value })}
          >
            <NativeSelectOption value="">{EMPTY_PLACEHOLDER}</NativeSelectOption>
            {OUTCOME_OPTIONS.map((option) => (
              <NativeSelectOption key={option.value} value={option.value}>
                {option.label}
              </NativeSelectOption>
            ))}
          </NativeSelect>
          <FieldError id={`${outcomeId}-error`}>{outcomeError}</FieldError>
        </div>
        {!disabled && (
          <div className="flex gap-1 max-md:col-span-2 max-md:justify-end" role="group" aria-label={`Acciones de la regla ${ruleNumber}`}>
            <Button variant="outline" size="icon" aria-label={`Subir regla ${ruleNumber}: ${shownName}`} disabled={!canMoveUp} className="size-11 md:size-9" onClick={() => onMove(-1)}>
              <ArrowUp aria-hidden="true" />
            </Button>
            <Button variant="outline" size="icon" aria-label={`Bajar regla ${ruleNumber}: ${shownName}`} disabled={!canMoveDown} className="size-11 md:size-9" onClick={() => onMove(1)}>
              <ArrowDown aria-hidden="true" />
            </Button>
            <Button variant="ghost" size="icon" aria-label={`Quitar regla ${ruleNumber}: ${shownName}`} className="size-11 md:size-9" onClick={onRemove}>
              <X aria-hidden="true" />
            </Button>
          </div>
        )}
      </div>
      <div className="flex flex-col gap-3 border-t border-border pt-3">
        <div className="flex max-w-md flex-col gap-1.5">
          <Label htmlFor={`grading-rule-${index}-connector`}>Para que se aplique la regla {ruleNumber}, se tienen que cumplir</Label>
          <NativeSelect
            id={`grading-rule-${index}-connector`}
            value={rule.connector}
            disabled={disabled}
            className="min-h-11 md:min-h-9"
            onChange={(event) => onChange({ ...rule, connector: event.target.value })}
          >
            {CONNECTOR_OPTIONS.map((option) => (
              <NativeSelectOption key={option.value} value={option.value}>
                {option.label}
              </NativeSelectOption>
            ))}
          </NativeSelect>
        </div>
        {rule.conditions.map((condition, conditionIndex) => (
          <GradingRuleConditionRow
            key={condition.key}
            condition={condition}
            connectorWord={connectorWordOf(rule.connector, conditionIndex)}
            ruleNumber={ruleNumber}
            conditionNumber={conditionIndex + 1}
            instanceOptions={instanceOptions}
            thresholdId={thresholdFieldId(index, conditionIndex)}
            thresholdError={messageFor(thresholdFieldId(index, conditionIndex))}
            disabled={disabled}
            onChange={(changes) => onChange(replaceCondition(rule, conditionIndex, changes))}
            onRemove={() => onChange(removeConditionFrom(rule, conditionIndex))}
          />
        ))}
        {!disabled && (
          <div className="flex flex-col gap-1">
            <Button
              variant="ghost"
              id={addConditionFieldId(index)}
              className="min-h-11 w-fit text-accent-ink md:min-h-9"
              aria-describedby={addConditionError ? `${addConditionFieldId(index)}-error` : undefined}
              onClick={() => onChange(addConditionTo(rule))}
            >
              + Agregar condición
            </Button>
            <FieldError id={`${addConditionFieldId(index)}-error`}>{addConditionError}</FieldError>
          </div>
        )}
        <p className="text-size-13 text-ink-soft">
          <span className="text-ink">{sentence}</span>
        </p>
      </div>
    </article>
  );
}
