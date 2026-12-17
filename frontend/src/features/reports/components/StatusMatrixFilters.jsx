import { useId, useState } from 'react';
import { Search, SlidersHorizontal } from 'lucide-react';
import { Card } from '@/components/Card';
import { Button } from '@/components/ui/button';
import { Checkbox } from '@/components/ui/checkbox';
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

export function StatusMatrixFilters({ filters, search, activeCount, programs, plans, cohorts, onFiltersChange, onSearchChange, onClearFilters }) {
  const [open, setOpen] = useState(false);
  const panelId = useId();
  const hasPlan = Boolean(filters.planId);

  return (
    <Card className="flex flex-col gap-4 p-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <Button type="button" variant="outline" className="md:hidden" aria-expanded={open} aria-controls={panelId} onClick={() => setOpen((value) => !value)}>
          <SlidersHorizontal className="size-4" aria-hidden="true" />
          Filtros{activeCount > 0 ? ` (${activeCount})` : ''}
        </Button>
        {activeCount > 0 && (
          <Button type="button" variant="link" onClick={onClearFilters}>
            Limpiar todos
          </Button>
        )}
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
          <FilterField label="Buscar alumno">
            {(id) => (
              <div className="relative">
                <Search className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-ink-faint" aria-hidden="true" />
                <Input
                  id={id}
                  type="search"
                  className="pl-9"
                  placeholder="Apellido o nombre"
                  value={search}
                  disabled={!hasPlan}
                  onChange={(event) => onSearchChange(event.target.value)}
                />
              </div>
            )}
          </FilterField>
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
          <fieldset className="flex flex-col gap-1">
            <legend className="text-size-13 font-semibold text-ink-soft">Alumnos con</legend>
            {FLAG_OPTIONS.map((flag) => (
              <label key={flag.key} className="flex min-h-11 items-center gap-2 text-size-14 md:min-h-8">
                <Checkbox checked={filters[flag.key]} disabled={!hasPlan} onCheckedChange={(checked) => onFiltersChange({ [flag.key]: checked === true })} />
                {flag.label}
              </label>
            ))}
          </fieldset>
        </div>
      </div>
    </Card>
  );
}
