import { Button } from '@/components/ui/button';
import { Switch } from '@/components/ui/switch';
import { StatusPill } from '@/components/StatusPill';
import { FormField, SelectField } from '@/features/academic-structure/components/FormField';
import { MAPPING_KIND_OPTIONS, changeMappingKind } from '@/features/academic-structure/lib/resolutionPlan';
import { changeLinesOf, comparisonStateOf, subjectSnapshotOf } from '@/features/academic-structure/lib/planMappingGrid';

function SubjectSide({ label, name, snapshot, highlighted = false }) {
  return (
    <div className={highlighted ? 'flex flex-col gap-0.5 rounded-control bg-accent-soft p-2' : 'flex flex-col gap-0.5 p-2'}>
      <span className="text-size-12 font-medium uppercase tracking-wide text-ink-faint">{label}</span>
      <span className="text-size-14 font-medium text-ink">{name}</span>
      <span className="text-size-12 tabular-nums text-ink-soft">{snapshot}</span>
    </div>
  );
}

export function PlanMappingRow({ item, index, previousSubject, subject, canEdit, canOpenCorrelatives, onChange, onOpenCorrelatives }) {
  const state = comparisonStateOf(item);
  const changeLines = changeLinesOf(item);
  const fromName = item.fromSubjectName ?? 'Sin origen';
  const toName = item.toSubjectName ?? 'Sin destino';

  return (
    <li className="grid gap-3 rounded-control border border-border bg-surface p-3 md:grid-cols-[1.1fr_1.1fr_1fr_1fr_auto_auto_auto] md:items-start">
      <SubjectSide label="Vigente" name={fromName} snapshot={item.fromSubjectId ? subjectSnapshotOf(previousSubject) : 'No existía'} />
      <SubjectSide label="Nuevo" name={toName} snapshot={item.toSubjectId ? subjectSnapshotOf(subject) : 'Se quita'} highlighted />
      <div className="flex flex-col gap-1.5 p-2">
        <StatusPill tone={state.tone}>{state.label}</StatusPill>
        {changeLines.map((line) => (
          <span key={line} className="text-size-12 text-ink-soft">{line}</span>
        ))}
      </div>
      <SelectField
        id={`mapping-kind-${index}`}
        label="Tipo"
        value={item.kind}
        onChange={(kind) => onChange(index, changeMappingKind(item, kind))}
        options={MAPPING_KIND_OPTIONS}
        disabled={!canEdit}
        plainLabel
      />
      <FormField id={`mapping-approval-${index}`} label="Aprueba" plainLabel>
        <Switch
          id={`mapping-approval-${index}`}
          aria-label={`Pasa la aprobación, fila ${index + 1}`}
          checked={item.approvalTransfer === true}
          disabled={!canEdit || item.kind !== 'REPLACED'}
          onCheckedChange={(checked) => onChange(index, { ...item, approvalTransfer: checked })}
        />
      </FormField>
      <FormField id={`mapping-regularity-${index}`} label="Regularidad" plainLabel>
        <Switch
          id={`mapping-regularity-${index}`}
          aria-label={`Mantiene la regularidad, fila ${index + 1}`}
          checked={item.carryRegularity === true}
          disabled={!canEdit}
          onCheckedChange={(checked) => onChange(index, { ...item, carryRegularity: checked })}
        />
      </FormField>
      <div className="flex flex-col gap-1 p-2">
        {canOpenCorrelatives && subject ? (
          <Button type="button" variant="outline" size="sm" onClick={() => onOpenCorrelatives(subject)}>
            Correlativas
          </Button>
        ) : null}
      </div>
    </li>
  );
}
