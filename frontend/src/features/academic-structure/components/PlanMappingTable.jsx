import { useState } from 'react';
import { Button } from '@/components/ui/button';
import { Switch } from '@/components/ui/switch';
import { FormField, SelectField } from '@/features/academic-structure/components/FormField';
import {
  MAPPING_KIND_OPTIONS,
  MERGE_RULE_OPTIONS,
  changeMappingKind,
  kindAllowsApprovalTransfer,
  mappingItemsEqual,
} from '@/features/academic-structure/lib/resolutionPlan';

function subjectNameOf(item, side) {
  const name = side === 'from' ? item.fromSubjectName : item.toSubjectName;
  if (name) return name;
  return side === 'from' ? 'Sin origen: materia nueva' : 'Sin destino: se quita';
}

function MappingItemRow({ item, index, canEdit, onChange }) {
  const rowLabel = `fila ${index + 1}`;
  const allowsTransfer = kindAllowsApprovalTransfer(item.kind);

  return (
    <li className="grid gap-3 rounded-control border border-border bg-surface p-4 md:grid-cols-[1.2fr_1fr_1.2fr_auto_auto_1fr] md:items-end">
      <div className="flex flex-col gap-0.5">
        <span className="text-size-12 font-medium uppercase tracking-wide text-ink-faint">Materia de origen</span>
        <span className="text-size-14 font-medium text-ink">{subjectNameOf(item, 'from')}</span>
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
      <div className="flex flex-col gap-0.5">
        <span className="text-size-12 font-medium uppercase tracking-wide text-ink-faint">Materia nueva</span>
        <span className="text-size-14 font-medium text-ink">{subjectNameOf(item, 'to')}</span>
      </div>
      <FormField id={`mapping-approval-${index}`} label="Aprueba" plainLabel>
        <Switch
          id={`mapping-approval-${index}`}
          aria-label={`Pasa la aprobación, ${rowLabel}`}
          checked={item.approvalTransfer === true}
          disabled={!canEdit || item.kind !== 'REPLACED'}
          onCheckedChange={(checked) => onChange(index, { ...item, approvalTransfer: checked })}
        />
      </FormField>
      <FormField id={`mapping-regularity-${index}`} label="Regularidad" plainLabel>
        <Switch
          id={`mapping-regularity-${index}`}
          aria-label={`Mantiene la regularidad, ${rowLabel}`}
          checked={item.carryRegularity === true}
          disabled={!canEdit}
          onCheckedChange={(checked) => onChange(index, { ...item, carryRegularity: checked })}
        />
      </FormField>
      <SelectField
        id={`mapping-merge-${index}`}
        label="Fusión"
        value={item.mergeRule ?? 'NONE'}
        onChange={(mergeRule) => onChange(index, { ...item, mergeRule })}
        options={MERGE_RULE_OPTIONS}
        disabled={!canEdit || !allowsTransfer}
        plainLabel
      />
    </li>
  );
}

export function PlanMappingTable({ items, canEdit, isSaving, onSave }) {
  const [draftItems, setDraftItems] = useState(items);
  const hasChanges = !mappingItemsEqual(draftItems, items);

  function replaceItem(index, nextItem) {
    setDraftItems((current) => current.map((item, position) => (position === index ? nextItem : item)));
  }

  return (
    <div className="flex flex-col gap-4">
      <ul className="flex flex-col gap-3" aria-label="Materias del mapeo">
        {draftItems.map((item, index) => (
          <MappingItemRow key={`${item.fromSubjectId}-${item.toSubjectId}-${index}`} item={item} index={index} canEdit={canEdit} onChange={replaceItem} />
        ))}
      </ul>
      {canEdit && (
        <div className="flex flex-wrap justify-end gap-2">
          <Button type="button" variant="outline" disabled={!hasChanges || isSaving} onClick={() => setDraftItems(items)}>
            Descartar cambios
          </Button>
          <Button type="button" variant="primary" disabled={!hasChanges} loading={isSaving} onClick={() => onSave(draftItems)}>
            Guardar cambios
          </Button>
        </div>
      )}
    </div>
  );
}
