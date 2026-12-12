import { useState } from 'react';
import { ClipboardPlus, MessageSquarePlus } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Label } from '@/components/ui/label';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { Sheet, SheetContent, SheetDescription, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import { toast } from '@/components/ui/toast-store';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { Paginador } from '@/components/Paginador';
import { LoadErrorState } from '@/components/LoadErrorState';
import { describeError } from '@/api/describeError';
import { formatearFecha } from '@/lib/comisiones';
import { ContactDialog } from '@/features/crm/components/ContactDialog';
import { TaskDialog } from '@/features/crm/components/TaskDialog';
import {
  useChangeFollowUp,
  useClaimProspect,
  useProspectContacts,
  useProspectFollowUp,
  useProspectTasks,
} from '@/features/crm/hooks/useProspectCrm';
import {
  CONTACT_TYPE_LABEL,
  SELECTABLE_STAGES,
  SOURCE_LABEL,
  STAGE_LABEL,
  STAGE_TONE,
  fullName,
  totalPagesOf,
} from '@/features/crm/lib/prospectCrm';

const SELECT_CLASS = 'max-md:[&_select]:h-11';

function FollowUpForm({ prospectId, followUp, assignees, canManage, currentPersonId }) {
  const [stage, setStage] = useState(followUp.stage);
  const [source, setSource] = useState(followUp.source ?? '');
  const [assigneeId, setAssigneeId] = useState(followUp.assignedPersonId ? String(followUp.assignedPersonId) : '');
  const [version, setVersion] = useState(followUp.version);
  const [conflict, setConflict] = useState(false);
  const [error, setError] = useState(null);
  const change = useChangeFollowUp(prospectId);
  const claim = useClaimProspect(prospectId);
  const closed = followUp.stage === 'ENROLLED' || followUp.stage === 'LOST';
  const unassigned = !followUp.assignedPersonId;
  const dirty =
    stage !== followUp.stage ||
    source !== (followUp.source ?? '') ||
    assigneeId !== (followUp.assignedPersonId ? String(followUp.assignedPersonId) : '');

  function handleFailure(e) {
    const described = describeError(e);
    if (e?.code === 'PROSPECT_FOLLOW_UP_STALE' || e?.code === 'PROSPECT_ALREADY_ASSIGNED') setConflict(true);
    setError(described.message);
  }

  async function save() {
    setError(null);
    try {
      const saved = await change.mutateAsync({
        stage,
        source: source || null,
        assignedPersonId: assigneeId ? Number(assigneeId) : null,
        version,
      });
      setVersion(saved.version);
      toast.success('Seguimiento guardado');
    } catch (e) {
      handleFailure(e);
    }
  }

  async function take() {
    setError(null);
    try {
      const saved = await claim.mutateAsync({ version });
      setVersion(saved.version);
      setAssigneeId(String(saved.assignedPersonId));
      toast.success('Ahora sos responsable de este interesado');
    } catch (e) {
      handleFailure(e);
    }
  }

  const disabled = !canManage || closed;

  return (
    <section aria-labelledby="follow-up-title" className="flex flex-col gap-3">
      <h3 id="follow-up-title" className="font-heading text-size-14 font-semibold text-ink">Seguimiento</h3>
      <div className="flex flex-col gap-1.5">
        <Label htmlFor="follow-up-stage">Etapa</Label>
        <NativeSelect id="follow-up-stage" className={SELECT_CLASS} value={stage} disabled={disabled} onChange={(e) => setStage(e.target.value)}>
          {closed && <NativeSelectOption value={followUp.stage}>{STAGE_LABEL[followUp.stage]}</NativeSelectOption>}
          {SELECTABLE_STAGES.map((value) => (
            <NativeSelectOption key={value} value={value}>{STAGE_LABEL[value]}</NativeSelectOption>
          ))}
        </NativeSelect>
      </div>
      <div className="flex flex-col gap-1.5">
        <Label htmlFor="follow-up-source">Origen</Label>
        <NativeSelect id="follow-up-source" className={SELECT_CLASS} value={source} disabled={disabled} onChange={(e) => setSource(e.target.value)}>
          <NativeSelectOption value="">Sin origen</NativeSelectOption>
          {Object.entries(SOURCE_LABEL).map(([value, label]) => (
            <NativeSelectOption key={value} value={value}>{label}</NativeSelectOption>
          ))}
        </NativeSelect>
      </div>
      <div className="flex flex-col gap-1.5">
        <Label htmlFor="follow-up-assignee">Responsable</Label>
        <NativeSelect id="follow-up-assignee" className={SELECT_CLASS} value={assigneeId} disabled={disabled} onChange={(e) => setAssigneeId(e.target.value)}>
          <NativeSelectOption value="">Sin responsable</NativeSelectOption>
          {assignees.map((person) => (
            <NativeSelectOption key={person.id} value={person.id}>{person.apellido}, {person.nombre}</NativeSelectOption>
          ))}
        </NativeSelect>
      </div>
      {error && (
        <div role="alert" className="flex flex-col gap-2 rounded-control bg-tone-warning-bg p-3 text-size-13 text-tone-warning-fg">
          <span>{error}</span>
          {conflict && (
            <Button type="button" variant="outline" className="self-start max-md:h-11" onClick={() => followUp.reload()}>
              Recargar
            </Button>
          )}
        </div>
      )}
      {canManage && !closed && (
        <div className="flex flex-wrap gap-2">
          {unassigned && currentPersonId && (
            <Button type="button" variant="outline" className="max-md:h-11" disabled={claim.isPending || conflict} onClick={take}>
              Tomar este interesado
            </Button>
          )}
          <Button type="button" className="max-md:h-11" disabled={!dirty || change.isPending || conflict} onClick={save}>
            Guardar
          </Button>
        </div>
      )}
    </section>
  );
}

function ContactsList({ prospectId }) {
  const [page, setPage] = useState(0);
  const contacts = useProspectContacts(prospectId, page);
  if (contacts.isLoading) return <Skeleton className="h-16 w-full" />;
  if (contacts.isError) return <LoadErrorState bare error={contacts.error} onRetry={contacts.refetch} resource="los contactos" />;
  const items = contacts.data?.items ?? [];
  if (!items.length) return <p className="text-size-13 text-ink-soft">Todavía no hay contactos registrados.</p>;
  return (
    <>
      <ul className="flex flex-col gap-2">
        {items.map((contact) => (
          <li key={contact.id} className="flex flex-col gap-0.5 rounded-control border border-border p-2.5">
            <span className="text-size-12 text-ink-soft">
              {CONTACT_TYPE_LABEL[contact.type] ?? contact.type} · {contact.authorName} · {formatearFecha(contact.createdAt)}
            </span>
            <span className="whitespace-pre-wrap text-size-13 text-ink">{contact.note}</span>
          </li>
        ))}
      </ul>
      <Paginador page={page + 1} totalPages={totalPagesOf(contacts.data)} onChange={(next) => setPage(next - 1)} />
    </>
  );
}

function TasksList({ prospectId }) {
  const [page, setPage] = useState(0);
  const tasks = useProspectTasks(prospectId, page);
  if (tasks.isLoading) return <Skeleton className="h-16 w-full" />;
  if (tasks.isError) return <LoadErrorState bare error={tasks.error} onRetry={tasks.refetch} resource="las tareas" />;
  const items = tasks.data?.items ?? [];
  if (!items.length) return <p className="text-size-13 text-ink-soft">No hay tareas para este interesado.</p>;
  return (
    <>
      <ul className="flex flex-col gap-2">
        {items.map((task) => (
          <li key={task.id} className="flex flex-col gap-1 rounded-control border border-border p-2.5">
            <span className="text-size-13 text-ink">{task.description}</span>
            <span className="flex flex-wrap items-center gap-2 text-size-12 text-ink-soft">
              Vence {formatearFecha(task.dueDate)} · {task.assignedPersonName}
              {task.status === 'DONE' ? (
                <StatusPill tone="success">Hecha</StatusPill>
              ) : task.overdue ? (
                <StatusPill tone="danger">Vencida</StatusPill>
              ) : (
                <StatusPill tone="neutral">Pendiente</StatusPill>
              )}
            </span>
          </li>
        ))}
      </ul>
      <Paginador page={page + 1} totalPages={totalPagesOf(tasks.data)} onChange={(next) => setPage(next - 1)} />
    </>
  );
}

export function ProspectPanel({ prospect, assignees, canManage, currentPersonId, onClose }) {
  const [contactOpen, setContactOpen] = useState(false);
  const [taskOpen, setTaskOpen] = useState(false);
  const followUp = useProspectFollowUp(prospect?.id);
  const name = prospect ? fullName(prospect) : '';

  return (
    <>
      <Sheet open={Boolean(prospect)} onOpenChange={(open) => !open && onClose()}>
        <SheetContent side="right" className="overflow-y-auto p-4 sm:max-w-md">
          <SheetHeader className="p-0">
            <SheetTitle>{name}</SheetTitle>
            <SheetDescription>{prospect?.email}</SheetDescription>
          </SheetHeader>
          {followUp.isLoading && <Skeleton className="h-40 w-full" />}
          {followUp.isError && <LoadErrorState bare error={followUp.error} onRetry={followUp.refetch} resource="el seguimiento" />}
          {followUp.data && (
            <FollowUpForm
              key={followUp.data.version}
              prospectId={prospect.id}
              followUp={{ ...followUp.data, reload: followUp.refetch }}
              assignees={assignees}
              canManage={canManage}
              currentPersonId={currentPersonId}
            />
          )}
          <section aria-labelledby="contacts-title" className="flex flex-col gap-2">
            <div className="flex items-center justify-between gap-2">
              <h3 id="contacts-title" className="font-heading text-size-14 font-semibold text-ink">Contactos</h3>
              {canManage && (
                <Button type="button" variant="outline" size="sm" className="max-md:h-11" onClick={() => setContactOpen(true)}>
                  <MessageSquarePlus className="size-4" aria-hidden="true" /> Registrar contacto
                </Button>
              )}
            </div>
            {prospect && <ContactsList prospectId={prospect.id} />}
          </section>
          <section aria-labelledby="tasks-title" className="flex flex-col gap-2">
            <div className="flex items-center justify-between gap-2">
              <h3 id="tasks-title" className="font-heading text-size-14 font-semibold text-ink">Tareas</h3>
              {canManage && (
                <Button type="button" variant="outline" size="sm" className="max-md:h-11" onClick={() => setTaskOpen(true)}>
                  <ClipboardPlus className="size-4" aria-hidden="true" /> Nueva tarea
                </Button>
              )}
            </div>
            {prospect && <TasksList prospectId={prospect.id} />}
          </section>
        </SheetContent>
      </Sheet>
      {prospect && (
        <>
          <ContactDialog prospectId={prospect.id} prospectName={name} open={contactOpen} onOpenChange={setContactOpen} />
          <TaskDialog
            prospectId={prospect.id}
            prospectName={name}
            assignees={assignees}
            defaultAssigneeId={prospect.assignedPersonId ?? currentPersonId}
            open={taskOpen}
            onOpenChange={setTaskOpen}
          />
        </>
      )}
    </>
  );
}
