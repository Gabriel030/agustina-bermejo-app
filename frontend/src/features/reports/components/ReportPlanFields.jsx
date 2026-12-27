import { Input } from '@/components/ui/input';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { ReportFilterField } from '@/features/reports/components/ReportFilterField';
import { PLAN_STATUS_LABELS, cohortsOfPlan } from '@/features/reports/lib/reportFilters';

export function ReportPlanFields({ filters, programs, plans, cohorts, onFiltersChange }) {
  const hasPlan = Boolean(filters.planId);

  return (
    <div className="grid grid-cols-1 gap-3 md:grid-cols-2 lg:grid-cols-4">
      <ReportFilterField label="Carrera">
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
      </ReportFilterField>
      <ReportFilterField label="Plan de estudios">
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
      </ReportFilterField>
      <ReportFilterField label="Cohorte">
        {(id) => (
          <NativeSelect id={id} value={filters.cohortId} disabled={!hasPlan} onChange={(event) => onFiltersChange({ cohortId: event.target.value })}>
            <NativeSelectOption value="">Todas las cohortes</NativeSelectOption>
            {cohortsOfPlan(cohorts, filters.planId).map((cohort) => (
              <NativeSelectOption key={cohort.id} value={String(cohort.id)}>
                {cohort.code}
              </NativeSelectOption>
            ))}
          </NativeSelect>
        )}
      </ReportFilterField>
      <ReportFilterField label="Año de ingreso">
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
      </ReportFilterField>
    </div>
  );
}
