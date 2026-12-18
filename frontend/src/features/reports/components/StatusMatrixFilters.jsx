import { useId, useState } from 'react';
import { SlidersHorizontal } from 'lucide-react';
import { Card } from '@/components/Card';
import { ChoiceChip } from '@/components/ChoiceChip';
import { InfoTip } from '@/components/InfoTip';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { CELL_FILTER_OPTIONS, PLAN_STATUS_LABELS, STATUS_MATRIX_SORT_OPTIONS } from '@/features/reports/lib/statusMatrix';

const FLAG_OPTIONS = [
  { key: 'remainingSubjects', label: 'Materias restantes' },
  { key: 'pendingFinals', label: 'Finales pendientes' },
  { key: 'retakes', label: 'Recursantes' },
];

function FilterField({ label, children }) {
  const id = useId();
  return (
    <div className="flex min-w-0 flex-col gap-1.5">
      <Label htmlFor={id} className="text-size-13 font-semibold text-ink-soft">
        {label}
      </Label>
      {children(id)}
    </div>
  );
}

export function StatusMatrixFilters({ filters, activeCount, programs, plans, cohorts, onFiltersChange, onClearFilters }) {
  const [open, setOpen] = useState(false);
  const panelId = useId();
  const hasPlan = Boolean(filters.planId);

  return (
    <Card className="flex flex-col gap-4 p-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-1">
          <h2 className="font-heading text-size-15 font-bold">Parámetros</h2>
          <InfoTip label="Cómo funcionan los parámetros">
            Elegí la carrera y el plan para ver la matriz. Los demás parámetros acotan los alumnos que ves y lo que se exporta.
          </InfoTip>
        </div>
        <Button type="button" variant="outline" className="md:hidden" aria-expanded={open} aria-controls={panelId} onClick={() => setOpen((value) => !value)}>
          <SlidersHorizontal className="size-4" aria-hidden="true" />
          Filtros{activeCount > 0 ? ` (${activeCount})` : ''}
        </Button>
        <div className="flex items-center gap-2">
          {activeCount > 0 && (
            <Button type="button" variant="link" onClick={onClearFilters}>
              Limpiar todos
            </Button>
          )}
        </div>
      </div>
      <div id={panelId} className={open ? 'flex flex-col gap-4 md:flex' : 'hidden flex-col gap-4 md:flex'}>
        <div className="grid grid-cols-1 gap-3 md:grid-cols-2 lg:grid-cols-4">
          <FilterField label="Carrera">
            {(id) => (
              <NativeSelect id={id} value={filters.programId} onChange={(event) => onFiltersChange({ programId: event.target.value, planId: '', cohortId: '' })}>
                <NativeSelectOption value="">Elegí una carrera</NativeSelectOption>
                {(programs ?? []).map((program) => (
                  <NativeSelectOption key={program.id} value={String(program.id)}>
                    {program.name}
                  </NativeSelectOption>
                ))}
              </NativeSelect>
            )}
          </FilterField>
          <FilterField label="Plan de estudios">
            {(id) => (
              <NativeSelect id={id} value={filters.planId} disabled={!filters.programId} onChange={(event) => onFiltersChange({ planId: event.target.value, cohortId: '' })}>
                <NativeSelectOption value="">{filters.programId ? 'Elegí un plan' : 'Primero elegí una carrera'}</NativeSelectOption>
                {(plans ?? []).map((plan) => (
                  <NativeSelectOption key={plan.id} value={String(plan.id)}>
                    {plan.name} · {PLAN_STATUS_LABELS[plan.status] ?? plan.status}
                  </NativeSelectOption>
                ))}
              </NativeSelect>
            )}
          </FilterField>
          <FilterField label="Cohorte">
            {(id) => (
              <NativeSelect id={id} value={filters.cohortId} disabled={!hasPlan} onChange={(event) => onFiltersChange({ cohortId: event.target.value })}>
                <NativeSelectOption value="">Todas las cohortes</NativeSelectOption>
                {cohorts.map((cohort) => (
                  <NativeSelectOption key={cohort.id} value={String(cohort.id)}>
                    {cohort.code}
                  </NativeSelectOption>
                ))}
              </NativeSelect>
            )}
          </FilterField>
          <FilterField label="Año de ingreso">
            {(id) => (
              <Input
                id={id}
                type="number"
                inputMode="numeric"
                min={1900}
                max={2100}
                placeholder="Cualquiera"
                value={filters.entryYear}
                disabled={!hasPlan}
                onChange={(event) => onFiltersChange({ entryYear: event.target.value })}
              />
            )}
          </FilterField>
        </div>
        <div className="grid grid-cols-1 gap-3 md:grid-cols-2 lg:grid-cols-4">
          <FilterField label="Estado en una materia">
            {(id) => (
              <NativeSelect id={id} value={filters.cell} disabled={!hasPlan} onChange={(event) => onFiltersChange({ cell: event.target.value })}>
                {CELL_FILTER_OPTIONS.map((option) => (
                  <NativeSelectOption key={option.value} value={option.value}>
                    {option.label}
                  </NativeSelectOption>
                ))}
              </NativeSelect>
            )}
          </FilterField>
          <FilterField label="Orden">
            {(id) => (
              <NativeSelect id={id} value={filters.sort} onChange={(event) => onFiltersChange({ sort: event.target.value })}>
                {STATUS_MATRIX_SORT_OPTIONS.map((option) => (
                  <NativeSelectOption key={option.value} value={option.value}>
                    {option.label}
                  </NativeSelectOption>
                ))}
              </NativeSelect>
            )}
          </FilterField>
        </div>
        <div className="flex flex-wrap items-center gap-2" role="group" aria-label="Alumnos con">
          {FLAG_OPTIONS.map((flag) => (
            <ChoiceChip
              key={flag.key}
              shape="rounded"
              size="md"
              selected={filters[flag.key]}
              disabled={!hasPlan}
              onClick={() => onFiltersChange({ [flag.key]: !filters[flag.key] })}
              className="border border-border max-md:min-h-11 disabled:cursor-not-allowed disabled:bg-(--disabled-bg) disabled:text-(--disabled-fg)"
            >
              {flag.label}
            </ChoiceChip>
          ))}
        </div>
      </div>
    </Card>
  );
}
