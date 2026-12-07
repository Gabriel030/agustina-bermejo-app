import { Search } from 'lucide-react';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { Input } from '@/components/ui/input';
import { NativeSelect } from '@/components/ui/native-select';
import { COVERAGE_KIND_OPTIONS, COVERAGE_STATUS_FILTERS } from '@/features/academic-structure/lib/preceptorCoverage';

export function CoverageFilters({ search, onSearchChange, kind, onKindChange, status, onStatusChange, counts }) {
  return (
    <div className="flex flex-col gap-3">
      <div className="flex flex-wrap items-end gap-3">
        <div className="relative min-w-0 flex-1 basis-64">
          <Search className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-ink-faint" aria-hidden="true" />
          <Input
            type="search"
            aria-label="Buscar comisión o preceptor"
            placeholder="Buscar comisión o preceptor"
            value={search}
            onChange={(event) => onSearchChange(event.target.value)}
            className="pl-9"
          />
        </div>
        <label className="flex w-full flex-col gap-1.5 text-size-12 font-semibold text-ink-soft sm:w-56">
          Tipo
          <NativeSelect value={kind} onChange={(event) => onKindChange(event.target.value)}>
            {COVERAGE_KIND_OPTIONS.map((option) => (
              <option key={option.value} value={option.value}>
                {option.label}
              </option>
            ))}
          </NativeSelect>
        </label>
      </div>
      <KpiSegmentedGroup label="Estado de la cobertura" className="max-sm:flex max-sm:flex-col">
        {COVERAGE_STATUS_FILTERS.map((filter) => (
          <KpiFilterChip
            key={filter.value}
            variant="segmented"
            label={filter.label}
            count={counts[filter.value] ?? '–'}
            countFirst
            pressed={status === filter.value}
            onClick={() => onStatusChange(filter.value)}
          />
        ))}
      </KpiSegmentedGroup>
    </div>
  );
}
