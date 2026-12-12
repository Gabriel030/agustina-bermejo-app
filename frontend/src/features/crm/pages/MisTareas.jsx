import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Button } from '@/components/ui/button';
import { Checkbox } from '@/components/ui/checkbox';
import { toast } from '@/components/ui/toast-store';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { PageContainer } from '@/components/PageContainer';
import { Paginador } from '@/components/Paginador';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { describeError } from '@/api/describeError';
import { formatearFecha } from '@/lib/comisiones';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { CrmNoAccess } from '@/features/crm/components/CrmNoAccess';
import { useReviewBasePath } from '@/features/enrollment/hooks/useReviewBasePath';
import { useCompleteProspectTask, useMyProspectTasks } from '@/features/crm/hooks/useProspectCrm';
import { TASK_FILTER_LABEL, totalPagesOf } from '@/features/crm/lib/prospectCrm';

const MANAGE_PERMISSION = 'enrollment.manage_prospects';
const EMPTY_TITLE = {
  OVERDUE: 'No tenés tareas vencidas',
  TODAY: 'No tenés tareas para hoy',
  UPCOMING: 'No tenés tareas próximas',
};

function DuePill({ task, filter }) {
  if (task.overdue) return <StatusPill tone="danger">Vencida · {formatearFecha(task.dueDate)}</StatusPill>;
  if (filter === 'TODAY') return <StatusPill tone="warning">Hoy</StatusPill>;
  return <StatusPill tone="neutral">{formatearFecha(task.dueDate)}</StatusPill>;
}

export function MisTareas() {
  const navigate = useNavigate();
  const basePath = useReviewBasePath();
  const { permissionCodes } = useMyPermissions();
  const canManage = permissionCodes?.has(MANAGE_PERMISSION) ?? false;
  const [filter, setFilter] = useState('OVERDUE');
  const [page, setPage] = useState(1);
  const overdue = useMyProspectTasks({ filter: 'OVERDUE', page: filter === 'OVERDUE' ? page - 1 : 0 });
  const today = useMyProspectTasks({ filter: 'TODAY', page: filter === 'TODAY' ? page - 1 : 0 });
  const upcoming = useMyProspectTasks({ filter: 'UPCOMING', page: filter === 'UPCOMING' ? page - 1 : 0 });
  const queries = { OVERDUE: overdue, TODAY: today, UPCOMING: upcoming };
  const tasks = queries[filter];
  const complete = useCompleteProspectTask();

  async function markDone(task) {
    try {
      await complete.mutateAsync(task.id);
      toast.success('Tarea marcada como hecha');
    } catch (e) {
      toast.error(describeError(e).message);
    }
  }

  function changeFilter(next) {
    setFilter(next);
    setPage(1);
  }

  function open(task) {
    navigate(`${basePath}/crm/interesados?open=${task.studentId}&name=${encodeURIComponent(task.prospectName ?? '')}`);
  }

  const items = tasks.data?.items ?? [];
  const forbidden = tasks.isError && !tasks.data && tasks.error?.status === 403;

  return (
    <PageContainer title="Mis tareas" description="Solo las que te asignaron a vos">
      <Card className="flex flex-col gap-3 p-3 md:p-4">
        {forbidden ? (
          <CrmNoAccess />
        ) : (
          <>
            <div role="group" aria-label="Filtrar tareas" className="flex flex-wrap gap-2">
              {Object.entries(TASK_FILTER_LABEL).map(([value, label]) => (
                <Button key={value} type="button" variant={filter === value ? 'default' : 'outline'} className="h-11 md:h-8" aria-pressed={filter === value} onClick={() => changeFilter(value)}>
                  {label} <span className="tabular-nums">{queries[value].data?.totalElements ?? 0}</span>
                </Button>
              ))}
            </div>
            {tasks.isLoading && (
              <div className="flex flex-col gap-2">
                <Skeleton className="h-16 w-full" />
                <Skeleton className="h-16 w-full" />
              </div>
            )}
            {tasks.isError && !tasks.data && <LoadErrorState bare error={tasks.error} onRetry={tasks.refetch} resource="tus tareas" />}
            {tasks.data && items.length === 0 && (
              <EmptyState icon="✅" title={EMPTY_TITLE[filter]} description="Las tareas nuevas aparecen acá apenas se asignan." />
            )}
            {items.length > 0 && (
              <ul className="flex flex-col gap-2">
                {items.map((task) => (
                  <li key={task.id} className="flex flex-wrap items-center gap-x-3 gap-y-2 rounded-control border border-border p-3">
                    <Checkbox
                      className="relative before:absolute before:-inset-3.5 before:content-['']"
                      aria-label={`Marcar como hecha: ${task.description}`}
                      checked={task.status === 'DONE'}
                      disabled={!canManage || complete.isPending}
                      onCheckedChange={() => markDone(task)}
                    />
                    <div className="flex min-w-0 basis-[calc(100%-2.5rem)] flex-col gap-0.5 md:basis-0 md:flex-1">
                      <span className="text-size-14 font-medium text-ink">{task.description}</span>
                      <span className="text-size-12 text-ink-soft">{task.prospectName}</span>
                    </div>
                    <DuePill task={task} filter={filter} />
                    <Button type="button" variant="outline" size="sm" className="max-md:h-11 max-md:ml-auto" onClick={() => open(task)}>Abrir</Button>
                  </li>
                ))}
              </ul>
            )}
            <Paginador page={page} totalPages={totalPagesOf(tasks.data)} onChange={setPage} />
          </>
        )}
      </Card>
    </PageContainer>
  );
}
