import { ChoiceChip } from '@/components/ChoiceChip';
import { Notice } from '@/components/Notice';
import { Input } from '@/components/ui/input';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import {
  COURSEWORK_COUNT_OPTIONS,
  EXAM_COUNT_OPTIONS,
  MAX_RECOVERY_QUOTA,
  REGIME_OPTIONS,
  REGIMES,
  evaluationFromScheme,
  evaluationProblems,
  evaluationSummaryLines,
} from '@/features/evaluation/evaluationRegime';

function Field({ label, htmlFor, hint, error, children }) {
  return (
    <div className="flex flex-col gap-1.5">
      <label htmlFor={htmlFor} className="text-size-13 font-semibold text-ink">{label}</label>
      {children}
      {error ? (
        <p id={`${htmlFor}-error`} className="text-size-12 text-danger">{error}</p>
      ) : hint ? (
        <p className="text-size-12 text-ink-faint">{hint}</p>
      ) : null}
    </div>
  );
}

function CountChips({ label, name, options, value, onChange, disabled }) {
  return (
    <div className="flex flex-col gap-1.5">
      <span id={`${name}-label`} className="text-size-13 font-semibold text-ink">{label}</span>
      <div role="group" aria-labelledby={`${name}-label`} className="flex flex-wrap gap-2">
        {options.map((option) => (
          <ChoiceChip
            key={option}
            shape="pill"
            selected={value === option}
            disabled={disabled}
            aria-pressed={value === option}
            onClick={() => onChange(option)}
          >
            {option}
          </ChoiceChip>
        ))}
      </div>
    </div>
  );
}

function NoteInput({ id, label, hint, value, error, onChange, disabled }) {
  return (
    <Field label={label} htmlFor={id} hint={hint} error={error}>
      <Input
        id={id}
        type="number"
        inputMode="decimal"
        min={1}
        max={10}
        step="0.5"
        value={value}
        disabled={disabled}
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? `${id}-error` : undefined}
        onChange={(event) => onChange(event.target.value)}
      />
    </Field>
  );
}

export function EvaluationFields({
  value,
  onChange,
  schemes = [],
  periodType = null,
  idPrefix = 'evaluation',
  disabled = false,
  showSummary = true,
}) {
  const problems = evaluationProblems(value);
  const set = (patch) => onChange({ ...value, ...patch });
  const hasFinal = value.regime !== REGIMES.NO_FINAL;
  const promotionBlocked = value.regime === REGIMES.MANDATORY_FINAL;

  return (
    <div className="flex flex-col gap-5">
      {schemes.length > 0 && (
        <Field label="Partir de un esquema existente (opcional)" htmlFor={`${idPrefix}-loader`} hint="Completa los campos; podés ajustarlos antes de guardar.">
          <Select
            value=""
            disabled={disabled}
            onValueChange={(schemeId) => {
              const scheme = schemes.find((item) => String(item.id) === schemeId);
              if (scheme) onChange(evaluationFromScheme(scheme));
            }}
          >
            <SelectTrigger id={`${idPrefix}-loader`}>
              <SelectValue placeholder="Elegir un esquema" />
            </SelectTrigger>
            <SelectContent>
              {schemes.map((scheme) => (
                <SelectItem key={scheme.id} value={String(scheme.id)}>{scheme.name}</SelectItem>
              ))}
            </SelectContent>
          </Select>
        </Field>
      )}

      <CountChips
        label="Cantidad de parciales"
        name={`${idPrefix}-exams`}
        options={EXAM_COUNT_OPTIONS}
        value={value.examCountExpected}
        disabled={disabled}
        onChange={(examCountExpected) => set({ examCountExpected })}
      />

      <CountChips
        label="Cantidad de TPs"
        name={`${idPrefix}-courseworks`}
        options={COURSEWORK_COUNT_OPTIONS}
        value={value.tpCountExpected}
        disabled={disabled}
        onChange={(tpCountExpected) => set({ tpCountExpected })}
      />

      <div className="flex flex-col gap-1.5">
        <span id={`${idPrefix}-regime-label`} className="text-size-13 font-semibold text-ink">Régimen</span>
        <div role="group" aria-labelledby={`${idPrefix}-regime-label`} className="flex flex-wrap gap-2">
          {REGIME_OPTIONS.map((option) => {
            const optionDisabled = disabled;
            return (
              <ChoiceChip
                key={option.value}
                shape="pill"
                selected={value.regime === option.value}
                disabled={optionDisabled}
                aria-pressed={value.regime === option.value}
                onClick={() => set({ regime: option.value })}
              >
                {option.label}
              </ChoiceChip>
            );
          })}
        </div>
        {promotionBlocked && (
          <p className="text-size-12 text-ink-faint">Con final obligatorio la materia no puede ser promocional.</p>
        )}
      </div>

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
        {hasFinal && (
          <NoteInput
            id={`${idPrefix}-min-regular`}
            label="Nota mínima de parcial para ir a final"
            value={value.minRegularGrade}
            error={problems.minRegularGrade}
            disabled={disabled}
            onChange={(minRegularGrade) => set({ minRegularGrade })}
          />
        )}
        {value.regime === REGIMES.PROMOTIONAL && (
          <NoteInput
            id={`${idPrefix}-promotion`}
            label="Nota mínima de parcial para promocionar"
            value={value.promotionMinGrade}
            error={problems.promotionMinGrade}
            disabled={disabled}
            onChange={(promotionMinGrade) => set({ promotionMinGrade })}
          />
        )}
        <NoteInput
          id={`${idPrefix}-min-approval`}
          label={hasFinal ? 'Nota mínima para aprobar el final' : 'Nota mínima de parcial para aprobar'}
          hint={hasFinal ? undefined : 'Cada parcial debe llegar a esta nota, sin promediar.'}
          value={value.minApprovalGrade}
          error={problems.minApprovalGrade}
          disabled={disabled}
          onChange={(minApprovalGrade) => set({ minApprovalGrade })}
        />
        <Field
          label="Máximo de recuperatorios por alumno"
          htmlFor={`${idPrefix}-recovery`}
          hint="De 0 a 10. Gana el recuperatorio aunque sea menor."
          error={problems.recoveryQuota}
        >
          <Input
            id={`${idPrefix}-recovery`}
            type="number"
            inputMode="numeric"
            min={0}
            max={MAX_RECOVERY_QUOTA}
            step="1"
            value={value.recoveryQuota}
            disabled={disabled}
            aria-invalid={problems.recoveryQuota ? true : undefined}
            aria-describedby={problems.recoveryQuota ? `${idPrefix}-recovery-error` : undefined}
            onChange={(event) => set({ recoveryQuota: event.target.value })}
          />
        </Field>
      </div>

      {showSummary && Object.keys(problems).length === 0 && (
        <Notice tone="neutral" role="status" aria-live="polite">
          {evaluationSummaryLines(value, periodType).map((line) => (
            <p key={line}>{line}</p>
          ))}
        </Notice>
      )}
    </div>
  );
}
