import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { TableToolbar } from '@/components/table/TableToolbar';
import { COVERAGE_STATUS_FILTERS } from '@/features/academic-structure/lib/preceptorCoverage';

export function CoverageFilters({ search, onSearchChange, activeFilters, onClearFilters, status, onStatusChange, counts }) {
  return (
    <div className="flex flex-col gap-3">
      <div className="flex flex-wrap items-center gap-x-3 gap-y-2">
        <span className="text-size-13 font-semibold text-ink-soft">Cobertura</span>
        <KpiSegmentedGroup label="Estado de la cobertura" className="max-sm:flex max-sm:flex-col">
          {COVERAGE_STATUS_FILTERS.map((filter) => (
            <KpiFilterChip
              key={filter.value}
              variant="segmented"
              label={filter.label}
              count={counts[filter.value] ?? '–'}
              pressed={status === filter.value}
              onClick={() => onStatusChange(filter.value)}
            />
          ))}
        </KpiSegmentedGroup>
      </div>
      <TableToolbar
        search={search}
        onSearchChange={onSearchChange}
        searchLabel="Buscar comisión o preceptor"
        searchPlaceholder="Buscar comisión o preceptor"
        activeFilters={activeFilters}
        onClearFilters={onClearFilters}
      />
    </div>
  );
}
