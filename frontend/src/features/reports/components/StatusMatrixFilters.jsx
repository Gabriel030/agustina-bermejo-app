import { ChoiceChip } from '@/components/ChoiceChip';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { ReportFilterField } from '@/features/reports/components/ReportFilterField';
import { ReportParametersCard } from '@/features/reports/components/ReportParametersCard';
import { ReportPlanFields } from '@/features/reports/components/ReportPlanFields';
import { CELL_FILTER_OPTIONS, STATUS_MATRIX_SORT_OPTIONS } from '@/features/reports/lib/statusMatrix';

const FLAG_OPTIONS = [
  { key: 'remainingSubjects', label: 'Materias restantes' },
  { key: 'pendingFinals', label: 'Finales pendientes' },
  { key: 'retakes', label: 'Recursantes' },
];

export function StatusMatrixFilters({ filters, activeCount, programs, plans, cohorts, onFiltersChange, onClearFilters }) {
  const hasPlan = Boolean(filters.planId);

  return (
    <ReportParametersCard
      activeCount={activeCount}
      infoText="Elegí la carrera y el plan para ver la matriz. Los demás parámetros acotan los alumnos que ves y lo que se exporta."
      onClearFilters={onClearFilters}
    >
      <ReportPlanFields filters={filters} programs={programs} plans={plans} cohorts={cohorts} onFiltersChange={onFiltersChange} />
      <div className="grid grid-cols-1 gap-3 md:grid-cols-2 lg:grid-cols-4">
        <ReportFilterField label="Estado en una materia">
          {(id) => (
            <NativeSelect id={id} value={filters.cell} disabled={!hasPlan} onChange={(event) => onFiltersChange({ cell: event.target.value })}>
              {CELL_FILTER_OPTIONS.map((option) => (
                <NativeSelectOption key={option.value} value={option.value}>
                  {option.label}
                </NativeSelectOption>
              ))}
            </NativeSelect>
          )}
        </ReportFilterField>
        <ReportFilterField label="Orden">
          {(id) => (
            <NativeSelect id={id} value={filters.sort} onChange={(event) => onFiltersChange({ sort: event.target.value })}>
              {STATUS_MATRIX_SORT_OPTIONS.map((option) => (
                <NativeSelectOption key={option.value} value={option.value}>
                  {option.label}
                </NativeSelectOption>
              ))}
            </NativeSelect>
          )}
        </ReportFilterField>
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
    </ReportParametersCard>
  );
}
