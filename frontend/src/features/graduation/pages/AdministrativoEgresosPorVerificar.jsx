import { useMemo, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { PageContainer } from '@/components/PageContainer';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { TableToolbar } from '@/components/table/TableToolbar';
import { countActiveFilters } from '@/components/table/filterState';
import { VerificationTable } from '@/features/graduation/components/VerificationTable';
import { useEgresosPorVerificar, useHistorialVerificacionEgresos } from '@/features/graduation/hooks/useGraduation';

function normalizeText(text) {
  return text.normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase();
}

export function AdministrativoEgresosPorVerificar() {
  const [searchParams, setSearchParams] = useSearchParams();
  const isHistory = searchParams.get('tab') === 'historial';
  const search = searchParams.get('q') ?? '';
  const [columnFilters, setColumnFilters] = useState([]);

  const pending = useEgresosPorVerificar();
  const history = useHistorialVerificacionEgresos();
  const active = isHistory ? history : pending;

  const rows = useMemo(() => {
    const term = normalizeText(search);
    return (active.data ?? []).filter((item) => normalizeText(`${item.studentName} ${item.programName}`).includes(term));
  }, [active.data, search]);

  function updateParams(changes) {
    setSearchParams(
      (current) => {
        const next = new URLSearchParams(current);
        Object.entries(changes).forEach(([key, value]) => (value ? next.set(key, value) : next.delete(key)));
        return next;
      },
      { replace: true },
    );
  }

  function changeTab(historial) {
    setColumnFilters([]);
    updateParams({ tab: historial ? 'historial' : '' });
  }

  return (
    <PageContainer
      title="Egresos por verificar"
      description="Egresados que piden su certificado: verificá que cumplan los requisitos antes de emitirlo."
    >
      <KpiSegmentedGroup label="Filtrar por estado">
        <KpiFilterChip variant="segmented" label="Por verificar" count={pending.data?.length} pressed={!isHistory} onClick={() => changeTab(false)} />
        <KpiFilterChip variant="segmented" label="Historial" count={history.isLoading ? undefined : history.data.length} pressed={isHistory} onClick={() => changeTab(true)} />
      </KpiSegmentedGroup>

      <TableToolbar
        search={search}
        onSearchChange={(value) => updateParams({ q: value })}
        searchLabel="Buscar por alumno o carrera"
        searchPlaceholder="Buscar por alumno o carrera"
        activeFilters={countActiveFilters(columnFilters)}
        onClearFilters={() => setColumnFilters([])}
      />

      <VerificationTable
        key={isHistory ? 'historial' : 'pendientes'}
        rows={rows}
        isHistory={isHistory}
        query={search}
        isLoading={active.isLoading}
        isError={active.isError}
        onRetry={active.refetch}
        columnFilters={columnFilters}
        onColumnFiltersChange={setColumnFilters}
      />
    </PageContainer>
  );
}
