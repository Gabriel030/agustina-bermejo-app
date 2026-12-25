import { useState } from 'react';
import { createPortal } from 'react-dom';
import { AlertTriangle, CircleCheck } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Checkbox } from '@/components/ui/checkbox';
import { Input } from '@/components/ui/input';
import { NativeSelect } from '@/components/ui/native-select';
import { Card } from '@/components/Card';
import { ChoiceChip } from '@/components/ChoiceChip';
import { Notice } from '@/components/Notice';
import { Skeleton } from '@/components/Skeleton';
import { LoadErrorState } from '@/components/LoadErrorState';
import { FormField } from '@/features/academic-structure/components/FormField';
import { useAddPrerequisitesInBulk, useProgramSubjects } from '@/features/academic-structure/hooks/usePrograms';
import { useCurriculumPlanSubjects } from '@/features/academic-structure/hooks/useCurriculumPlans';
import {
  REQUIREMENT_TYPE_OPTIONS,
  joinNames,
  pluralize,
} from '@/features/academic-structure/lib/prerequisiteLabels';

const REJECTION_TITLES = {
  CYCLE: 'Forma un ciclo',
  SAME_SUBJECT: 'Es la misma materia',
  OTHER_PLAN: 'Es de otro plan',
  CHRONOLOGY: 'No es anterior a esta materia',
};

function useActivePlanSubjects(programId, planId) {
  const programQuery = useProgramSubjects(planId ? null : programId, 'ACTIVE');
  const planQuery = useCurriculumPlanSubjects(planId);
  const query = planId ? planQuery : programQuery;
  const subjects = planId ? query.data?.filter((subject) => subject.status === 'ACTIVE') : query.data;
  return { subjects: subjects ?? [], isLoading: query.isLoading, isError: query.isError, error: query.error, refetch: query.refetch };
}

function yearLabel(year) {
  return `${year}.º año`;
}

export function BulkPrerequisiteForm({
  programId,
  planId,
  programSubjectId,
  existingPrerequisiteIds,
  footerNode,
  onCancel,
  onCreated,
}) {
  const { subjects, isLoading, isError, error, refetch } = useActivePlanSubjects(programId, planId);
  const addInBulk = useAddPrerequisitesInBulk(programSubjectId);
  const [selectedIds, setSelectedIds] = useState(() => new Set());
  const [chosenYear, setChosenYear] = useState(null);
  const [requirementType, setRequirementType] = useState('APPROVED');
  const [minGrade, setMinGrade] = useState('');
  const [rejected, setRejected] = useState([]);
  const [failed, setFailed] = useState(false);

  const currentYear = subjects.find((subject) => subject.id === programSubjectId)?.curricularYear;
  const candidates = subjects.filter(
    (subject) => subject.id !== programSubjectId && (currentYear == null || subject.curricularYear <= currentYear),
  );
  const years = [...new Set(candidates.map((subject) => subject.curricularYear))].sort((a, b) => a - b);
  const activeYear = chosenYear ?? (years.includes(currentYear - 1) ? currentYear - 1 : years[0]);
  const yearSubjects = candidates.filter((subject) => subject.curricularYear === activeYear);
  const selectableInYear = yearSubjects.filter((subject) => !existingPrerequisiteIds.has(subject.id));
  const alreadyInYear = yearSubjects.filter((subject) => existingPrerequisiteIds.has(subject.id));
  const selectedInYear = selectableInYear.filter((subject) => selectedIds.has(subject.id));
  const selectedCount = selectedIds.size;
  const blockingRejections = rejected.filter((entry) => selectedIds.has(entry.prerequisiteProgramSubjectId));
  const blocked = blockingRejections.length > 0;
  const hasCycle = blockingRejections.some((entry) => entry.reason === 'CYCLE');

  function changeSelection(nextIds) {
    setSelectedIds(nextIds);
    setFailed(false);
  }

  function toggle(subjectId, checked) {
    const next = new Set(selectedIds);
    if (checked) next.add(subjectId);
    else next.delete(subjectId);
    changeSelection(next);
  }

  function selectAllInYear() {
    const next = new Set(selectedIds);
    selectableInYear.forEach((subject) => next.add(subject.id));
    changeSelection(next);
  }

  async function submit() {
    setFailed(false);
    try {
      const result = await addInBulk.mutateAsync({
        prerequisiteProgramSubjectIds: [...selectedIds],
        requirementType,
        ...(minGrade && { minGrade: parseFloat(minGrade) }),
      });
      if (result.rejected?.length > 0) {
        setRejected(result.rejected);
        return;
      }
      onCreated({ created: result.created?.length ?? 0, skipped: result.skipped?.length ?? 0 });
    } catch {
      setFailed(true);
    }
  }

  const createLabel = `Crear ${selectedCount} ${pluralize(selectedCount, 'correlativa', 'correlativas')}`;
  const barSummary = blocked
    ? hasCycle
      ? 'Sacá la materia que forma un ciclo'
      : 'Sacá la materia rechazada'
    : `Se ${pluralize(selectedCount, 'crea', 'crean')} ${selectedCount} ${pluralize(selectedCount, 'correlativa', 'correlativas')}`;

  const bar = (
    <div className="flex flex-col gap-2 border-t border-border bg-popover px-4 py-3 pb-[calc(12px+env(safe-area-inset-bottom,0px))] md:flex-row md:items-center md:justify-between">
      <b className="text-size-13 tabular-nums text-ink">{barSummary}</b>
      <div className="flex gap-2 md:justify-end">
        <Button type="button" variant="outline" className="min-h-11 max-md:flex-1" onClick={onCancel}>
          Cancelar
        </Button>
        <Button
          type="button"
          variant="primary"
          className="min-h-11 max-md:flex-1"
          disabled={selectedCount === 0 || blocked}
          loading={addInBulk.isPending}
          onClick={submit}
        >
          {createLabel}
        </Button>
      </div>
    </div>
  );

  return (
    <Card className="flex flex-col gap-3 p-3">
      <p className="text-size-12 font-semibold uppercase tracking-wide text-ink-faint">Agregar varias correlativas</p>

      {isLoading && <Skeleton className="h-24" />}
      {isError && <LoadErrorState error={error} onRetry={refetch} resource="las materias del plan" bare />}

      {!isLoading && !isError && (
        <>
          <div className="flex flex-wrap gap-2" role="group" aria-label="Año del plan">
            {years.map((year) => (
              <ChoiceChip key={year} selected={year === activeYear} onClick={() => setChosenYear(year)} className="min-h-11">
                {yearLabel(year)}
              </ChoiceChip>
            ))}
          </div>

          <div className="flex items-center justify-between gap-2">
            <span className="text-size-13 tabular-nums text-ink-soft">
              {selectedInYear.length} de {selectableInYear.length} elegidas
            </span>
            <Button type="button" variant="link" className="min-h-11" onClick={selectAllInYear} disabled={selectableInYear.length === 0}>
              Seleccionar todas
            </Button>
          </div>

          <ul className="flex flex-col divide-y divide-neutral-bg">
            {selectableInYear.map((subject) => (
              <li key={subject.id}>
                <label htmlFor={`bulk-prerequisite-${subject.id}`} className="flex min-h-11 cursor-pointer items-center gap-3 py-1">
                  <Checkbox
                    id={`bulk-prerequisite-${subject.id}`}
                    checked={selectedIds.has(subject.id)}
                    onCheckedChange={(checked) => toggle(subject.id, checked === true)}
                  />
                  <span className="min-w-0 flex-1 break-words text-size-13-5 font-medium text-ink">{subject.subjectName}</span>
                  <span className="shrink-0 text-size-12 text-ink-faint">{yearLabel(subject.curricularYear)}</span>
                </label>
              </li>
            ))}
            {alreadyInYear.map((subject) => (
              <li key={subject.id}>
                <div className="flex min-h-11 items-center gap-3 py-1 text-ink-faint">
                  <Checkbox checked disabled aria-label={subject.subjectName} />
                  <span className="min-w-0 flex-1 break-words text-size-13-5">
                    {subject.subjectName}
                    <small className="block text-size-12">ya es correlativa, se omite</small>
                  </span>
                  <span className="shrink-0 text-size-12">{yearLabel(subject.curricularYear)}</span>
                </div>
              </li>
            ))}
            {yearSubjects.length === 0 && (
              <li className="py-3 text-size-13 text-ink-faint">No hay materias anteriores en el plan.</li>
            )}
          </ul>

          <div className="flex flex-col gap-1.5">
            <label htmlFor="bulk-requirement-type" className="text-size-12 font-medium uppercase tracking-wide text-ink-faint">
              Condición para todas
            </label>
            <NativeSelect id="bulk-requirement-type" value={requirementType} onChange={(event) => setRequirementType(event.target.value)}>
              {REQUIREMENT_TYPE_OPTIONS.map((option) => (
                <option key={option.value} value={option.value}>
                  {option.label}
                </option>
              ))}
            </NativeSelect>
          </div>

          <FormField id="bulk-prerequisite-min-grade" label="Nota mínima" optional>
            <Input
              id="bulk-prerequisite-min-grade"
              type="number"
              min={0}
              max={10}
              step={0.5}
              value={minGrade}
              onChange={(event) => setMinGrade(event.target.value)}
              placeholder="Ej. 4"
            />
          </FormField>

          {selectedCount > 0 && !blocked && (
            <Notice tone="accent" icon={CircleCheck} title={`Se van a crear ${selectedCount}`}>
              {alreadyInYear.length > 0 && (
                <span>
                  {joinNames(alreadyInYear.map((subject) => subject.subjectName))}{' '}
                  {pluralize(alreadyInYear.length, 'ya es correlativa y se omite.', 'ya son correlativas y se omiten.')}
                </span>
              )}
            </Notice>
          )}

          {blockingRejections.map((entry) => (
            <Notice
              key={entry.prerequisiteProgramSubjectId}
              tone="danger"
              icon={AlertTriangle}
              role="alert"
              title={REJECTION_TITLES[entry.reason] ?? 'No se puede agregar'}
            >
              <span>{entry.prerequisiteSubjectName}. Sacala de la selección para poder crear las demás.</span>
            </Notice>
          ))}

          {failed && (
            <Notice tone="danger" icon={AlertTriangle} role="alert" title="No pudimos crear las correlativas">
              <span>No se cambió nada. Probá de nuevo.</span>
            </Notice>
          )}
        </>
      )}

      {footerNode && createPortal(bar, footerNode)}
    </Card>
  );
}
