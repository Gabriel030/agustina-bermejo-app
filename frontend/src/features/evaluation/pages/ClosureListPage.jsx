import { useRef, useState } from 'react';
import { useLocation, useNavigate, useSearchParams } from 'react-router-dom';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { InfoTip } from '@/components/charts/InfoTip';
import { Buscador } from '@/components/Buscador';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Button } from '@/components/ui/button';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { DataTable } from '@/components/table/DataTable';
import { EmptyState } from '@/components/EmptyState';
import { useMediaQuery } from '@/hooks/useMediaQuery';
import { useClosureList, useClosureTerms } from '../hooks/useClosureList';
import { buildClosureListColumns } from '../components/closureListColumns';
import { ClosureCardList } from '../components/ClosureCardList';
import { CLOSURE_KPIS, CLOSURE_LIST_PAGE_SIZE, CLOSURE_LIST_STATUS, closureSheetPath } from '../lib/closureList';

function readFilters(searchParams) {
  const status = searchParams.get('status');
  const page = Number(searchParams.get('page'));
  return {
    status: status in CLOSURE_LIST_STATUS ? status : null,
    termId: searchParams.get('termId') ?? '',
    q: searchParams.get('q') ?? '',
    page: Number.isInteger(page) && page > 0 ? page : 1,
  };
}

function useClosureFilters() {
  const [searchParams, setSearchParams] = useSearchParams();
  const filters = readFilters(searchParams);
  const update = (changes) => {
    const next = { ...filters, page: 1, ...changes };
    const params = new URLSearchParams();
    if (next.status) params.set('status', next.status);
    if (next.termId) params.set('termId', next.termId);
    if (next.q) params.set('q', next.q);
    if (next.page > 1) params.set('page', String(next.page));
    setSearchParams(params, { replace: true });
  };
  return { filters, update };
}

const PAGE_HELP = (
  <InfoTip label="Qué es esta pantalla">
    Aprobá el acta de cada comisión cuando el docente confirmó la planilla. Ordenadas: las confirmadas por el docente primero.
  </InfoTip>
);

export function ClosureListPage({ role }) {
  const navigate = useNavigate();
  const location = useLocation();
  const from = `${location.pathname}${location.search}`;
  const isMobile = useMediaQuery('(max-width: 767px)');
  const { filters, update } = useClosureFilters();
  const [searchText, setSearchText] = useState(filters.q);
  const searchTimer = useRef(null);
  const { data, isLoading, isError, error, refetch } = useClosureList(filters);
  const { data: terms = [] } = useClosureTerms();

  const changeSearch = (text) => {
    setSearchText(text);
    clearTimeout(searchTimer.current);
    searchTimer.current = setTimeout(() => update({ q: text.trim() }), 300);
  };

  const hasFilters = Boolean(filters.status || filters.termId || filters.q);
  const clearFilters = () => {
    clearTimeout(searchTimer.current);
    setSearchText('');
    update({ status: null, termId: '', q: '' });
  };

  if (isError && !data) {
    return (
      <PageContainer title="Cierres de comisión" titleHelp={PAGE_HELP}>
        <LoadErrorState error={error} resource="los cierres de comisión" onRetry={refetch} distinguishForbidden />
      </PageContainer>
    );
  }

  const total = data?.totalElements ?? 0;
  const totalPages = Math.max(1, Math.ceil(total / CLOSURE_LIST_PAGE_SIZE));

  return (
    <PageContainer title="Cierres de comisión" titleHelp={PAGE_HELP}>
      <KpiSegmentedGroup label="Filtrar por estado del cierre">
        {CLOSURE_KPIS.map((kpi) => (
          <KpiFilterChip
            key={kpi.countKey}
            variant="segmented"
            label={kpi.label}
            count={data ? data.counts[kpi.countKey] : '–'}
            pressed={filters.status === kpi.status}
            onClick={() => update({ status: filters.status === kpi.status ? null : kpi.status })}
          />
        ))}
      </KpiSegmentedGroup>
      <Card className="flex flex-col gap-3 p-4">
        <div className="flex flex-wrap items-center gap-3">
          <Buscador value={searchText} onChange={changeSearch} placeholder="Buscar por materia o comisión" />
          <NativeSelect
            aria-label="Término"
            className="w-auto min-w-48"
            value={filters.termId}
            onChange={(event) => update({ termId: event.target.value })}
          >
            <NativeSelectOption value="">Todos los términos</NativeSelectOption>
            {terms.map((term) => (
              <NativeSelectOption key={term.id} value={String(term.id)}>
                {term.description}
              </NativeSelectOption>
            ))}
          </NativeSelect>
          {hasFilters && (
            <Button variant="link" type="button" onClick={clearFilters}>
              Limpiar filtros
            </Button>
          )}
          <span role="status" aria-live="polite" className="text-size-14 text-ink-soft sm:ml-auto">
            {data ? `${total} ${total === 1 ? 'comisión' : 'comisiones'}` : ''}
          </span>
        </div>
        {isMobile && data?.items?.length ? (
          <ClosureCardList items={data.items} role={role} from={from} />
        ) : (
          <DataTable
            pagination={{ page: filters.page, totalPages: totalPages, totalCount: total }}
            onPageChange={(page) => update({ page })}
            columns={buildClosureListColumns(role, from)}
            data={data?.items}
            getRowId={(item) => `${item.sectionKind}-${item.sectionId}`}
            isLoading={isLoading}
            minWidth={1040}
            className="table-fixed"
            onRowClick={(item) => navigate(closureSheetPath(role, item), { state: { from } })}
            emptyState={
              hasFilters ? (
                <EmptyState
                  variant="filtered"
                  title="Ninguna comisión coincide con la búsqueda"
                  description="Probá con otro nombre o quitá los filtros."
                />
              ) : (
                <EmptyState
                  title="Todavía no hay cierres de comisión"
                  description="Cuando una comisión termine de cursarse, aparece acá para cerrarla."
                />
              )
            }
          />
        )}
      </Card>
    </PageContainer>
  );
}
