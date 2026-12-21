import { useState } from 'react';
import { Info, TriangleAlert } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';
import { FieldError } from '@/components/FieldError';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Paginador } from '@/components/Paginador';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { Sheet, SheetContent, SheetDescription, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import { toast } from '@/components/ui/toast-store';
import { describeError } from '@/api/describeError';
import { formatearFecha } from '@/lib/comisiones';
import { formatMoney } from '@/lib/utils';
import { ContactDialog } from '@/features/crm/components/ContactDialog';
import { CollectionPromiseDialog } from '@/features/crm/components/CollectionPromiseDialog';
import { CrmNotice } from '@/features/crm/components/CrmNotice';
import { TaskDialog } from '@/features/crm/components/TaskDialog';
import {
  useCollectionCase,
  useCollectionContacts,
  useCollectionTasks,
  useCreateCollectionTask,
  useReassignCollectionCase,
  useRegisterCollectionContact,
  useTakeCollectionCase,
} from '@/features/crm/hooks/useCollectionCases';
import { CONTACT_TYPE_LABEL, totalPagesOf } from '@/features/crm/lib/prospectCrm';
import { PROMISE_STATE_LABEL, PROMISE_STATE_TONE } from '@/features/crm/lib/collectionCase';

const STALE_CODE = 'COLLECTION_CASE_STALE';
const SELECT_CLASS = 'max-md:[&_select]:h-11';

function PromiseLine({ promise }) {
  return (
    <span className="flex flex-wrap items-center gap-2 text-size-12 text-ink-soft">
      Promesa de {formatearFecha(promise.promisedDate)}
      {promise.promisedAmount && <span className="tabular-nums">· {formatMoney(promise.promisedAmount)}</span>}
      <StatusPill tone={PROMISE_STATE_TONE[promise.status]}>{PROMISE_STATE_LABEL[promise.status]}</StatusPill>
    </span>
  );
}

function ContactsTimeline({ studentId }) {
  const [page, setPage] = useState(0);
  const contacts = useCollectionContacts(studentId, page);
  if (contacts.isLoading) return <Skeleton className="h-16 w-full" />;
  if (contacts.isError) return <LoadErrorState bare error={contacts.error} onRetry={contacts.refetch} resource="los contactos" />;
  const items = contacts.data?.items ?? [];
  if (!items.length) return <p className="text-size-13 text-ink-soft">Todavía no hay contactos registrados.</p>;
  return (
    <>
      <ol className="flex flex-col gap-3">
        {items.map((contact) => (
          <li key={contact.id} className="flex flex-col gap-1 border-l-2 border-border pl-3">
            <span className="text-size-13 text-ink">
              <b>{CONTACT_TYPE_LABEL[contact.type] ?? contact.type}</b>
              <span className="text-ink-soft"> · {contact.authorName ?? 'Sistema'} · {formatearFecha(contact.createdAt)}</span>
            </span>
            <span className="whitespace-pre-wrap text-size-13 text-ink">{contact.note}</span>
            {contact.promise && <PromiseLine promise={contact.promise} />}
          </li>
        ))}
      </ol>
      <Paginador page={page + 1} totalPages={totalPagesOf(contacts.data)} onChange={(next) => setPage(next - 1)} />
    </>
  );
}

function TaskStatusPill({ task }) {
  if (task.status === 'DONE') return <StatusPill tone="success">Hecha</StatusPill>;
  if (task.overdue) return <StatusPill tone="danger">Vencida</StatusPill>;
  return <StatusPill tone="neutral">Pendiente</StatusPill>;
}

function TasksTimeline({ studentId }) {
  const [page, setPage] = useState(0);
  const tasks = useCollectionTasks(studentId, page);
  if (tasks.isLoading) return <Skeleton className="h-16 w-full" />;
  if (tasks.isError) return <LoadErrorState bare error={tasks.error} onRetry={tasks.refetch} resource="las tareas" />;
  const items = tasks.data?.items ?? [];
  if (!items.length) return <p className="text-size-13 text-ink-soft">No hay tareas para este caso.</p>;
  return (
    <>
      <ol className="flex flex-col gap-3">
        {items.map((task) => (
          <li key={task.id} className="flex flex-col gap-1 border-l-2 border-border pl-3">
            <span className="text-size-13 text-ink">{task.description}</span>
            <span className="flex flex-wrap items-center gap-2 text-size-12 text-ink-soft">
              Vence {formatearFecha(task.dueDate)} · {task.assigneeName}
              <TaskStatusPill task={task} />
            </span>
          </li>
        ))}
      </ol>
      <Paginador page={page + 1} totalPages={totalPagesOf(tasks.data)} onChange={(next) => setPage(next - 1)} />
    </>
  );
}

function CollectionCaseBody({ detail, studentName, assignees, canManage, canReassign, onRequestReload }) {
  const [dialog, setDialog] = useState(null);
  const [conflict, setConflict] = useState(false);
  const [error, setError] = useState(null);
  const studentId = detail.studentId;
  const take = useTakeCollectionCase(studentId);
  const reassign = useReassignCollectionCase(studentId);
  const registerContact = useRegisterCollectionContact(studentId);
  const createTask = useCreateCollectionTask(studentId);
  const unassigned = !detail.assigneePersonId;
  const promiseLabel = PROMISE_STATE_LABEL[detail.promiseState] ?? '';
  const days = detail.oldestDaysOverdue ?? 0;

  function handleFailure(e) {
    if (e?.code === STALE_CODE) {
      setConflict(true);
      setError(null);
      return;
    }
    setError(describeError(e).message);
  }

  async function takeCase() {
    setError(null);
    try {
      await take.mutateAsync();
      toast.success('Ahora sos responsable de este caso');
    } catch (e) {
      handleFailure(e);
    }
  }

  async function changeAssignee(event) {
    setError(null);
    try {
      await reassign.mutateAsync({ assigneePersonId: Number(event.target.value), version: detail.version });
      toast.success('Responsable actualizado');
    } catch (e) {
      handleFailure(e);
    }
  }

  async function reloadData() {
    setConflict(false);
    setError(null);
    await onRequestReload();
  }

  return (
    <>
      <div className="flex flex-1 flex-col gap-4 overflow-y-auto px-4">
        {conflict && (
          <div role="alert">
            <CrmNotice icon={TriangleAlert} tone="warning">
              <b>Otra persona modificó este caso.</b>
              <span>Recargá para ver los cambios antes de asignar un responsable.</span>
              <Button type="button" variant="outline" size="sm" className="self-start max-md:h-11" onClick={reloadData}>
                Recargar datos
              </Button>
            </CrmNotice>
          </div>
        )}
        <CrmNotice icon={Info}>
          <span>
            {days} días de mora. Los importes se ven en Facturación. Promesa de pago: {promiseLabel.toLowerCase()}.
          </span>
        </CrmNotice>
        {error && <FieldError className="text-size-13">{error}</FieldError>}
        <div className="grid gap-3 sm:grid-cols-2">
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="collection-assignee">Responsable</Label>
            <NativeSelect
              id="collection-assignee"
              className={SELECT_CLASS}
              value={detail.assigneePersonId ? String(detail.assigneePersonId) : ''}
              disabled={!canReassign || conflict || reassign.isPending}
              onChange={changeAssignee}
            >
              <NativeSelectOption value="" disabled>Sin asignar</NativeSelectOption>
              {assignees.map((person) => (
                <NativeSelectOption key={person.id} value={person.id}>{person.lastName}, {person.firstName}</NativeSelectOption>
              ))}
            </NativeSelect>
          </div>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="collection-case-status">Caso</Label>
            <Input id="collection-case-status" value="Abierto" readOnly className="cursor-default" />
          </div>
        </div>
        {canManage && unassigned && (
          <Button type="button" variant="outline" className="self-start max-md:h-11" disabled={take.isPending || conflict} onClick={takeCase}>
            Tomar este caso
          </Button>
        )}
        <section className="flex flex-col gap-2">
          <h3 className="text-size-14 font-semibold text-ink">Contactos</h3>
          <ContactsTimeline studentId={studentId} />
        </section>
        <section className="flex flex-col gap-2">
          <h3 className="text-size-14 font-semibold text-ink">Tareas</h3>
          <TasksTimeline studentId={studentId} />
        </section>
      </div>
      <div className="flex flex-wrap items-center justify-end gap-2 border-t border-border p-4 max-md:gap-1.5 max-md:px-3">
        <Button type="button" variant="outline" className="max-md:h-11" disabled={!canManage} onClick={() => setDialog('contact')}>
          Registrar contacto
        </Button>
        <Button type="button" variant="outline" className="max-md:h-11" disabled={!canManage} onClick={() => setDialog('task')}>
          Nueva tarea
        </Button>
        <Button type="button" variant="primary" className="max-md:h-11" disabled={!canManage} onClick={() => setDialog('promise')}>
          Registrar promesa de pago
        </Button>
      </div>
      <ContactDialog
        subjectName={studentName}
        open={dialog === 'contact'}
        onOpenChange={(open) => setDialog(open ? 'contact' : null)}
        pending={registerContact.isPending}
        onSubmit={(contact) => registerContact.mutateAsync({ ...contact, promise: null })}
      />
      <CollectionPromiseDialog
        studentName={studentName}
        open={dialog === 'promise'}
        onOpenChange={(open) => setDialog(open ? 'promise' : null)}
        pending={registerContact.isPending}
        onSubmit={(body) => registerContact.mutateAsync(body)}
      />
      <TaskDialog
        subjectName={studentName}
        assignees={assignees}
        defaultAssigneeId={detail.assigneePersonId ?? undefined}
        open={dialog === 'task'}
        onOpenChange={(open) => setDialog(open ? 'task' : null)}
        pending={createTask.isPending}
        onSubmit={(body) => createTask.mutateAsync(body)}
      />
    </>
  );
}

export function CollectionCasePanel({ studentId, studentName, assignees, canManage, canReassign, onClose }) {
  const detail = useCollectionCase(studentId);

  return (
    <Sheet open={Boolean(studentId)} onOpenChange={(open) => !open && onClose()}>
      <SheetContent side="right" className="gap-4 p-0 sm:max-w-md">
        <SheetHeader className="px-4 pt-4">
          <SheetTitle>{studentName}</SheetTitle>
          <SheetDescription>Caso de cobranza</SheetDescription>
        </SheetHeader>
        {detail.isLoading && <Skeleton className="mx-4 h-40" />}
        {detail.isError &&
          (detail.error?.status === 403 ? (
            <EmptyState variant="forbidden" title="No tenés acceso a este caso" description="Pedile a un Director que te habilite el seguimiento de cobranza." />
          ) : (
            <LoadErrorState bare error={detail.error} onRetry={detail.refetch} resource="el caso" />
          ))}
        {detail.data && (
          <CollectionCaseBody
            key={`${studentId}-${detail.data.version}`}
            detail={detail.data}
            studentName={studentName}
            assignees={assignees}
            canManage={canManage}
            canReassign={canReassign}
            onRequestReload={detail.refetch}
          />
        )}
      </SheetContent>
    </Sheet>
  );
}
