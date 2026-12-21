import { useState } from 'react';
import { TriangleAlert } from 'lucide-react';
import { describeError } from '@/api/describeError';
import { Button } from '@/components/ui/button';
import { Label } from '@/components/ui/label';
import { Textarea } from '@/components/ui/textarea';
import { Sheet, SheetContent, SheetDescription, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import { Notice } from '@/components/Notice';
import { StatusPill } from '@/components/StatusPill';
import { ReadOnlyNotice } from '@/components/ReadOnlyNotice';
import { toast } from '@/components/ui/toast-store';
import { useMediaQuery } from '@/hooks/useMediaQuery';
import { cn } from '@/lib/utils';
import { TeacherAttendanceBlock } from '@/features/attendance/components/TeacherAttendanceBlock';
import { ClassSessionRevisions } from '@/features/attendance/components/ClassSessionRevisions';
import { useUpdateClassSessionNotes } from '@/features/attendance/hooks/useClassBook';
import {
  CORRECTION_REASON_MAX_LENGTH,
  OBSERVATIONS_MAX_LENGTH,
  TOPIC_MAX_LENGTH,
  canEditTopic,
  correctionReasonError,
  formatClassDate,
  formatClassTime,
  hasNotesChanges,
  isTopicCorrection,
} from '@/features/attendance/lib/classBook';

const REASON_ERROR_CODES = ['CLASS_SESSION_CORRECTION_REASON_REQUIRED', 'CLASS_SESSION_CORRECTION_REASON_INVALID'];

function ReadOnlyField({ label, value, emptyText }) {
  return (
    <div className="flex flex-col gap-1">
      <span className="text-size-12 text-ink-faint">{label}</span>
      {value ? <p className="whitespace-pre-line text-ink">{value}</p> : <p className="text-ink-faint">{emptyText}</p>}
    </div>
  );
}

function readOnlyReason(entry, isTeacher, forbidden) {
  if (forbidden) return 'No tenés permiso para editar el tema de esta clase.';
  if (isTeacher && entry.canceled) return 'La clase fue cancelada.';
  return 'El tema lo carga el docente de la comisión.';
}

function ReasonField({ reason, error, onChange }) {
  return (
    <div className="flex flex-col gap-1.5">
      <Label htmlFor="class-book-reason" className="font-heading text-size-14 font-bold">Motivo de la corrección</Label>
      <Textarea
        id="class-book-reason"
        rows={3}
        placeholder="Contá qué cambia y por qué (mínimo 10 caracteres)"
        value={reason}
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? 'class-book-reason-error' : undefined}
        onChange={(event) => onChange(event.target.value.slice(0, CORRECTION_REASON_MAX_LENGTH))}
      />
      <div className="flex items-start justify-between gap-3 text-size-12">
        {error && <p id="class-book-reason-error" className="text-danger">{error}</p>}
        <span className={cn('ml-auto shrink-0 tabular-nums', error ? 'text-danger' : 'text-ink-faint')}>
          {reason.length} / {CORRECTION_REASON_MAX_LENGTH}
        </span>
      </div>
    </div>
  );
}

function EditForm({ entry, type, sectionId, onDone, onForbidden, children }) {
  const correction = isTopicCorrection(entry);
  const [topic, setTopic] = useState(entry.topic ?? '');
  const [observations, setObservations] = useState(entry.observations ?? '');
  const [reason, setReason] = useState('');
  const [submitted, setSubmitted] = useState(false);
  const [serverReasonError, setServerReasonError] = useState(null);
  const [saveError, setSaveError] = useState(null);
  const mutation = useUpdateClassSessionNotes(type, sectionId);
  const topicMissing = topic.trim() === '';
  const unchanged = correction ? topicMissing || !hasNotesChanges(entry, topic, observations) : topicMissing && observations === (entry.observations ?? '');
  const localReasonError = correction && submitted ? correctionReasonError(reason) : null;
  const reasonError = localReasonError ?? serverReasonError;

  function changeReason(value) {
    setReason(value);
    setServerReasonError(null);
  }

  function handleError(error) {
    const { message } = describeError(error, { fallback: 'Probá de nuevo.' });
    if (error?.status === 403) {
      toast.error(message);
      onForbidden();
      return;
    }
    setSaveError(message);
    if (REASON_ERROR_CODES.includes(error?.code)) setServerReasonError(message);
  }

  function save() {
    setSubmitted(true);
    if (correction && correctionReasonError(reason)) return;
    setSaveError(null);
    const notes = { classDate: entry.classDate, topic: topic.trim(), observations };
    mutation.mutate(correction ? { ...notes, reason: reason.trim() } : notes, {
      onSuccess: () => {
        if (correction) {
          toast.success('Tema guardado', { description: 'La corrección quedó registrada con tu nombre y el motivo.' });
        } else {
          toast.success('Tema guardado');
        }
        onDone();
      },
      onError: handleError,
    });
  }

  return (
    <div className="flex flex-col gap-4">
      {saveError && (
        <Notice tone="danger" icon={TriangleAlert} role="alert" title="No pudimos guardar los cambios">
          Tu texto se conserva. {saveError}
        </Notice>
      )}
      <div className="flex flex-col gap-1.5">
        <Label htmlFor="class-book-topic" className="font-heading text-size-14 font-bold">Tema dictado</Label>
        <Textarea id="class-book-topic" value={topic} onChange={(event) => setTopic(event.target.value.slice(0, TOPIC_MAX_LENGTH))} />
        <div className="text-right text-size-12 tabular-nums text-ink-faint">{topic.length} / {TOPIC_MAX_LENGTH}</div>
      </div>
      <div className="flex flex-col gap-1.5">
        <Label htmlFor="class-book-observations" className="font-heading text-size-14 font-bold">Observaciones (opcional)</Label>
        <Textarea id="class-book-observations" value={observations} onChange={(event) => setObservations(event.target.value.slice(0, OBSERVATIONS_MAX_LENGTH))} />
        <div className="text-right text-size-12 tabular-nums text-ink-faint">{observations.length} / {OBSERVATIONS_MAX_LENGTH}</div>
      </div>
      {correction && <ReasonField reason={reason} error={reasonError} onChange={changeReason} />}
      {children}
      <div className="flex justify-end gap-2">
        <Button type="button" variant="outline" className="max-md:h-11" disabled={mutation.isPending} onClick={onDone}>Cancelar</Button>
        <Button type="button" className="max-md:h-11" disabled={unchanged} loading={mutation.isPending} onClick={save}>
          {mutation.isPending ? 'Guardando…' : correction ? 'Guardar corrección' : 'Guardar cambios'}
        </Button>
      </div>
    </div>
  );
}

function ReadOnlyView({ entry, isTeacher, forbidden, onClose, children }) {
  return (
    <div className="flex flex-col gap-4">
      <ReadOnlyNotice>{readOnlyReason(entry, isTeacher, forbidden)}</ReadOnlyNotice>
      <ReadOnlyField label="Tema dictado" value={entry.topic} emptyText="Sin tema cargado" />
      <ReadOnlyField label="Observaciones" value={entry.observations} emptyText="Sin observaciones" />
      {children}
      <Button type="button" variant="outline" className="self-end max-md:h-11" onClick={onClose}>Cerrar</Button>
    </div>
  );
}

function SessionDetail({ entry, type, sectionId, isTeacher, teacherAttendance, onClose }) {
  const [forbidden, setForbidden] = useState(false);
  const editable = canEditTopic(entry, isTeacher) && !forbidden;
  const showAttendance = Boolean(teacherAttendance?.visible && !entry.canceled);
  const attendanceBlock = showAttendance ? (
    <TeacherAttendanceBlock entry={entry} type={type} sectionId={sectionId} canRecord={teacherAttendance.canRecord} isTeacher={isTeacher} />
  ) : null;
  return (
    <>
      <SheetHeader className="p-0">
        <SheetTitle>Clase del {formatClassDate(entry.classDate)}</SheetTitle>
        <SheetDescription>{formatClassTime(entry)} · {entry.classroom} · {entry.instructorName}</SheetDescription>
      </SheetHeader>
      {entry.canceled && <StatusPill tone="warning">Clase cancelada</StatusPill>}
      {editable ? (
        <EditForm entry={entry} type={type} sectionId={sectionId} onDone={onClose} onForbidden={() => setForbidden(true)}>{attendanceBlock}</EditForm>
      ) : (
        <ReadOnlyView entry={entry} isTeacher={isTeacher} forbidden={forbidden} onClose={onClose}>{attendanceBlock}</ReadOnlyView>
      )}
      <ClassSessionRevisions type={type} sectionId={sectionId} classDate={entry.classDate} />
    </>
  );
}

export function ClassSessionSheet({ entry, type, sectionId, isTeacher, teacherAttendance, onClose }) {
  const compact = useMediaQuery('(max-width: 767px)');
  return (
    <Sheet open={!!entry} onOpenChange={(open) => !open && onClose()}>
      <SheetContent
        side={compact ? 'bottom' : 'right'}
        className="gap-4 overflow-y-auto p-5 data-[side=right]:w-full data-[side=right]:sm:max-w-[440px] data-[side=bottom]:max-h-[85dvh] data-[side=bottom]:rounded-t-dialog"
      >
        {entry && <SessionDetail key={entry.classSessionId} entry={entry} type={type} sectionId={sectionId} isTeacher={isTeacher} teacherAttendance={teacherAttendance} onClose={onClose} />}
      </SheetContent>
    </Sheet>
  );
}
