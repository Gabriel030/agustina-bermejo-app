import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { ReportFilterField } from '@/features/reports/components/ReportFilterField';
import { ReportParametersCard } from '@/features/reports/components/ReportParametersCard';
import { ReportPlanFields } from '@/features/reports/components/ReportPlanFields';
import { STUDENT_CONDITION_OPTIONS } from '@/features/reports/lib/studentRoster';

export function StudentRosterFilters({ filters, activeCount, programs, plans, cohorts, onFiltersChange, onClearFilters }) {
  return (
    <ReportParametersCard
      activeCount={activeCount}
      infoText="Elegí la carrera y el plan para ver la nómina. La condición separa a los alumnos regulares de los que no lo son."
      onClearFilters={onClearFilters}
    >
      <ReportPlanFields filters={filters} programs={programs} plans={plans} cohorts={cohorts} onFiltersChange={onFiltersChange} />
      <div className="grid grid-cols-1 gap-3 md:grid-cols-2 lg:grid-cols-4">
        <ReportFilterField label="Condición">
          {(id) => (
            <NativeSelect id={id} value={filters.condition} disabled={!filters.planId} onChange={(event) => onFiltersChange({ condition: event.target.value })}>
              {STUDENT_CONDITION_OPTIONS.map((option) => (
                <NativeSelectOption key={option.value} value={option.value}>
                  {option.label}
                </NativeSelectOption>
              ))}
            </NativeSelect>
          )}
        </ReportFilterField>
      </div>
    </ReportParametersCard>
  );
}
