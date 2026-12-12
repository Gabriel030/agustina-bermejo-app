import { useState } from 'react';
import { Link } from 'react-router-dom';
import { Button } from '@/components/ui/button';
import { toast } from '@/components/ui/toast-store';
import { Breadcrumb } from '@/components/Breadcrumb';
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
import { useCompleteProspectTask, useMyProspectTasks } from '@/features/crm/hooks/useProspectCrm';
import { TASK_FILTER_LABEL, totalPagesOf } from '@/features/crm/lib/prospectCrm';

const MANAGE_PERMISSION = 'enrollment.manage_prospects';
const EMPTY_COPY = {
  OVERDUE: 'No tenés tareas vencidas.',
  TODAY: 'No tenés tareas para hoy.',
  UPCOMING: 'No tenés tareas próximas.',
};

export function MisTareas() {
  const { permissionCodes } = useMyPermissions();
  const canManage = permissionCodes?.has(MANAGE_PERMISSION) ?? false;
  const [filter, setFilter] = useState('TODAY');
  const [page, setPage] = useState(1);
  const tasks = useMyProspectTasks({ filter, page: page - 1 });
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

  const items = tasks.data?.items ?? [];

  return (
    <PageContainer title="Mis tareas" description="Lo que tenés que hacer con cada interesado.">
      <Breadcrumb items={[{ label: 'CRM' }, { label: 'Mis tareas' }]} />
      <Card className="flex flex-col gap-3 p-3 md:p-4">
        <div role="group" aria-label="Filtrar tareas" className="flex flex-wrap gap-2">
          {Object.entries(TASK_FILTER_LABEL).map(([value, label]) => (
            <Button key={value} type="button" variant={filter === value ? 'default' : 'outline'} className="h-11 md:h-8" aria-pressed={filter === value} onClick={() => changeFilter(value)}>
              {label}
            </Button>
          ))}
        </div>
        {tasks.isLoading && (
          <div className="flex flex-col gap-2">
            <Skeleton className="h-16 w-full" />
            <Skeleton className="h-16 w-full" />
          </div>
        )}
        {tasks.isError && !tasks.data && <LoadErrorState bare error={tasks.error} onRetry={tasks.refetch} resource="tus tareas" distinguishForbidden />}
        {tasks.data && items.length === 0 && <EmptyState icon="✅" title={EMPTY_COPY[filter]} />}
        {items.length > 0 && (
          <ul className="flex flex-col gap-2">
            {items.map((task) => (
              <li key={task.id} className="flex flex-wrap items-center justify-between gap-3 rounded-control border border-border p-3">
                <div className="flex min-w-0 flex-col gap-0.5">
                  <span className="text-size-14 font-medium text-ink">{task.description}</span>
                  <span className="flex flex-wrap items-center gap-2 text-size-12 text-ink-soft">
                    <Link className="underline underline-offset-2" to={`../interesados?search=${encodeURIComponent(task.prospectName)}`}>
                      {task.prospectName}
                    </Link>
                    · Vence {formatearFecha(task.dueDate)}
                    {task.overdue && <StatusPill tone="danger">Vencida</StatusPill>}
                  </span>
                </div>
                {canManage && (
                  <Button type="button" variant="outline" className="max-md:h-11" disabled={complete.isPending} onClick={() => markDone(task)}>
                    Marcar como hecha
                  </Button>
                )}
              </li>
            ))}
          </ul>
        )}
        <Paginador page={page} totalPages={totalPagesOf(tasks.data)} onChange={setPage} />
      </Card>
    </PageContainer>
  );
}
