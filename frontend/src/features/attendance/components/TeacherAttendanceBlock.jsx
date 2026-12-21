import { useState } from 'react';
import { describeError } from '@/api/describeError';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { Textarea } from '@/components/ui/textarea';
import { toast } from '@/components/ui/toast-store';
import {
  useClassSessionTeacherAttendance,
  useRecordTeacherAttendance,
  useSectionInstructors,
} from '@/features/attendance/hooks/useTeacherAttendance';
import {
  REASON_MAX_LENGTH,
  TEACHER_ATTENDANCE_STATUSES,
  formatArrivalTime,
  isTeacherAttendanceChanged,
  isTeacherAttendanceReady,
  teacherAttendanceDraft,
  teacherAttendanceRequest,
  teacherAttendanceStatus,
  teachersToRecord,
} from '@/features/attendance/lib/teacherAttendance';

const UNTAUGHT_CLASS_HINT = 'Si nadie dictó la clase, cancelala para que no cuente en las inasistencias de los alumnos.';

function BlockSection({ title, children }) {
  return (
    <section className="flex flex-col gap-2" aria-labelledby="teacher-attendance-title">
      <h3 id="teacher-attendance-title" className="font-heading text-size-14 font-bold text-ink">{title}</h3>
      {children}
    </section>
  );
}

function BlockLoading() {
  return (
    <div className="flex flex-col gap-2" aria-busy="true">
      <span className="sr-only">Cargando la asistencia del docente</span>
      <Skeleton className="h-10" />
      <Skeleton className="h-10" />
    </div>
  );
}

function BlockNote({ children }) {
  return <p className="text-size-13 text-ink-faint">{children}</p>;
}

function RecordDetail({ record, showHint }) {
  const status = teacherAttendanceStatus(record.status);
  const arrival = formatArrivalTime(record.arrivalTime);
  const justified = record.status === 'JUSTIFIED';
  return (
    <div className="flex flex-col gap-2 rounded-card border border-border px-3 py-2.5">
      <div className="flex items-center justify-between gap-2">
        <span className="font-semibold text-ink">{record.instructorName}</span>
        <StatusPill tone={status.tone} dot>{status.label}</StatusPill>
      </div>
      {record.status === 'LATE' && arrival && <p className="text-ink-soft">Llegó a las <span className="tabular-nums">{arrival}</span></p>}
      {justified && record.justificationReason && <p className="whitespace-pre-line text-ink-soft">Motivo: {record.justificationReason}</p>}
      {showHint && justified && <Notice tone="neutral">{UNTAUGHT_CLASS_HINT}</Notice>}
    </div>
  );
}

function ReaderBody({ entry, isTeacher }) {
  const query = useClassSessionTeacherAttendance(entry.classSessionId);
  if (query.isLoading) return <BlockLoading />;
  if (query.isError) return <LoadErrorState bare error={query.error} onRetry={query.refetch} resource="la asistencia del docente" distinguishForbidden />;
  const records = query.data ?? [];
  return (
    <>
      {records.length === 0 ? (
        <p className="text-ink-faint">Todavía no se registró la asistencia del docente.</p>
      ) : (
        records.map((record) => <RecordDetail key={record.instructorId} record={record} showHint={!isTeacher} />)
      )}
      <BlockNote>{isTeacher ? 'La asistencia la registra Preceptoría.' : 'Solo lectura: la asistencia del docente la carga Preceptoría.'}</BlockNote>
    </>
  );
}

export function TeacherAttendanceBlock({ entry, isTeacher }) {
  return (
    <BlockSection title={isTeacher ? 'Tu asistencia' : 'Asistencia del docente'}>
      <ReaderBody entry={entry} isTeacher={isTeacher} />
    </BlockSection>
  );
}

function TeacherDraftCard({ teacher, draft, onChange }) {
  const idPrefix = `teacher-attendance-${teacher.instructorId}`;
  const update = (changes) => onChange({ ...draft, ...changes });
  return (
    <div className="flex flex-col gap-2 rounded-card border border-border px-3 py-2.5">
      <div className="flex items-center justify-between gap-2">
        <span className="font-semibold text-ink">{teacher.instructorName}</span>
        <Select value={draft.status} onValueChange={(status) => update({ status })}>
          <SelectTrigger className="w-[150px] max-md:h-11" aria-label={`Estado de ${teacher.instructorName}`}>
            <SelectValue placeholder="Elegir estado" />
          </SelectTrigger>
          <SelectContent>
            {TEACHER_ATTENDANCE_STATUSES.map((option) => (
              <SelectItem key={option.value} value={option.value}>{option.label}</SelectItem>
            ))}
          </SelectContent>
        </Select>
      </div>
      {draft.status === 'LATE' && (
        <div className="flex flex-col gap-1.5">
          <Label htmlFor={`${idPrefix}-arrival`} className="text-size-13">Hora de llegada</Label>
          <Input
            id={`${idPrefix}-arrival`}
            type="time"
            className="w-[120px] max-md:h-11"
            value={draft.arrivalTime}
            onChange={(event) => update({ arrivalTime: event.target.value })}
          />
        </div>
      )}
      {draft.status === 'JUSTIFIED' && (
        <>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor={`${idPrefix}-reason`} className="text-size-13">Motivo de la justificación</Label>
            <Textarea
              id={`${idPrefix}-reason`}
              className="min-h-14"
              value={draft.reason}
              onChange={(event) => update({ reason: event.target.value.slice(0, REASON_MAX_LENGTH) })}
            />
            <div className="text-right text-size-12 tabular-nums text-ink-faint">{draft.reason.length} / {REASON_MAX_LENGTH}</div>
          </div>
          <Notice tone="neutral">{UNTAUGHT_CLASS_HINT}</Notice>
        </>
      )}
    </div>
  );
}

function RecorderFooter({ canSave, isSaving, onSave, onDone }) {
  return (
    <div className="mt-auto flex justify-end gap-2">
      <Button type="button" variant="outline" className="max-md:h-11" onClick={onDone}>Cancelar</Button>
      <Button type="button" className="max-md:h-11" disabled={!canSave || isSaving} onClick={onSave}>
        {isSaving ? 'Guardando…' : 'Guardar asistencia'}
      </Button>
    </div>
  );
}

function RecorderForm({ entry, teachers, onDone }) {
  const [drafts, setDrafts] = useState(() =>
    Object.fromEntries(teachers.map((teacher) => [teacher.instructorId, teacherAttendanceDraft(teacher.record)])),
  );
  const mutation = useRecordTeacherAttendance(entry.classSessionId);
  const changedTeachers = teachers.filter((teacher) => isTeacherAttendanceChanged(drafts[teacher.instructorId], teacher.record));
  const canSave = changedTeachers.length > 0 && changedTeachers.every((teacher) => isTeacherAttendanceReady(drafts[teacher.instructorId]));

  function updateDraft(instructorId, draft) {
    setDrafts((current) => ({ ...current, [instructorId]: draft }));
  }

  async function save() {
    const requests = changedTeachers.map((teacher) =>
      mutation.mutateAsync({ instructorId: teacher.instructorId, body: teacherAttendanceRequest(drafts[teacher.instructorId]) }),
    );
    try {
      await Promise.all(requests);
      toast.success('Asistencia del docente guardada.');
      onDone();
    } catch (error) {
      toast.error(describeError(error, { fallback: 'No pudimos guardar la asistencia del docente. Probá de nuevo.' }).message);
    }
  }

  return (
    <>
      <BlockSection title="Asistencia del docente">
        {teachers.map((teacher) => (
          <TeacherDraftCard
            key={teacher.instructorId}
            teacher={teacher}
            draft={drafts[teacher.instructorId]}
            onChange={(draft) => updateDraft(teacher.instructorId, draft)}
          />
        ))}
        <BlockNote>Carga de Preceptoría. Se guarda con «Guardar asistencia».</BlockNote>
      </BlockSection>
      <RecorderFooter canSave={canSave} isSaving={mutation.isPending} onSave={save} onDone={onDone} />
    </>
  );
}

function RecorderPlaceholder({ children, onDone }) {
  return (
    <>
      <BlockSection title="Asistencia del docente">{children}</BlockSection>
      <RecorderFooter canSave={false} isSaving={false} onSave={() => {}} onDone={onDone} />
    </>
  );
}

export function TeacherAttendanceRecorder({ entry, type, sectionId, onDone }) {
  const records = useClassSessionTeacherAttendance(entry.classSessionId);
  const instructors = useSectionInstructors(type, sectionId);
  if (records.isLoading || instructors.isLoading) {
    return <RecorderPlaceholder onDone={onDone}><BlockLoading /></RecorderPlaceholder>;
  }
  if (records.isError) {
    return (
      <RecorderPlaceholder onDone={onDone}>
        <LoadErrorState bare error={records.error} onRetry={records.refetch} resource="la asistencia del docente" distinguishForbidden />
      </RecorderPlaceholder>
    );
  }
  if (instructors.isError) {
    return (
      <RecorderPlaceholder onDone={onDone}>
        <LoadErrorState bare error={instructors.error} onRetry={instructors.refetch} resource="los docentes de la comisión" distinguishForbidden />
      </RecorderPlaceholder>
    );
  }
  const teachers = teachersToRecord(instructors.data ?? [], records.data ?? [], entry.classDate);
  if (teachers.length === 0) {
    return (
      <RecorderPlaceholder onDone={onDone}>
        <p className="text-ink-faint">La comisión no tiene docentes asignados para esta fecha.</p>
      </RecorderPlaceholder>
    );
  }
  return <RecorderForm entry={entry} teachers={teachers} onDone={onDone} />;
}
