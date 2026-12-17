import { useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { ClipboardList, PenLine, Lock } from 'lucide-react';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { DataTable } from '@/components/table/DataTable';
import { Button } from '@/components/ui/button';
import { useCurriculumPlans, useProgramCohorts, usePrograms } from '@/features/academic-structure';
import { ReportSignatoriesDialog } from '@/features/reports/components/ReportSignatoriesDialog';
import { StatusMatrixExportMenu } from '@/features/reports/components/StatusMatrixExportMenu';
import { StatusMatrixExportStatus } from '@/features/reports/components/StatusMatrixExportStatus';
import { StatusMatrixFilters } from '@/features/reports/components/StatusMatrixFilters';
import { buildStatusMatrixColumns } from '@/features/reports/components/statusMatrixColumns';
import { useExportStatusMatrix } from '@/features/reports/hooks/useExportStatusMatrix';
import { useStatusMatrix } from '@/features/reports/hooks/useStatusMatrix';
import {
  STATUS_MATRIX_PAGE_SIZE,
  STATUS_MATRIX_SEARCH_DEBOUNCE_MS,
  applyStatusMatrixFilterChanges,
  cohortsOfPlan,
  countActiveStatusMatrixFilters,
  readStatusMatrixFilters,
} from '@/features/reports/lib/statusMatrix';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { useDebouncedValue } from '@/hooks/useDebouncedValue';

const EMPTY_SUBJECTS = [];
const CLEARED_FILTERS = { cohortId: '', entryYear: '', cell: '', remainingSubjects: false, pendingFinals: false, retakes: false };

function exportStateOf(exportMatrix) {
  if (exportMatrix.isPending) return 'busy';
  if (exportMatrix.isError) return 'error';
  if (exportMatrix.isSuccess) return 'done';
  return 'idle';
}

function StatusMatrixForbidden() {
  return (
    <Card role="alert" className="flex flex-col p-12">
      <EmptyState icon={Lock} title="No tenés permiso para ver esta matriz" description="Pedile acceso a Dirección." />
    </Card>
  );
}

export function StatusMatrixPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const filters = readStatusMatrixFilters(searchParams);
  const [searchText, setSearchText] = useState('');
  const search = useDebouncedValue(searchText, STATUS_MATRIX_SEARCH_DEBOUNCE_MS);
  const [page, setPage] = useState(1);
  const [signersOpen, setSignersOpen] = useState(false);
  const { permissionCodes } = useMyPermissions();
  const programs = usePrograms();
  const plans = useCurriculumPlans(filters.programId || null);
  const cohorts = useProgramCohorts(filters.programId || null);
  const matrix = useStatusMatrix(filters, search, page);
  const exportMatrix = useExportStatusMatrix(filters, search);

  const canExport = permissionCodes?.has('reports.export') ?? false;
  const canReadPersonalData = permissionCodes?.has('identity.export_personal_data') ?? false;
  const canConfigureSignatories = permissionCodes?.has('reports.configure_signatories') ?? false;
  const activeCount = countActiveStatusMatrixFilters(filters, search);
  const subjects = matrix.data?.subjects ?? EMPTY_SUBJECTS;
  const total = matrix.data?.totalElements ?? 0;
  const totalPages = Math.max(1, Math.ceil(total / STATUS_MATRIX_PAGE_SIZE));
  const program = (programs.data ?? []).find((item) => String(item.id) === filters.programId);
  const plan = (plans.data ?? []).find((item) => String(item.id) === filters.planId);
  const description = matrix.data
    ? [program?.name, plan?.name, `${subjects.length} materias`, `${total} alumnos`].filter(Boolean).join(' · ')
    : 'Estado de cada alumno en cada materia del plan';

  function changeFilters(changes) {
    setPage(1);
    setSearchParams((previous) => applyStatusMatrixFilterChanges(previous, changes), { replace: true });
  }

  function changeSearch(value) {
    setSearchText(value);
    setPage(1);
  }

  function clearFilters() {
    setSearchText('');
    changeFilters({ ...CLEARED_FILTERS, sort: 'NAME' });
  }

  function renderMatrix() {
    if (!filters.planId) {
      return (
        <EmptyState
          icon={<ClipboardList className="size-8 text-ink-faint" aria-hidden="true" />}
          title="Elegí un plan para ver la matriz"
          description="Primero la carrera y después su plan de estudios."
        />
      );
    }
    if (matrix.error?.status === 403) return <StatusMatrixForbidden />;
    return (
      <DataTable
        manual
        columns={buildStatusMatrixColumns(subjects)}
        data={matrix.data?.items}
        getRowId={(item) => String(item.enrollmentId)}
        isLoading={matrix.isPending}
        isError={matrix.isError && !matrix.data}
        onRetry={matrix.refetch}
        errorMessage="No pudimos cargar la matriz."
        isFetching={matrix.isFetching && !matrix.isPending}
        pagination={{ page, totalPages, totalCount: total }}
        onPageChange={setPage}
        mobileLayout="cards"
        minWidth={Math.max(640, 240 + subjects.length * 150)}
        emptyState={
          activeCount > 0 ? (
            <EmptyState
              icon={<ClipboardList className="size-8 text-ink-faint" aria-hidden="true" />}
              title="No hay alumnos con estos filtros"
              description="Probá quitando alguno."
              action={
                <Button variant="outline" onClick={clearFilters}>
                  Limpiar filtros
                </Button>
              }
            />
          ) : (
            <EmptyState title="Este plan todavía no tiene alumnos" description="Cuando se inscriban, aparecen acá." />
          )
        }
      />
    );
  }

  return (
    <PageContainer
      title="Matriz de estados por materia"
      description={description}
      action={
        <div className="flex flex-wrap items-start justify-end gap-2">
          <Button type="button" variant="outline" onClick={() => setSignersOpen(true)}>
            <PenLine className="size-4" aria-hidden="true" />
            {canConfigureSignatories ? 'Firmantes' : 'Ver firmantes'}
          </Button>
          <StatusMatrixExportMenu
            canExport={canExport}
            canReadPersonalData={canReadPersonalData}
            exporting={exportMatrix.isPending}
            pendingFormat={exportMatrix.variables}
            onExport={(format) => exportMatrix.mutate(format)}
          />
        </div>
      }
    >
      <StatusMatrixExportStatus
        state={exportStateOf(exportMatrix)}
        format={exportMatrix.variables}
        filename={exportMatrix.data}
        onRetry={() => exportMatrix.mutate(exportMatrix.variables)}
      />
      <StatusMatrixFilters
        filters={filters}
        search={searchText}
        activeCount={activeCount}
        programs={programs.data}
        plans={plans.data}
        cohorts={cohortsOfPlan(cohorts.data, filters.planId)}
        onFiltersChange={changeFilters}
        onSearchChange={changeSearch}
        onClearFilters={clearFilters}
      />
      {renderMatrix()}
      {signersOpen && <ReportSignatoriesDialog canConfigure={canConfigureSignatories} onClose={() => setSignersOpen(false)} />}
    </PageContainer>
  );
}
