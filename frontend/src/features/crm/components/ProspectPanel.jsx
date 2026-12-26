import { useState } from 'react';
import { FieldError } from '@/components/FieldError';
import { ClipboardPlus, FileInput, Info, MessageSquarePlus, TriangleAlert } from 'lucide-react';
import { ReadOnlyNotice } from '@/components/ReadOnlyNotice';
import { Button } from '@/components/ui/button';
import { Label } from '@/components/ui/label';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { Sheet, SheetContent, SheetDescription, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { toast } from '@/components/ui/toast-store';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { Paginador } from '@/components/Paginador';
import { LoadErrorState } from '@/components/LoadErrorState';
import { describeError } from '@/api/describeError';
import { formatearFecha } from '@/lib/comisiones';
import { ApplicationDialog } from '@/features/crm/components/ApplicationDialog';
import { ContactDialog } from '@/features/crm/components/ContactDialog';
import { LossDialog, ReopenDialog } from '@/features/crm/components/StageActionDialogs';
import { CrmNoAccess } from '@/features/crm/components/CrmNoAccess';
import { CrmNotice } from '@/features/crm/components/CrmNotice';
import { ProspectCampaignBanner } from '@/features/crm/components/ProspectCampaignBanner';
import { TaskDialog } from '@/features/crm/components/TaskDialog';
import {
  useChangeFollowUp,
  useClaimProspect,
  useCreateProspectTask,
  useProspectContacts,
  useProspectFollowUp,
  useProspectTasks,
  useRegisterContact,
} from '@/features/crm/hooks/useProspectCrm';
import {
  CONTACT_TYPE_LABEL,
  LOSS_REASON_LABEL,
  SELECTABLE_STAGES,
  SOURCE_LABEL,
  STAGE_LABEL,
  totalPagesOf,
} from '@/features/crm/lib/prospectCrm';

const SELECT_CLASS = 'max-md:[&_select]:h-11';
const STALE_CODES = ['PROSPECT_FOLLOW_UP_STALE', 'PROSPECT_ALREADY_ASSIGNED'];

function toForm(followUp) {
  return {
    stage: followUp.stage,
    source: followUp.source ?? '',
    assigneeId: followUp.assignedPersonId ? String(followUp.assignedPersonId) : '',
    version: followUp.version,
  };
}

function ContactsTimeline({ prospectId }) {
  const [page, setPage] = useState(0);
  const contacts = useProspectContacts(prospectId, page);
  if (contacts.isLoading) return <Skeleton className="h-16 w-full" />;
  if (contacts.isError) return <LoadErrorState bare error={contacts.error} onRetry={contacts.refetch} resource="los contactos" />;
  const items = contacts.data?.items ?? [];
  if (!items.length) return <p className="text-size-13 text-ink-soft">Todavía no hay contactos registrados.</p>;
  return (
    <>
      <ol className="flex flex-col gap-3">
        {items.map((contact) => (
          <li key={contact.id} className="flex gap-3 border-l-2 border-border pl-3">
            <div className="flex min-w-0 flex-col gap-0.5">
              <span className="text-size-13 text-ink">
                <b>{CONTACT_TYPE_LABEL[contact.type] ?? contact.type}</b>
                <span className="text-ink-soft"> · {contact.authorName ?? 'Sistema'} · {formatearFecha(contact.createdAt)}</span>
              </span>
              <span className="whitespace-pre-wrap text-size-13 text-ink">{contact.note}</span>
            </div>
          </li>
        ))}
      </ol>
      <Paginador page={page + 1} totalPages={totalPagesOf(contacts.data)} onChange={(next) => setPage(next - 1)} />
    </>
  );
}

function TasksTimeline({ prospectId }) {
  const [page, setPage] = useState(0);
  const tasks = useProspectTasks(prospectId, page);
  if (tasks.isLoading) return <Skeleton className="h-16 w-full" />;
  if (tasks.isError) return <LoadErrorState bare error={tasks.error} onRetry={tasks.refetch} resource="las tareas" />;
  const items = tasks.data?.items ?? [];
  if (!items.length) return <p className="text-size-13 text-ink-soft">No hay tareas para este interesado.</p>;
  return (
    <>
      <ol className="flex flex-col gap-3">
        {items.map((task) => (
          <li key={task.id} className="flex flex-col gap-1 border-l-2 border-border pl-3">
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
      </ol>
      <Paginador page={page + 1} totalPages={totalPagesOf(tasks.data)} onChange={(next) => setPage(next - 1)} />
    </>
  );
}

function PanelContent({ prospectId, prospectName, followUp, reload, assignees, canManage, currentPersonId, onContact, onTask }) {
  const [form, setForm] = useState(() => toForm(followUp));
  const [dialog, setDialog] = useState(null);
  const [conflict, setConflict] = useState(false);
  const [error, setError] = useState(null);
  const change = useChangeFollowUp(prospectId);
  const claim = useClaimProspect(prospectId);
  const closed = followUp.stage === 'ENROLLED' || followUp.stage === 'LOST';
  const unassigned = !form.assigneeId;
  const base = toForm(followUp);
  const dirty = form.stage !== base.stage || form.source !== base.source || form.assigneeId !== base.assigneeId;
  const disabled = !canManage || closed || conflict;
  const canStartApplication = canManage && !conflict && ['NEW', 'CONTACTED', 'MEETING', 'DOCUMENTATION'].includes(followUp.stage);
  const canMarkLost = canManage && !conflict && !closed;
  const canReopen = canManage && !conflict && followUp.stage === 'LOST';

  function setField(field, value) {
    setForm((current) => ({ ...current, [field]: value }));
  }

  function handleFailure(e) {
    if (STALE_CODES.includes(e?.code)) {
      setConflict(true);
      setError(null);
      return;
    }
    setError(describeError(e).message);
  }

  async function save() {
    setError(null);
    try {
      const saved = await change.mutateAsync({
        stage: form.stage,
        source: form.source || null,
        assignedPersonId: form.assigneeId ? Number(form.assigneeId) : null,
        version: form.version,
      });
      setForm(toForm(saved));
      toast.success('Seguimiento guardado');
    } catch (e) {
      handleFailure(e);
    }
  }

  async function take() {
    setError(null);
    try {
      const saved = await claim.mutateAsync({ version: form.version });
      setForm(toForm(saved));
      toast.success('Ahora sos responsable de este interesado');
    } catch (e) {
      handleFailure(e);
    }
  }

  function markStale() {
    setConflict(true);
    setError(null);
  }

  async function reloadData() {
    const result = await reload();
    if (result?.data) setForm(toForm(result.data));
    setConflict(false);
    setError(null);
  }

  return (
    <>
      <div className="flex flex-1 flex-col gap-4 overflow-y-auto px-4">
        <ProspectCampaignBanner programId={followUp.programId} cohortId={followUp.programCohortId} />
        {!canManage && (
          <ReadOnlyNotice>Tu rol puede ver este interesado pero no modificarlo. Para cambiarlo pedile acceso a un ADMIN.</ReadOnlyNotice>
        )}
        {conflict && (
          <div role="alert">
            <CrmNotice icon={TriangleAlert} tone="warning">
              <b>Otra persona modificó este interesado.</b>
              <span>Recargá para ver los cambios antes de guardar los tuyos.</span>
              <Button type="button" variant="outline" size="sm" className="self-start max-md:h-11" onClick={reloadData}>
                Recargar datos
              </Button>
            </CrmNotice>
          </div>
        )}
        {followUp.stage === 'LOST' && (
          <CrmNotice icon={Info}>
            <span>
              Marcado como perdido{followUp.lossReason ? ` (${LOSS_REASON_LABEL[followUp.lossReason] ?? followUp.lossReason})` : ''}. Podés reabrirlo y elegir en qué etapa vuelve.
            </span>
          </CrmNotice>
        )}
        {followUp.stage === 'ENROLLED' && (
          <CrmNotice icon={Info}>
            <span>Ya está inscripto. La etapa se completa sola cuando se aprueba la solicitud de ingreso.</span>
          </CrmNotice>
        )}
        {followUp.stage === 'APPLICATION_SUBMITTED' && (
          <CrmNotice icon={Info}>
            <span>Tiene una solicitud de ingreso en revisión. Si se aprueba pasa a Inscripto; si se rechaza o vence vuelve a Contactado.</span>
          </CrmNotice>
        )}
        {error && <FieldError className="text-size-13">{error}</FieldError>}
        <div className="grid gap-3 sm:grid-cols-2">
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="follow-up-stage">Etapa</Label>
            <NativeSelect id="follow-up-stage" className={SELECT_CLASS} value={form.stage} disabled={disabled} onChange={(e) => setField('stage', e.target.value)}>
              {closed && <NativeSelectOption value={followUp.stage}>{STAGE_LABEL[followUp.stage]}</NativeSelectOption>}
              {SELECTABLE_STAGES.map((value) => (
                <NativeSelectOption key={value} value={value}>{STAGE_LABEL[value]}</NativeSelectOption>
              ))}
            </NativeSelect>
          </div>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="follow-up-assignee">Responsable</Label>
            <NativeSelect id="follow-up-assignee" className={SELECT_CLASS} value={form.assigneeId} disabled={disabled} onChange={(e) => setField('assigneeId', e.target.value)}>
              <NativeSelectOption value="">Sin asignar</NativeSelectOption>
              {assignees.map((person) => (
                <NativeSelectOption key={person.id} value={person.id}>{person.lastName}, {person.firstName}</NativeSelectOption>
              ))}
            </NativeSelect>
          </div>
        </div>
        {canManage && !closed && unassigned && currentPersonId && (
          <Button type="button" className="self-start max-md:h-11" disabled={claim.isPending || conflict} onClick={take}>
            Tomar este interesado
          </Button>
        )}
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="follow-up-source">Origen</Label>
          <NativeSelect id="follow-up-source" className={SELECT_CLASS} value={form.source} disabled={disabled} onChange={(e) => setField('source', e.target.value)}>
            <NativeSelectOption value="">Sin origen</NativeSelectOption>
            {Object.entries(SOURCE_LABEL).map(([value, label]) => (
              <NativeSelectOption key={value} value={value}>{label}</NativeSelectOption>
            ))}
          </NativeSelect>
        </div>
        {(canStartApplication || canMarkLost || canReopen) && (
          <div className="flex flex-wrap gap-2">
            {canStartApplication && (
              <Button type="button" variant="outline" className="max-md:h-11" onClick={() => setDialog('application')}>
                <FileInput className="size-4" aria-hidden="true" />
                Iniciar solicitud de ingreso
              </Button>
            )}
            {canMarkLost && (
              <Button type="button" variant="outline" className="max-md:h-11" onClick={() => setDialog('loss')}>
                Marcar como perdido
              </Button>
            )}
            {canReopen && (
              <Button type="button" variant="outline" className="max-md:h-11" onClick={() => setDialog('reopen')}>
                Reabrir interesado
              </Button>
            )}
          </div>
        )}
        <Tabs defaultValue="contacts">
          <TabsList variant="line">
            <TabsTrigger value="contacts">Contactos</TabsTrigger>
            <TabsTrigger value="tasks">Tareas</TabsTrigger>
          </TabsList>
          <TabsContent value="contacts" className="pt-3">
            <ContactsTimeline prospectId={prospectId} />
          </TabsContent>
          <TabsContent value="tasks" className="pt-3">
            <TasksTimeline prospectId={prospectId} />
          </TabsContent>
        </Tabs>
      </div>
      <div className="flex flex-wrap items-center justify-end gap-2 border-t border-border p-4 max-md:gap-1.5 max-md:px-3">
        <Button type="button" variant="outline" className="max-md:h-11 max-md:px-2" disabled={!canManage} aria-label="Registrar contacto" onClick={onContact}>
          <MessageSquarePlus className="size-4" aria-hidden="true" />
          <span className="md:hidden">Contacto</span>
          <span className="max-md:hidden">Registrar contacto</span>
        </Button>
        <Button type="button" variant="outline" className="max-md:h-11 max-md:px-2" disabled={!canManage} aria-label="Nueva tarea" onClick={onTask}>
          <ClipboardPlus className="size-4" aria-hidden="true" />
          <span className="md:hidden">Tarea</span>
          <span className="max-md:hidden">Nueva tarea</span>
        </Button>
        <Button type="button" className="max-md:h-11" disabled={!canManage || closed || !dirty || change.isPending || conflict} onClick={save}>
          Guardar cambios
        </Button>
      </div>
      <ApplicationDialog prospectId={prospectId} prospectName={prospectName} open={dialog === 'application'} onOpenChange={(open) => setDialog(open ? 'application' : null)} />
      <LossDialog prospectId={prospectId} prospectName={prospectName} followUp={followUp} open={dialog === 'loss'} onOpenChange={(open) => setDialog(open ? 'loss' : null)} onStale={markStale} />
      <ReopenDialog prospectId={prospectId} prospectName={prospectName} followUp={followUp} open={dialog === 'reopen'} onOpenChange={(open) => setDialog(open ? 'reopen' : null)} onStale={markStale} />
    </>
  );
}

export function ProspectPanel({ prospect, assignees, canManage, currentPersonId, onClose }) {
  const [contactOpen, setContactOpen] = useState(false);
  const [taskOpen, setTaskOpen] = useState(false);
  const followUp = useProspectFollowUp(prospect?.id);
  const registerContact = useRegisterContact(prospect?.id);
  const createTask = useCreateProspectTask(prospect?.id);
  const name = prospect?.displayName ?? '';

  return (
    <>
      <Sheet open={Boolean(prospect)} onOpenChange={(open) => !open && onClose()}>
        <SheetContent side="right" className="gap-4 p-0 sm:max-w-md">
          <SheetHeader className="px-4 pt-4">
            <SheetTitle>{name}</SheetTitle>
            <SheetDescription>{prospect?.email ?? 'Interesado'}</SheetDescription>
          </SheetHeader>
          {followUp.isLoading && <Skeleton className="mx-4 h-40" />}
          {followUp.isError &&
            (followUp.error?.status === 403 ? <CrmNoAccess /> : <LoadErrorState bare error={followUp.error} onRetry={followUp.refetch} resource="el seguimiento" />)}
          {followUp.data && (
            <PanelContent
              key={`${prospect.id}-${followUp.data.version}`}
              prospectId={prospect.id}
              prospectName={name}
              followUp={followUp.data}
              reload={followUp.refetch}
              assignees={assignees}
              canManage={canManage}
              currentPersonId={currentPersonId}
              onContact={() => setContactOpen(true)}
              onTask={() => setTaskOpen(true)}
            />
          )}
        </SheetContent>
      </Sheet>
      {prospect && (
        <>
          <ContactDialog
            subjectName={name}
            open={contactOpen}
            onOpenChange={setContactOpen}
            pending={registerContact.isPending}
            onSubmit={(body) => registerContact.mutateAsync(body)}
          />
          <TaskDialog
            subjectName={name}
            assignees={assignees}
            defaultAssigneeId={prospect.assignedPersonId ?? currentPersonId}
            open={taskOpen}
            onOpenChange={setTaskOpen}
            pending={createTask.isPending}
            onSubmit={(body) => createTask.mutateAsync(body)}
          />
        </>
      )}
    </>
  );
}
