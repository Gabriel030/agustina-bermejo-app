import { useCallback, useEffect, useMemo, useRef } from 'react';
import { useSearchParams } from 'react-router-dom';
import { parseGridState, serializeGridState } from '@/features/crm/lib/gridState';

export function useGridUrlState(columns, defaults = {}) {
  const [searchParams, setSearchParams] = useSearchParams();
  const grid = useMemo(() => parseGridState(searchParams, columns, defaults), [searchParams, columns, defaults]);
  const latest = useRef(grid);

  useEffect(() => {
    latest.current = grid;
  }, [grid]);

  const update = useCallback(
    (patch) => {
      latest.current = { ...latest.current, ...patch };
      setSearchParams((current) => serializeGridState(current, latest.current, columns, defaults), { replace: true });
    },
    [columns, defaults, setSearchParams],
  );

  return { grid, update };
}
