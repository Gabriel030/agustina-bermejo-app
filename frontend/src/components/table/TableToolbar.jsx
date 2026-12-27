import { useEffect, useState } from 'react';
import { SearchInput } from '@/components/Buscador';
import { InfoTip } from '@/components/charts/InfoTip';
import { FILTER_DEBOUNCE_MS } from './ColumnFilter';
import { FilterSummary } from './FilterSummary';

function SearchBox({ value, onChange, label, placeholder }) {
  const [draft, setDraft] = useState(null);

  useEffect(() => {
    if (draft === null) return undefined;
    const timer = setTimeout(() => {
      onChange(draft);
      setDraft(null);
    }, FILTER_DEBOUNCE_MS);
    return () => clearTimeout(timer);
  }, [draft, onChange]);

  return (
    <SearchInput
      ariaLabel={label}
      placeholder={placeholder}
      value={draft ?? value ?? ''}
      onChange={(event) => setDraft(event.target.value)}
      className="md:w-full md:max-w-none"
    />
  );
}

export function TableToolbar({ search, onSearchChange, searchLabel = 'Buscar', searchPlaceholder = 'Buscar…', activeFilters = 0, activeFiltersDescription, onClearFilters, searchHint, children }) {
  return (
    <div className="flex flex-wrap items-center gap-x-4 gap-y-2">
      {onSearchChange && (
        <div className="flex w-full min-w-52 items-center gap-1 md:w-1/3 md:max-w-sm">
          <SearchBox value={search} onChange={onSearchChange} label={searchLabel} placeholder={searchPlaceholder} />
          {searchHint && <InfoTip label="Cómo buscar y filtrar">{searchHint}</InfoTip>}
        </div>
      )}
      <div className="max-md:hidden">
        <FilterSummary count={activeFilters} description={activeFiltersDescription} onClear={onClearFilters} />
      </div>
      {children && <div className="ml-auto flex items-center gap-2">{children}</div>}
    </div>
  );
}
