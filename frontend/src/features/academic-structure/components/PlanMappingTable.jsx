import { Fragment, useState } from 'react';
import { Button } from '@/components/ui/button';
import { SelectField } from '@/features/academic-structure/components/FormField';
import { PlanMappingRow } from '@/features/academic-structure/components/PlanMappingRow';
import {
  applyMergeRuleToGroup,
  comparisonStateOf,
  groupRuleOf,
  mergeGroupsOf,
  normalizeMergeRules,
  MERGE_GROUP_OPTIONS,
} from '@/features/academic-structure/lib/planMappingGrid';
import { mappingItemsEqual } from '@/features/academic-structure/lib/resolutionPlan';

function MergeGroupHeader({ targetName, memberCount, rule, canEdit, onChange, firstIndex }) {
  return (
    <li className="flex flex-wrap items-end justify-between gap-3 rounded-control bg-neutral-bg px-4 py-3">
      <p className="text-size-13 text-ink">
        Fusión en <b>{targetName}</b>: {memberCount} materias de origen.
      </p>
      <div className="w-56">
        <SelectField
          id={`merge-group-${firstIndex}`}
          label="Regla de la fusión"
          value={rule}
          onChange={onChange}
          options={MERGE_GROUP_OPTIONS}
          disabled={!canEdit}
          plainLabel
        />
      </div>
    </li>
  );
}

export function PlanMappingTable({ items, previousSubjectsById, subjectsById, canEdit, canOpenCorrelatives, isSaving, onSave, onOpenCorrelatives }) {
  const [draftItems, setDraftItems] = useState(items);
  const [onlyChanged, setOnlyChanged] = useState(false);
  const hasChanges = !mappingItemsEqual(draftItems, items);
  const groups = mergeGroupsOf(draftItems);
  const groupByFirstIndex = new Map([...groups.values()].map((indexes) => [indexes[0], indexes]));
  const groupedIndexes = new Set([...groups.values()].flat());

  function replaceItem(index, nextItem) {
    setDraftItems((current) => normalizeMergeRules(current.map((item, position) => (position === index ? nextItem : item))));
  }

  function changeGroupRule(indexes, rule) {
    setDraftItems((current) => applyMergeRuleToGroup(current, indexes, rule));
  }

  const visibleIndexes = draftItems.map((_, index) => index).filter((index) => {
    if (!onlyChanged) return true;
    return comparisonStateOf(draftItems[index]).key !== 'same' || groupedIndexes.has(index);
  });

  return (
    <div className="flex flex-col gap-4">
      <div className="flex flex-wrap justify-end gap-2">
        <Button type="button" variant="outline" size="sm" aria-pressed={onlyChanged} onClick={() => setOnlyChanged((current) => !current)}>
          Ver solo lo que cambió
        </Button>
      </div>
      <ul className="flex flex-col gap-3" aria-label="Materias del mapeo">
        {visibleIndexes.map((index) => {
          const item = draftItems[index];
          const group = groupByFirstIndex.get(index);
          return (
            <Fragment key={`${item.fromSubjectId}-${item.toSubjectId}-${index}`}>
              {group && (
                <MergeGroupHeader
                  targetName={item.toSubjectName}
                  memberCount={group.length}
                  rule={groupRuleOf(draftItems, group)}
                  canEdit={canEdit}
                  firstIndex={index}
                  onChange={(rule) => changeGroupRule(group, rule)}
                />
              )}
              <PlanMappingRow
                item={item}
                index={index}
                previousSubject={previousSubjectsById.get(item.fromSubjectId)}
                subject={subjectsById.get(item.toSubjectId)}
                canEdit={canEdit}
                canOpenCorrelatives={canOpenCorrelatives}
                onChange={replaceItem}
                onOpenCorrelatives={onOpenCorrelatives}
              />
            </Fragment>
          );
        })}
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
