import { useEffect, useState } from 'react';
import { Search } from 'lucide-react';
import { Input } from '@/components/ui/input';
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
    <div className="relative min-w-0 flex-1">
      <Search aria-hidden="true" className="pointer-events-none absolute top-1/2 left-2.5 size-4 -translate-y-1/2 text-ink-faint" />
      <Input
        type="search"
        aria-label={label}
        placeholder={placeholder}
        value={draft ?? value ?? ''}
        className="pl-8 max-md:h-11"
        onChange={(event) => setDraft(event.target.value)}
      />
    </div>
  );
}

export function TableToolbar({ search, onSearchChange, searchLabel = 'Buscar', searchPlaceholder = 'Buscar…', activeFilters = 0, onClearFilters, searchHint, children }) {
  return (
    <div className="flex flex-wrap items-center gap-x-4 gap-y-2">
      {onSearchChange && (
        <div className="flex min-w-52 max-w-md flex-1 items-center gap-1">
          <SearchBox value={search} onChange={onSearchChange} label={searchLabel} placeholder={searchPlaceholder} />
          {searchHint && <InfoTip label="Cómo buscar y filtrar">{searchHint}</InfoTip>}
        </div>
      )}
      <div className="max-md:hidden">
        <FilterSummary count={activeFilters} onClear={onClearFilters} />
      </div>
      {children && <div className="ml-auto flex items-center gap-2">{children}</div>}
    </div>
  );
}
