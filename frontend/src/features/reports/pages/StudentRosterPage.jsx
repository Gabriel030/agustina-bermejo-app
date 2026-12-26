import { PageContainer } from '@/components/PageContainer';
import { Buscador } from '@/components/Buscador';
import { useCurriculumPlans, useProgramCohorts, usePrograms } from '@/features/academic-structure';
import { ReportExportMenu } from '@/features/reports/components/ReportExportMenu';
import { ReportExportStatus } from '@/features/reports/components/ReportExportStatus';
import { ReportResults } from '@/features/reports/components/ReportResults';
import { StudentRosterFilters } from '@/features/reports/components/StudentRosterFilters';
import { buildStudentRosterColumns } from '@/features/reports/components/studentRosterColumns';
import { useExportReport } from '@/features/reports/hooks/useExportReport';
import { useReportListState } from '@/features/reports/hooks/useReportListState';
import { useReportRows } from '@/features/reports/hooks/useReportRows';
import { exportStateOf } from '@/features/reports/lib/reportExport';
import {
  STUDENT_ROSTER_PAGE_SIZE,
  STUDENT_ROSTER_REPORT_PATH,
  countActiveStudentRosterFilters,
  readStudentRosterFilters,
  studentRosterSearchParams,
} from '@/features/reports/lib/studentRoster';
import { useMyPermissions } from '@/hooks/useMyPermissions';

const CLEARED_FILTERS = { cohortId: '', entryYear: '', condition: '' };
const COPY = {
  planPromptTitle: 'Elegí un plan para ver la nómina',
  forbiddenTitle: 'No tenés permiso para ver esta nómina',
  errorMessage: 'No pudimos cargar la nómina.',
  emptyTitle: 'Este plan todavía no tiene alumnos',
  emptyDescription: 'Cuando se inscriban, aparecen acá.',
};

export function StudentRosterPage() {
  const list = useReportListState({ readFilters: readStudentRosterFilters, clearedFilters: CLEARED_FILTERS });
  const { filters, search, searchText, page, setPage, changeFilters, changeSearch, clearFilters } = list;
  const { permissionCodes } = useMyPermissions();
  const programs = usePrograms();
  const plans = useCurriculumPlans(filters.programId || null);
  const cohorts = useProgramCohorts(filters.programId || null);
  const query = studentRosterSearchParams(filters, search);
  const roster = useReportRows({ reportPath: STUDENT_ROSTER_REPORT_PATH, query, page, pageSize: STUDENT_ROSTER_PAGE_SIZE, enabled: Boolean(filters.planId) });
  const exportRoster = useExportReport({ reportPath: STUDENT_ROSTER_REPORT_PATH, query });

  const canExport = permissionCodes?.has('reports.export') ?? false;
  const canReadPersonalData = permissionCodes?.has('identity.export_personal_data') ?? false;
  const activeCount = countActiveStudentRosterFilters(filters, search);

  return (
    <PageContainer
      title="Nómina de alumnos"
      description="Cada alumno del plan con su condición de regular o no regular. Exportala en PDF con membrete o en planilla."
      action={
        <ReportExportMenu
          canExport={canExport}
          canReadPersonalData={canReadPersonalData}
          exporting={exportRoster.isPending}
          pendingFormat={exportRoster.variables}
          onExport={(format) => exportRoster.mutate(format)}
        />
      }
    >
      <ReportExportStatus
        state={exportStateOf(exportRoster)}
        format={exportRoster.variables}
        filename={exportRoster.data}
        onRetry={() => exportRoster.mutate(exportRoster.variables)}
      />
      <StudentRosterFilters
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
        query={roster}
        columns={buildStudentRosterColumns()}
        minWidth={720}
        page={page}
        pageSize={STUDENT_ROSTER_PAGE_SIZE}
        onPageChange={setPage}
        activeFilterCount={activeCount}
        onClearFilters={clearFilters}
      />
    </PageContainer>
  );
}
