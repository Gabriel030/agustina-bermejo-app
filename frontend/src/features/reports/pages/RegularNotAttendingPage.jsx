import { PageContainer } from '@/components/PageContainer';
import { Buscador } from '@/components/Buscador';
import { useCurriculumPlans, useProgramCohorts, usePrograms } from '@/features/academic-structure';
import { ReportExportMenu } from '@/features/reports/components/ReportExportMenu';
import { ReportExportStatus } from '@/features/reports/components/ReportExportStatus';
import { ReportParametersCard } from '@/features/reports/components/ReportParametersCard';
import { ReportPlanFields } from '@/features/reports/components/ReportPlanFields';
import { ReportResults } from '@/features/reports/components/ReportResults';
import { buildRegularNotAttendingColumns } from '@/features/reports/components/regularNotAttendingColumns';
import { useExportReport } from '@/features/reports/hooks/useExportReport';
import { useReportListState } from '@/features/reports/hooks/useReportListState';
import { useReportRows } from '@/features/reports/hooks/useReportRows';
import { exportStateOf } from '@/features/reports/lib/reportExport';
import { commonReportSearchParams, countActiveCommonReportFilters, readCommonReportFilters } from '@/features/reports/lib/reportFilters';
import { useMyPermissions } from '@/hooks/useMyPermissions';

const REGULAR_NOT_ATTENDING_REPORT_PATH = 'regular-not-attending';
const REGULAR_NOT_ATTENDING_PAGE_SIZE = 50;
const CLEARED_FILTERS = { cohortId: '', entryYear: '' };
const COPY = {
  planPromptTitle: 'Elegí un plan para ver el reporte',
  forbiddenTitle: 'No tenés permiso para ver este reporte',
  errorMessage: 'No pudimos cargar el reporte.',
  emptyTitle: 'No hay alumnos regulares sin materias en curso',
  emptyDescription: 'Cuando algún alumno regular deje de cursar, aparece acá.',
};

export function RegularNotAttendingPage() {
  const list = useReportListState({ readFilters: readCommonReportFilters, clearedFilters: CLEARED_FILTERS });
  const { filters, search, searchText, page, setPage, changeFilters, changeSearch, clearFilters } = list;
  const { permissionCodes } = useMyPermissions();
  const programs = usePrograms();
  const plans = useCurriculumPlans(filters.programId || null);
  const cohorts = useProgramCohorts(filters.programId || null);
  const query = commonReportSearchParams(filters, search);
  const report = useReportRows({ reportPath: REGULAR_NOT_ATTENDING_REPORT_PATH, query, page, pageSize: REGULAR_NOT_ATTENDING_PAGE_SIZE, enabled: Boolean(filters.planId) });
  const exportReport = useExportReport({ reportPath: REGULAR_NOT_ATTENDING_REPORT_PATH, query });

  const canExport = permissionCodes?.has('reports.export') ?? false;
  const canReadPersonalData = permissionCodes?.has('identity.export_personal_data') ?? false;
  const activeCount = countActiveCommonReportFilters(filters, search);

  return (
    <PageContainer
      title="Alumnos regulares sin materias en curso"
      description="Alumnos regulares del plan que hoy no cursan ninguna materia. Exportalo en PDF con membrete o en planilla."
      action={
        <ReportExportMenu
          canExport={canExport}
          canReadPersonalData={canReadPersonalData}
          exporting={exportReport.isPending}
          pendingFormat={exportReport.variables}
          onExport={(format) => exportReport.mutate(format)}
        />
      }
    >
      <ReportExportStatus
        state={exportStateOf(exportReport)}
        format={exportReport.variables}
        filename={exportReport.data}
        onRetry={() => exportReport.mutate(exportReport.variables)}
      />
      <ReportParametersCard
        activeCount={activeCount}
        infoText="Elegí la carrera y el plan para ver a los alumnos regulares sin materias en curso. Los demás parámetros acotan el listado y lo que se exporta."
        onClearFilters={clearFilters}
      >
        <ReportPlanFields filters={filters} programs={programs.data} plans={plans.data} cohorts={cohorts.data} onFiltersChange={changeFilters} />
      </ReportParametersCard>
      <Buscador value={searchText} onChange={changeSearch} placeholder="Buscar alumno" ariaLabel="Buscar alumno" />
      <ReportResults
        hasPlan={Boolean(filters.planId)}
        copy={COPY}
        query={report}
        columns={buildRegularNotAttendingColumns()}
        minWidth={560}
        page={page}
        pageSize={REGULAR_NOT_ATTENDING_PAGE_SIZE}
        onPageChange={setPage}
        activeFilterCount={activeCount}
        onClearFilters={clearFilters}
      />
    </PageContainer>
  );
}
