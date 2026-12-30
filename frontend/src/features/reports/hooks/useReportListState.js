import { useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { useDebouncedValue } from '@/hooks/useDebouncedValue';
import { REPORT_SEARCH_DEBOUNCE_MS, applyReportFilterChanges } from '@/features/reports/lib/reportFilters';

export function useReportListState({ readFilters, clearedFilters }) {
  const [searchParams, setSearchParams] = useSearchParams();
  const filters = readFilters(searchParams);
  const [searchText, setSearchText] = useState('');
  const search = useDebouncedValue(searchText, REPORT_SEARCH_DEBOUNCE_MS);
  const [page, setPage] = useState(1);

  function changeFilters(changes) {
    setPage(1);
    setSearchParams((previous) => applyReportFilterChanges(previous, changes), { replace: true });
  }

  function changeSearch(value) {
    setSearchText(value);
    setPage(1);
  }

  function clearFilters() {
    setSearchText('');
    changeFilters(clearedFilters);
  }

  return { filters, search, searchText, page, setPage, changeFilters, changeSearch, clearFilters };
}
