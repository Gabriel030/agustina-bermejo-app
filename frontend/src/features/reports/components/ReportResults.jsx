import { ClipboardList, Lock } from 'lucide-react';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { DataTable } from '@/components/table/DataTable';
import { Button } from '@/components/ui/button';
import { useNavigate } from 'react-router-dom';
import { useStudentRecordPath } from '@/hooks/useStudentRecordPath';

function ReportForbidden({ title }) {
  return (
    <Card role="alert" className="flex flex-col p-12">
      <EmptyState icon={Lock} title={title} description="Pedile acceso a Dirección." />
    </Card>
  );
}

export function ReportResults({ hasPlan, copy, query, columns, minWidth, page, pageSize, onPageChange, activeFilterCount, onClearFilters }) {
  const navigate = useNavigate();
  const recordPath = useStudentRecordPath();
  if (!hasPlan) {
    return (
      <EmptyState
        icon={<ClipboardList className="size-8 text-ink-faint" aria-hidden="true" />}
        title={copy.planPromptTitle}
        description="Primero la carrera y después su plan de estudios."
      />
    );
  }
  if (query.error?.status === 403) return <ReportForbidden title={copy.forbiddenTitle} />;

  const total = query.data?.totalElements ?? 0;
  return (
    <DataTable
      manual
      columns={columns}
      data={query.data?.items}
      getRowId={(item) => String(item.enrollmentId)}
      isLoading={query.isPending}
      isError={query.isError && !query.data}
      onRetry={query.refetch}
      errorMessage={copy.errorMessage}
      isFetching={query.isFetching && !query.isPending}
      pagination={{ page, totalPages: Math.max(1, Math.ceil(total / pageSize)), totalCount: total }}
      onPageChange={onPageChange}
      mobileLayout="cards"
      onRowClick={(item) => navigate(recordPath(item.studentId))}
      isRowClickable={(item) => Boolean(recordPath(item.studentId))}
      minWidth={minWidth}
      emptyState={
        activeFilterCount > 0 ? (
          <EmptyState
            icon={<ClipboardList className="size-8 text-ink-faint" aria-hidden="true" />}
            title="No hay alumnos con estos filtros"
            description="Probá quitando alguno."
            action={
              <Button variant="outline" onClick={onClearFilters}>
                Limpiar filtros
              </Button>
            }
          />
        ) : (
          <EmptyState title={copy.emptyTitle} description={copy.emptyDescription} />
        )
      }
    />
  );
}
