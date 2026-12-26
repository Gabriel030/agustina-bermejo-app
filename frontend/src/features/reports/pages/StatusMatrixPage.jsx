import { useState } from 'react';
import { PenLine } from 'lucide-react';
import { PageContainer } from '@/components/PageContainer';
import { Buscador } from '@/components/Buscador';
import { Button } from '@/components/ui/button';
import { useCurriculumPlans, useProgramCohorts, usePrograms } from '@/features/academic-structure';
import { ReportSignatoriesDialog } from '@/features/reports/components/ReportSignatoriesDialog';
import { ReportExportMenu } from '@/features/reports/components/ReportExportMenu';
import { ReportExportStatus } from '@/features/reports/components/ReportExportStatus';
import { ReportResults } from '@/features/reports/components/ReportResults';
import { StatusMatrixFilters } from '@/features/reports/components/StatusMatrixFilters';
import { buildStatusMatrixColumns } from '@/features/reports/components/statusMatrixColumns';
import { useExportReport } from '@/features/reports/hooks/useExportReport';
import { useReportListState } from '@/features/reports/hooks/useReportListState';
import { useReportRows } from '@/features/reports/hooks/useReportRows';
import { exportStateOf } from '@/features/reports/lib/reportExport';
import {
  STATUS_MATRIX_PAGE_SIZE,
  STATUS_MATRIX_REPORT_PATH,
  countActiveStatusMatrixFilters,
  readStatusMatrixFilters,
  statusMatrixSearchParams,
} from '@/features/reports/lib/statusMatrix';
import { useMyPermissions } from '@/hooks/useMyPermissions';

const EMPTY_SUBJECTS = [];
const CLEARED_FILTERS = { cohortId: '', entryYear: '', cell: '', remainingSubjects: false, pendingFinals: false, retakes: false, sort: 'NAME' };
const COPY = {
  planPromptTitle: 'Elegí un plan para ver la matriz',
  forbiddenTitle: 'No tenés permiso para ver esta matriz',
  errorMessage: 'No pudimos cargar la matriz.',
  emptyTitle: 'Este plan todavía no tiene alumnos',
  emptyDescription: 'Cuando se inscriban, aparecen acá.',
};

export function StatusMatrixPage() {
  const list = useReportListState({ readFilters: readStatusMatrixFilters, clearedFilters: CLEARED_FILTERS });
  const { filters, search, searchText, page, setPage, changeFilters, changeSearch, clearFilters } = list;
  const [signersOpen, setSignersOpen] = useState(false);
  const { permissionCodes } = useMyPermissions();
  const programs = usePrograms();
  const plans = useCurriculumPlans(filters.programId || null);
  const cohorts = useProgramCohorts(filters.programId || null);
  const query = statusMatrixSearchParams(filters, search);
  const matrix = useReportRows({ reportPath: STATUS_MATRIX_REPORT_PATH, query, page, pageSize: STATUS_MATRIX_PAGE_SIZE, enabled: Boolean(filters.planId) });
  const exportMatrix = useExportReport({ reportPath: STATUS_MATRIX_REPORT_PATH, query });

  const canExport = permissionCodes?.has('reports.export') ?? false;
  const canReadPersonalData = permissionCodes?.has('identity.export_personal_data') ?? false;
  const canConfigureSignatories = permissionCodes?.has('reports.configure_signatories') ?? false;
  const activeCount = countActiveStatusMatrixFilters(filters, search);
  const subjects = matrix.data?.subjects ?? EMPTY_SUBJECTS;

  return (
    <PageContainer
      title="Matriz de estados por materia"
      description="Cada alumno del plan, materia por materia. Exportala en PDF con membrete o en planilla."
      action={
        <div className="flex flex-wrap items-start justify-end gap-2">
          <Button type="button" variant="outline" onClick={() => setSignersOpen(true)}>
            <PenLine className="size-4" aria-hidden="true" />
            {canConfigureSignatories ? 'Firmantes del reporte' : 'Ver firmantes del reporte'}
          </Button>
          <ReportExportMenu
            canExport={canExport}
            canReadPersonalData={canReadPersonalData}
            exporting={exportMatrix.isPending}
            pendingFormat={exportMatrix.variables}
            onExport={(format) => exportMatrix.mutate(format)}
          />
        </div>
      }
    >
      <ReportExportStatus
        state={exportStateOf(exportMatrix)}
        format={exportMatrix.variables}
        filename={exportMatrix.data}
        onRetry={() => exportMatrix.mutate(exportMatrix.variables)}
      />
      <StatusMatrixFilters
        filters={filters}
        activeCount={activeCount}
        programs={programs.data}
        plans={plans.data}
        cohorts={cohorts.data}
        onFiltersChange={changeFilters}
        onClearFilters={clearFilters}
      />
      <Buscador value={searchText} onChange={changeSearch} placeholder="Buscar alumno" ariaLabel="Buscar alumno" />
      <ReportResults
        hasPlan={Boolean(filters.planId)}
        copy={COPY}
        query={matrix}
        columns={buildStatusMatrixColumns(subjects)}
        minWidth={Math.max(640, 240 + subjects.length * 150)}
        page={page}
        pageSize={STATUS_MATRIX_PAGE_SIZE}
        onPageChange={setPage}
        activeFilterCount={activeCount}
        onClearFilters={clearFilters}
      />
      {signersOpen && <ReportSignatoriesDialog canConfigure={canConfigureSignatories} onClose={() => setSignersOpen(false)} />}
    </PageContainer>
  );
}
