import { Card } from '@/components/Card';
import { Label } from '@/components/ui/label';
import { Switch } from '@/components/ui/switch';

const SITUATION_SWITCHES = [
  { key: 'overdueDebt', id: 'grading-rule-overdue-debt', title: 'Tiene deuda vencida', hint: 'Impide promocionar.' },
  { key: 'documentsIncomplete', id: 'grading-rule-documents', title: 'Documentación incompleta', hint: 'Impide promocionar.' },
  { key: 'freeByAbsences', id: 'grading-rule-free', title: 'Supera el máximo de inasistencias', hint: 'Queda libre salvo que ya sea regular.' },
];

export function GradingRuleSimulatorSituation({ form, onChange }) {
  return (
    <Card className="flex flex-col p-4">
      <div className="flex flex-col gap-1 pb-2">
        <h2 className="text-size-16 font-semibold text-ink">Situación del alumno</h2>
        <p className="text-size-13 text-ink-soft">La deuda y la documentación mandan sobre las reglas: el instituto no puede quitarlas.</p>
      </div>
      {SITUATION_SWITCHES.map((item) => (
        <div key={item.key} className="flex min-h-11 items-center justify-between gap-3 border-t border-border py-2.5">
          <Label htmlFor={item.id} className="flex flex-col items-start gap-0.5 font-normal">
            <span className="font-semibold text-ink">{item.title}</span>
            <span className="text-size-13 text-ink-soft">{item.hint}</span>
          </Label>
          <Switch id={item.id} checked={form[item.key]} onCheckedChange={(checked) => onChange({ [item.key]: checked })} />
        </div>
      ))}
    </Card>
  );
}
