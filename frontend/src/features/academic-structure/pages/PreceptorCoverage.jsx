import { useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { toast } from '@/components/ui/toast-store';
import { PageContainer } from '@/components/PageContainer';
import { Paginador } from '@/components/Paginador';
import { EmptyState } from '@/components/EmptyState';
import { StickyActionBar } from '@/components/StickyActionBar';
import { Button } from '@/components/ui/button';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { CoverageAccessDenied } from '@/features/academic-structure/components/CoverageAccessDenied';
import { CoverageFilters } from '@/features/academic-structure/components/CoverageFilters';
import { CoverageLoadError } from '@/features/academic-structure/components/CoverageLoadError';
import { CoverageTargetsTable } from '@/features/academic-structure/components/CoverageTargetsTable';
import { PreceptorReplacementsPanel } from '@/features/academic-structure/components/PreceptorReplacementsPanel';
import { ReassignPreceptorCoverageDialog } from '@/features/academic-structure/components/ReassignPreceptorCoverageDialog';
import { usePreceptorCoverageTargets } from '@/features/academic-structure/hooks/usePreceptorCoverage';
import { useRoleBasePath } from '@/features/academic-structure/hooks/useRoleBasePath';
import {
  COVERAGE_DEFAULT_KIND,
  COVERAGE_DEFAULT_STATUS,
  COVERAGE_PAGE_SIZE,
  coverageTargetId,
  isSelectableTarget,
  pluralize,
  selectionSummary,
} from '@/features/academic-structure/lib/preceptorCoverage';
import { useDebouncedValue } from '@/hooks/useDebouncedValue';

const SEARCH_DEBOUNCE_MS = 300;
const PAGE_PARAM = 'pagina';
const TAB_PARAM = 'tab';
const REPLACEMENTS_TAB = 'licencias';

function emptyMessageFor({ status, kind, search }) {
  if (search || kind !== COVERAGE_DEFAULT_KIND || status !== COVERAGE_DEFAULT_STATUS) {
    return <EmptyState title="Ninguna comisión coincide con estos filtros" description="Probá quitar algún filtro para ver más resultados." />;
  }
  return <EmptyState title="No hay comisiones sin preceptor activo" description="Cuando se dé de baja un preceptor con comisiones, aparecen acá." />;
}

export function PreceptorCoverage() {
  const basePath = useRoleBasePath();
  const [searchParams, setSearchParams] = useSearchParams();
  const page = Math.max(1, Number(searchParams.get(PAGE_PARAM)) || 1);
  const [status, setStatus] = useState(COVERAGE_DEFAULT_STATUS);
  const [kind, setKind] = useState(COVERAGE_DEFAULT_KIND);
  const [search, setSearch] = useState('');
  const debouncedSearch = useDebouncedValue(search, SEARCH_DEBOUNCE_MS);
  const [selection, setSelection] = useState({});
  const [reassigning, setReassigning] = useState(false);

  const listFilters = { kind, search: debouncedSearch };
  const listQuery = usePreceptorCoverageTargets({ ...listFilters, status, page: page - 1 });
  const withoutCount = usePreceptorCoverageTargets({ ...listFilters, status: 'WITHOUT_ACTIVE_PRECEPTOR', size: 1 });
  const withReplacementCount = usePreceptorCoverageTargets({ ...listFilters, status: 'WITH_ACTIVE_REPLACEMENT', size: 1 });
  const allCount = usePreceptorCoverageTargets({ ...listFilters, status: 'ALL', size: 1 });

  const counts = {
    WITHOUT_ACTIVE_PRECEPTOR: withoutCount.data?.totalElements,
    WITH_ACTIVE_REPLACEMENT: withReplacementCount.data?.totalElements,
    ALL: allCount.data?.totalElements,
  };
  const targets = listQuery.data?.items ?? [];
  const total = listQuery.data?.totalElements ?? 0;
  const totalPages = Math.max(1, Math.ceil(total / COVERAGE_PAGE_SIZE));
  const selectedTargets = Object.values(selection);

  function goToPage(nextPage) {
    setSearchParams((previous) => {
      const params = new URLSearchParams(previous);
      if (nextPage > 1) params.set(PAGE_PARAM, String(nextPage));
      else params.delete(PAGE_PARAM);
      return params;
    });
  }

  function changeFilter(applyChange) {
    setSelection({});
    goToPage(1);
    applyChange();
  }

  function toggleTarget(target) {
    const id = coverageTargetId(target);
    setSelection((current) => {
      const next = { ...current };
      if (next[id]) delete next[id];
      else next[id] = target;
      return next;
    });
  }

  function toggleAllOnPage(checked) {
    setSelection((current) => {
      const next = { ...current };
      targets.filter(isSelectableTarget).forEach((target) => {
        const id = coverageTargetId(target);
        if (checked) next[id] = target;
        else delete next[id];
      });
      return next;
    });
  }

  function finishReassignment(summary) {
    setReassigning(false);
    setSelection({});
    toast.success(summary);
  }

  function refreshList() {
    setReassigning(false);
    setSelection({});
  }

  if (listQuery.error?.status === 403) {
    return (
      <PageContainer title="Preceptores">
        <CoverageAccessDenied homePath={`${basePath}/inicio`} />
      </PageContainer>
    );
  }

  return (
    <PageContainer title="Preceptores">
      <Tabs defaultValue={searchParams.get(TAB_PARAM) === REPLACEMENTS_TAB ? REPLACEMENTS_TAB : 'cobertura'} className="flex flex-col gap-4">
        <TabsList variant="line">
          <TabsTrigger value="cobertura">
            Cobertura
            {withoutCount.data?.totalElements > 0 && (
              <span className="rounded-full bg-danger-bg px-1.5 text-size-12 font-bold tabular-nums text-danger">
                {withoutCount.data.totalElements}
              </span>
            )}
          </TabsTrigger>
          <TabsTrigger value={REPLACEMENTS_TAB}>Licencias y reemplazos</TabsTrigger>
        </TabsList>
        <TabsContent value="cobertura" className="flex flex-col gap-4">
          <CoverageFilters
            search={search}
            onSearchChange={(value) => changeFilter(() => setSearch(value))}
            kind={kind}
            onKindChange={(value) => changeFilter(() => setKind(value))}
            status={status}
            onStatusChange={(value) => changeFilter(() => setStatus(value))}
            counts={counts}
          />
          {listQuery.isError ? (
            <CoverageLoadError title="No pudimos cargar el listado" onRetry={listQuery.refetch} />
          ) : (
            <div className="flex flex-col gap-3">
              <CoverageTargetsTable
                targets={targets}
                isLoading={listQuery.isLoading}
                selection={selection}
                onToggleTarget={toggleTarget}
                onToggleAllOnPage={toggleAllOnPage}
                emptyState={emptyMessageFor({ status, kind, search: debouncedSearch })}
              />
              {total > 0 && (
                <div className="flex flex-wrap items-center justify-between gap-3 text-size-13 text-ink-soft">
                  <span className="tabular-nums">
                    {total} {pluralize(total, 'resultado', 'resultados')} · {selectionSummary(selectedTargets.length)} en total
                  </span>
                  <Paginador page={page} totalPages={totalPages} onChange={goToPage} />
                </div>
              )}
            </div>
          )}
          {selectedTargets.length > 0 && (
            <StickyActionBar summary={selectionSummary(selectedTargets.length)} aria-label="Acciones de la selección">
              <Button type="button" variant="outline" onClick={() => setSelection({})}>
                Limpiar selección
              </Button>
              <Button type="button" variant="primary" onClick={() => setReassigning(true)}>
                Reasignar preceptor
              </Button>
            </StickyActionBar>
          )}
        </TabsContent>
        <TabsContent value={REPLACEMENTS_TAB}>
          <PreceptorReplacementsPanel />
        </TabsContent>
      </Tabs>
      {reassigning && (
        <ReassignPreceptorCoverageDialog
          targets={selectedTargets}
          onClose={() => setReassigning(false)}
          onDone={finishReassignment}
          onRefreshList={refreshList}
        />
      )}
    </PageContainer>
  );
}
