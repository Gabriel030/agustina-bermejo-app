import { Card } from '@/components/Card';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { courseworkSlotsOf, examSlotsOf } from '@/features/evaluation/lib/gradingRuleSimulator';

export function GradingRuleSimulatorGrades({ form, onGradeChange }) {
  const slots = [
    ...examSlotsOf(form).map((slot) => ({ ...slot, gradesKey: 'examGrades' })),
    ...courseworkSlotsOf(form).map((slot) => ({ ...slot, gradesKey: 'courseworkGrades' })),
  ];

  return (
    <Card className="flex flex-col gap-4 p-4">
      <div className="flex flex-col gap-1">
        <h2 className="text-size-16 font-semibold text-ink">Notas de ejemplo</h2>
        <p className="text-size-13 text-ink-soft">Dejá en blanco lo que todavía no se rindió.</p>
      </div>
      <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-3">
        {slots.map((slot) => (
          <div key={slot.id} className="flex flex-col gap-1.5">
            <Label htmlFor={slot.id}>{slot.label}</Label>
            <Input
              id={slot.id}
              type="number"
              min={1}
              max={10}
              step={0.01}
              className="min-h-11 tabular-nums md:min-h-9"
              value={slot.text}
              onChange={(event) => onGradeChange(slot.gradesKey, slot.index, event.target.value)}
            />
          </div>
        ))}
      </div>
    </Card>
  );
}
