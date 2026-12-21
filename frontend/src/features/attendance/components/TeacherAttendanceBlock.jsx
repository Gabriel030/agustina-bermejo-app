import { useState } from 'react';
import { describeError } from '@/api/describeError';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { ReadOnlyNotice } from '@/components/ReadOnlyNotice';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { RadioGroup, RadioGroupItem } from '@/components/ui/radio-group';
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
  isTeacherAttendanceReady,
  teacherAttendanceRequest,
  teacherAttendanceStatus,
  teachersToRecord,
} from '@/features/attendance/lib/teacherAttendance';

const UNTAUGHT_CLASS_HINT = 'Si nadie dictó la clase, cancelala para que no cuente en las inasistencias de los alumnos.';

function BlockLoading() {
  return (
    <div className="flex flex-col gap-2" aria-busy="true">
      <span className="sr-only">Cargando la asistencia del docente</span>
      <Skeleton className="h-10" />
      <Skeleton className="h-10" />
    </div>
  );
}

function RecordDetail({ record, showHint }) {
  const status = teacherAttendanceStatus(record.status);
  const arrival = formatArrivalTime(record.arrivalTime);
  return (
    <div className="flex flex-col gap-2 rounded-card border border-border px-3 py-3">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <span className="font-semibold text-ink">{record.instructorName}</span>
        <StatusPill tone={status.tone} dot>{status.label}</StatusPill>
      </div>
      {arrival && <p className="text-ink-faint">Hora de llegada: <span className="tabular-nums text-ink">{arrival}</span></p>}
      {record.status === 'JUSTIFIED' && record.justificationReason && (
        <p className="whitespace-pre-line text-ink-faint">Motivo: <span className="text-ink">{record.justificationReason}</span></p>
      )}
      {showHint && record.status === 'JUSTIFIED' && <Notice tone="neutral">{UNTAUGHT_CLASS_HINT}</Notice>}
    </div>
  );
}

function RecordForm({ classSessionId, teacher }) {
  const record = teacher.record;
  const [status, setStatus] = useState(record?.status ?? '');
  const [arrivalTime, setArrivalTime] = useState(formatArrivalTime(record?.arrivalTime));
  const [reason, setReason] = useState(record?.justificationReason ?? '');
  const mutation = useRecordTeacherAttendance(classSessionId);
  const draft = { status, arrivalTime, reason };
  const idPrefix = `teacher-attendance-${teacher.instructorId}`;

  function save() {
    mutation.mutate(
      { instructorId: teacher.instructorId, body: teacherAttendanceRequest(draft) },
      {
        onSuccess: () => toast.success('Asistencia del docente guardada.'),
        onError: (error) => toast.error(describeError(error, { fallback: 'No pudimos guardar la asistencia del docente. Probá de nuevo.' }).message),
      },
    );
  }

  return (
    <fieldset className="flex flex-col gap-3 rounded-card border border-border px-3 py-3">
      <legend className="px-1 font-semibold text-ink">{teacher.instructorName}</legend>
      <RadioGroup value={status} onValueChange={setStatus} aria-label={`Asistencia de ${teacher.instructorName}`} className="grid grid-cols-2 gap-2">
        {TEACHER_ATTENDANCE_STATUSES.map((option) => (
          <Label
            key={option.value}
            htmlFor={`${idPrefix}-${option.value}`}
            className="flex min-h-11 cursor-pointer items-center gap-3 rounded-control border border-border px-3 text-size-14 font-semibold text-ink has-data-[state=checked]:border-primary has-data-[state=checked]:bg-accent-soft"
          >
            <RadioGroupItem id={`${idPrefix}-${option.value}`} value={option.value} />
            {option.label}
          </Label>
        ))}
      </RadioGroup>
      {status === 'LATE' && (
        <div className="flex flex-col gap-1.5">
          <Label htmlFor={`${idPrefix}-arrival`}>Hora de llegada</Label>
          <Input id={`${idPrefix}-arrival`} type="time" className="max-md:h-11" value={arrivalTime} onChange={(event) => setArrivalTime(event.target.value)} />
        </div>
      )}
      {status === 'JUSTIFIED' && (
        <>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor={`${idPrefix}-reason`}>Motivo</Label>
            <Textarea id={`${idPrefix}-reason`} value={reason} onChange={(event) => setReason(event.target.value.slice(0, REASON_MAX_LENGTH))} />
            <div className="text-right text-size-12 tabular-nums text-ink-faint">{reason.length} / {REASON_MAX_LENGTH}</div>
          </div>
          <Notice tone="neutral">{UNTAUGHT_CLASS_HINT}</Notice>
        </>
      )}
      <Button type="button" className="self-end max-md:h-11" disabled={!isTeacherAttendanceReady(draft) || mutation.isPending} onClick={save}>
        {mutation.isPending ? 'Guardando…' : 'Guardar asistencia'}
      </Button>
    </fieldset>
  );
}

function RecorderView({ entry, type, sectionId, records }) {
  const instructors = useSectionInstructors(type, sectionId);
  if (instructors.isLoading) return <BlockLoading />;
  if (instructors.isError) return <LoadErrorState bare error={instructors.error} onRetry={instructors.refetch} resource="los docentes de la comisión" distinguishForbidden />;
  const teachers = teachersToRecord(instructors.data ?? [], records, entry.classDate);
  if (teachers.length === 0) return <p className="text-ink-faint">La comisión no tiene docentes asignados para esta fecha.</p>;
  return (
    <div className="flex flex-col gap-3">
      {teachers.map((teacher) => (
        <RecordForm key={`${teacher.instructorId}-${teacher.record?.updatedAt ?? 'new'}`} classSessionId={entry.classSessionId} teacher={teacher} />
      ))}
    </div>
  );
}

function ReaderView({ records, isTeacher }) {
  return (
    <div className="flex flex-col gap-3">
      <ReadOnlyNotice>La asistencia del docente la registra Preceptoría.</ReadOnlyNotice>
      {records.length === 0 ? (
        <p className="text-ink-faint">Todavía no se registró la asistencia del docente.</p>
      ) : (
        records.map((record) => <RecordDetail key={record.instructorId} record={record} showHint={!isTeacher} />)
      )}
    </div>
  );
}

function BlockBody({ entry, type, sectionId, canRecord, isTeacher }) {
  const query = useClassSessionTeacherAttendance(entry.classSessionId, { enabled: !entry.canceled });
  if (entry.canceled) return <p className="text-ink-faint">La clase está cancelada: no cuenta para las inasistencias y no se registra la asistencia del docente.</p>;
  if (query.isLoading) return <BlockLoading />;
  if (query.isError) return <LoadErrorState bare error={query.error} onRetry={query.refetch} resource="la asistencia del docente" distinguishForbidden />;
  const records = query.data ?? [];
  if (canRecord) return <RecorderView entry={entry} type={type} sectionId={sectionId} records={records} />;
  return <ReaderView records={records} isTeacher={isTeacher} />;
}

export function TeacherAttendanceBlock(props) {
  return (
    <section className="flex flex-col gap-2" aria-labelledby="teacher-attendance-title">
      <h3 id="teacher-attendance-title" className="font-heading text-size-14 font-bold text-ink">Asistencia del docente</h3>
      <BlockBody {...props} />
    </section>
  );
}
