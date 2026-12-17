import { useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { toast } from '@/components/ui/toast-store';
import { PageContainer } from '@/components/PageContainer';
import { EmptyState } from '@/components/EmptyState';
import { Notice } from '@/components/Notice';
import { StickyActionBar } from '@/components/StickyActionBar';
import { TabCount } from '@/components/TabCount';
import { Button } from '@/components/ui/button';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { CoverageAccessDenied } from '@/features/academic-structure/components/CoverageAccessDenied';
import { CoverageFilters } from '@/features/academic-structure/components/CoverageFilters';
import { CoverageLoadError } from '@/features/academic-structure/components/CoverageLoadError';
import { CoverageTargetsTable } from '@/features/academic-structure/components/CoverageTargetsTable';
import { usePreceptorReplacements } from '@/features/academic-structure/hooks/usePreceptorReplacements';
import { PreceptorReplacementCreateDialog } from '@/features/academic-structure/components/PreceptorReplacementCreateDialog';
import { PreceptorReplacementsPanel } from '@/features/academic-structure/components/PreceptorReplacementsPanel';
import { ReassignPreceptorCoverageDialog } from '@/features/academic-structure/components/ReassignPreceptorCoverageDialog';
import { usePreceptorCoverageTargets } from '@/features/academic-structure/hooks/usePreceptorCoverage';
import { useRoleBasePath } from '@/features/academic-structure/hooks/useRoleBasePath';
import {
  COVERAGE_DEFAULT_STATUS,
  COVERAGE_PAGE_SIZE,
  coverageTargetId,
  coverageWarning,
  isSelectableTarget,
  selectionSummary,
  singleCoverageKind,
} from '@/features/academic-structure/lib/preceptorCoverage';
import { useDebouncedValue } from '@/hooks/useDebouncedValue';

const SEARCH_DEBOUNCE_MS = 300;
const PAGE_PARAM = 'pagina';
const TAB_PARAM = 'tab';
const REPLACEMENTS_TAB = 'licencias';
const PAGE_DESCRIPTION = 'Qué comisiones tienen preceptor, licencias y reemplazos.';

function emptyMessageFor({ status, hasFilters }) {
  if (hasFilters) {
    return <EmptyState variant="filtered" title="Ninguna comisión coincide con estos filtros" description="Probá quitar algún filtro para ver más resultados." />;
  }
  if (status === 'WITH_ACTIVE_REPLACEMENT') {
    return <EmptyState title="No hay comisiones con reemplazo vigente" description="Cuando un reemplazo esté en curso, la comisión aparece acá." />;
  }
  if (status === 'WITHOUT_ACTIVE_PRECEPTOR') {
    return <EmptyState title="No hay comisiones sin preceptor activo" description="Cuando se dé de baja un preceptor con comisiones, aparecen acá." />;
  }
  return <EmptyState title="Todavía no hay comisiones para mostrar" description="Las comisiones y cohortes con preceptor aparecen acá." />;
}

function resolveFilters(updater, current) {
  return typeof updater === 'function' ? updater(current) : updater;
}

export function PreceptorCoverage() {
  const basePath = useRoleBasePath();
  const [searchParams, setSearchParams] = useSearchParams();
  const page = Math.max(1, Number(searchParams.get(PAGE_PARAM)) || 1);
  const [status, setStatus] = useState(COVERAGE_DEFAULT_STATUS);
  const [filters, setFilters] = useState([]);
  const [search, setSearch] = useState('');
  const debouncedSearch = useDebouncedValue(search, SEARCH_DEBOUNCE_MS);
  const [selection, setSelection] = useState({});
  const [reassigning, setReassigning] = useState(null);
  const [registeringLeave, setRegisteringLeave] = useState(false);
  const replacements = usePreceptorReplacements();

  const kind = singleCoverageKind(filters);
  const activeFilters = filters.filter((filter) => filter.value?.length).length;
  const listFilters = { kind, search: debouncedSearch };
  const listQuery = usePreceptorCoverageTargets({ ...listFilters, status, page: page - 1 });
  const withoutCount = usePreceptorCoverageTargets({ ...listFilters, status: 'WITHOUT_ACTIVE_PRECEPTOR', size: 1 });
  const withReplacementCount = usePreceptorCoverageTargets({ ...listFilters, status: 'WITH_ACTIVE_REPLACEMENT', size: 1 });

  const counts = {
    WITHOUT_ACTIVE_PRECEPTOR: withoutCount.data?.totalElements,
    WITH_ACTIVE_REPLACEMENT: withReplacementCount.data?.totalElements,
    ALL: status === 'ALL' ? listQuery.data?.totalElements : undefined,
  };
  if (counts.ALL === undefined && counts.WITHOUT_ACTIVE_PRECEPTOR !== undefined && counts.WITH_ACTIVE_REPLACEMENT !== undefined) {
    counts.ALL = counts.WITHOUT_ACTIVE_PRECEPTOR + counts.WITH_ACTIVE_REPLACEMENT;
  }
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
    setReassigning(null);
    setSelection({});
    toast.success(summary);
  }

  function refreshList() {
    setReassigning(null);
    setSelection({});
  }

  if (listQuery.error?.status === 403) {
    return (
      <PageContainer title="Preceptores" description={PAGE_DESCRIPTION}>
        <CoverageAccessDenied homePath={`${basePath}/inicio`} />
      </PageContainer>
    );
  }

  const withoutPreceptor = counts.WITHOUT_ACTIVE_PRECEPTOR;

  return (
    <PageContainer
      title="Preceptores"
      description={PAGE_DESCRIPTION}
      action={
        <Button type="button" variant="primary" className="min-h-11 max-sm:w-full" onClick={() => setRegisteringLeave(true)}>
          Registrar licencia
        </Button>
      }
    >
      <Tabs defaultValue={searchParams.get(TAB_PARAM) === REPLACEMENTS_TAB ? REPLACEMENTS_TAB : 'cobertura'} className="flex flex-col gap-4">
        <TabsList variant="line">
          <TabsTrigger value="cobertura">
            Cobertura
            <span aria-hidden="true">
              <TabCount count={counts.ALL} />
            </span>
          </TabsTrigger>
          <TabsTrigger value={REPLACEMENTS_TAB}>
            Licencias y reemplazos
            <span aria-hidden="true">
              <TabCount count={replacements.data?.length} />
            </span>
          </TabsTrigger>
        </TabsList>
        <TabsContent value="cobertura" className="flex flex-col gap-4">
          {withoutPreceptor > 0 && (
            <Notice tone="warning" role="status">
              {coverageWarning(withoutPreceptor)}
            </Notice>
          )}
          <CoverageFilters
            search={search}
            onSearchChange={(value) => changeFilter(() => setSearch(value))}
            activeFilters={activeFilters}
            onClearFilters={() => changeFilter(() => setFilters([]))}
            status={status}
            onStatusChange={(value) => changeFilter(() => setStatus(value))}
            counts={counts}
          />
          {listQuery.isError ? (
            <CoverageLoadError title="No pudimos cargar el listado" onRetry={listQuery.refetch} />
          ) : (
            <CoverageTargetsTable
              targets={targets}
              isLoading={listQuery.isLoading}
              selection={selection}
              onToggleTarget={toggleTarget}
              onToggleAllOnPage={toggleAllOnPage}
              onAssign={(target) => setReassigning([target])}
              emptyState={emptyMessageFor({ status, hasFilters: Boolean(debouncedSearch) || activeFilters > 0 })}
              pagination={{ page, totalPages, totalCount: total }}
              onPageChange={goToPage}
              columnFilters={filters}
              onColumnFiltersChange={(updater) => changeFilter(() => setFilters(resolveFilters(updater, filters)))}
            />
          )}
          {selectedTargets.length > 0 && (
            <StickyActionBar summary={selectionSummary(selectedTargets.length)} aria-label="Acciones de la selección">
              <Button type="button" variant="outline" onClick={() => setSelection({})}>
                Limpiar selección
              </Button>
              <Button type="button" variant="primary" onClick={() => setReassigning(selectedTargets)}>
                Reasignar preceptor
              </Button>
            </StickyActionBar>
          )}
        </TabsContent>
        <TabsContent value={REPLACEMENTS_TAB}>
          <PreceptorReplacementsPanel />
        </TabsContent>
      </Tabs>
      {registeringLeave && <PreceptorReplacementCreateDialog onClose={() => setRegisteringLeave(false)} />}
      {reassigning && (
        <ReassignPreceptorCoverageDialog
          targets={reassigning}
          onClose={() => setReassigning(null)}
          onDone={finishReassignment}
          onRefreshList={refreshList}
        />
      )}
    </PageContainer>
  );
}
