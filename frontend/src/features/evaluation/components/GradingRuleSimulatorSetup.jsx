import { Card } from '@/components/Card';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { NativeSelect } from '@/components/ui/native-select';
import { ToggleGroup, ToggleGroupItem } from '@/components/ui/toggle-group';
import { COURSEWORK_COUNT_OPTIONS, EXAM_COUNT_OPTIONS } from '@/features/evaluation/lib/gradingRuleSimulator';

const FINAL_OPTION = { WITH: 'with-final', WITHOUT: 'without-final' };
const CONTROL_CLASS = 'min-h-11 md:min-h-9';
const ITEM_CLASS = 'min-h-11 px-4 text-ink-soft data-[state=on]:bg-accent-soft data-[state=on]:text-primary md:min-h-9';

export function GradingRuleSimulatorSetup({ form, onChange }) {
  return (
    <Card className="flex flex-col gap-4 p-4">
      <div className="flex flex-col gap-1">
        <h2 className="text-size-16 font-semibold text-ink">Materia de ejemplo</h2>
        <p className="text-size-13 text-ink-soft">Los valores salen del esquema de evaluación; podés cambiarlos para probar.</p>
      </div>
      <div className="flex flex-col gap-1.5">
        <span id="grading-rule-final-label" className="text-size-13 text-ink-soft">
          Final
        </span>
        <ToggleGroup
          type="single"
          variant="outline"
          spacing={0}
          value={form.hasFinal ? FINAL_OPTION.WITH : FINAL_OPTION.WITHOUT}
          onValueChange={(next) => next && onChange({ hasFinal: next === FINAL_OPTION.WITH })}
          aria-labelledby="grading-rule-final-label"
        >
          <ToggleGroupItem value={FINAL_OPTION.WITH} className={ITEM_CLASS}>
            Con final
          </ToggleGroupItem>
          <ToggleGroupItem value={FINAL_OPTION.WITHOUT} className={ITEM_CLASS}>
            Sin final
          </ToggleGroupItem>
        </ToggleGroup>
      </div>
      <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-3">
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="grading-rule-exam-count">Parciales</Label>
          <NativeSelect
            id="grading-rule-exam-count"
            className={CONTROL_CLASS}
            value={String(form.examCount)}
            onChange={(event) => onChange({ examCount: Number(event.target.value) })}
          >
            {EXAM_COUNT_OPTIONS.map((count) => (
              <option key={count} value={String(count)}>
                {count}
              </option>
            ))}
          </NativeSelect>
        </div>
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="grading-rule-coursework-count">Trabajos prácticos</Label>
          <NativeSelect
            id="grading-rule-coursework-count"
            className={CONTROL_CLASS}
            value={String(form.courseworkCount)}
            onChange={(event) => onChange({ courseworkCount: Number(event.target.value) })}
          >
            {COURSEWORK_COUNT_OPTIONS.map((count) => (
              <option key={count} value={String(count)}>
                {count}
              </option>
            ))}
          </NativeSelect>
        </div>
        <ThresholdField id="grading-rule-min-regular" label="Nota para regularizar" value={form.minRegularGrade} onChange={(minRegularGrade) => onChange({ minRegularGrade })} />
        <ThresholdField id="grading-rule-min-approval" label="Nota para aprobar" value={form.minApprovalGrade} onChange={(minApprovalGrade) => onChange({ minApprovalGrade })} />
        <ThresholdField id="grading-rule-min-promotion" label="Nota para promocionar" value={form.promotionMinGrade} onChange={(promotionMinGrade) => onChange({ promotionMinGrade })} />
      </div>
    </Card>
  );
}

function ThresholdField({ id, label, value, onChange }) {
  return (
    <div className="flex flex-col gap-1.5">
      <Label htmlFor={id}>{label}</Label>
      <Input
        id={id}
        type="number"
        min={1}
        max={10}
        step={0.01}
        className={`${CONTROL_CLASS} tabular-nums`}
        value={value}
        onChange={(event) => onChange(event.target.value)}
      />
    </div>
  );
}
