import { useMemo, useState } from 'react';
import { PageContainer } from '@/components/PageContainer';
import { InfoTip } from '@/components/InfoTip';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Button } from '@/components/ui/button';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { countActiveFilters } from '@/components/table/filterState';
import { buildEvaluationSchemeColumns } from '@/features/evaluation/components/evaluationSchemeColumns';
import { EvaluationSchemeSheet } from '@/features/evaluation/components/EvaluationSchemeSheet';
import { useEvaluationSchemes } from '@/features/evaluation/hooks/useEvaluationConfig';
import { SCHEME_SHEET_MODE } from '@/features/evaluation/lib/schemeSheet';

const PAGE_DESCRIPTION = 'Política institucional: mínimos, promoción y régimen. Se usan al definir cada materia y las comisiones los heredan.';

export function DirectorEsquemasEvaluacion() {
  const { data: schemes, isLoading, isError, error, refetch } = useEvaluationSchemes();
  const [target, setTarget] = useState(null);
  const [query, setQuery] = useState('');
  const [columnFilters, setColumnFilters] = useState([]);
  const columns = useMemo(
    () =>
      buildEvaluationSchemeColumns({
        onEdit: (scheme) => setTarget({ mode: SCHEME_SHEET_MODE.EDIT, scheme }),
        onDuplicate: (scheme) => setTarget({ mode: SCHEME_SHEET_MODE.DUPLICATE, scheme }),
      }),
    [],
  );
  const needle = query.trim().toLowerCase();
  const rows = (schemes ?? []).filter((scheme) => scheme.name.toLowerCase().includes(needle));
  const activeFilters = countActiveFilters(columnFilters) + (needle ? 1 : 0);

  function clearFilters() {
    setQuery('');
    setColumnFilters([]);
  }

  const newSchemeButton = (
    <Button type="button" variant="primary" className="min-h-11 md:min-h-8" onClick={() => setTarget({ mode: SCHEME_SHEET_MODE.CREATE })}>
      Nuevo esquema
    </Button>
  );
  const titleHelp = (
    <InfoTip label="Cómo se usan los esquemas">
      <p>Un esquema «En uso» ya está asignado a alguna materia o comisión y no se puede editar más: duplicalo o creá uno nuevo si cambia la normativa.</p>
      <p className="mt-2">Los esquemas también se crean al definir una materia; acá los ves y los reutilizás.</p>
    </InfoTip>
  );

  if (isError && !schemes) {
    return (
      <PageContainer title="Esquemas de evaluación" titleHelp={titleHelp} description={PAGE_DESCRIPTION}>
        <LoadErrorState error={error} onRetry={refetch} resource="los esquemas" />
      </PageContainer>
    );
  }

  return (
    <PageContainer title="Esquemas de evaluación" titleHelp={titleHelp} description={PAGE_DESCRIPTION} action={newSchemeButton}>
      <div className="flex flex-col gap-3">
        <TableToolbar
          search={query}
          onSearchChange={setQuery}
          searchLabel="Buscar esquema"
          searchPlaceholder="Buscar esquema"
          activeFilters={activeFilters}
          onClearFilters={clearFilters}
        />
        <DataTable
          compact
          columns={columns}
          data={rows}
          onRowClick={(scheme) => setTarget({ mode: SCHEME_SHEET_MODE.EDIT, scheme })}
          isRowClickable={(scheme) => !scheme.inUse}
          getRowId={(scheme) => String(scheme.id)}
          minWidth={900}
          isLoading={isLoading}
          caption="Esquemas de evaluación"
          columnFilters={columnFilters}
          onColumnFiltersChange={setColumnFilters}
          emptyState={
            activeFilters > 0 ? (
              <EmptyState variant="filtered" title="Ningún esquema coincide" description="Probá con otra búsqueda o quitá los filtros." onClearFilters={clearFilters} />
            ) : (
              <EmptyState title="No hay esquemas todavía" description="Creá el primero con «Nuevo esquema»." />
            )
          }
        />
      </div>
      <EvaluationSchemeSheet target={target} schemes={schemes ?? []} onClose={() => setTarget(null)} />
    </PageContainer>
  );
}
