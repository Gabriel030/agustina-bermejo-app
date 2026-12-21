import { useState } from 'react';
import { Button } from '@/components/ui/button';
import { Label } from '@/components/ui/label';
import { Textarea } from '@/components/ui/textarea';
import { Sheet, SheetContent, SheetDescription, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import { StatusPill } from '@/components/StatusPill';
import { ReadOnlyNotice } from '@/components/ReadOnlyNotice';
import { toast } from '@/components/ui/toast-store';
import { TeacherAttendanceBlock } from '@/features/attendance/components/TeacherAttendanceBlock';
import { useUpdateClassSessionNotes } from '@/features/attendance/hooks/useClassBook';
import { OBSERVATIONS_MAX_LENGTH, TOPIC_MAX_LENGTH, canEditTopic, formatClassDate, formatClassTime } from '@/features/attendance/lib/classBook';

function ReadOnlyField({ label, value, emptyText }) {
  return (
    <div className="flex flex-col gap-1">
      <span className="text-size-12 text-ink-faint">{label}</span>
      {value ? <p className="whitespace-pre-line text-ink">{value}</p> : <p className="text-ink-faint">{emptyText}</p>}
    </div>
  );
}

function EditForm({ entry, type, sectionId, onDone, children }) {
  const [topic, setTopic] = useState(entry.topic ?? '');
  const [observations, setObservations] = useState(entry.observations ?? '');
  const mutation = useUpdateClassSessionNotes(type, sectionId);
  const unchanged = topic.trim() === '' && observations === (entry.observations ?? '');

  function save() {
    mutation.mutate(
      { classDate: entry.classDate, topic: topic.trim(), observations },
      {
        onSuccess: () => {
          toast.success('Tema guardado.');
          onDone();
        },
        onError: (error) => toast.error(error.message || 'No pudimos guardar los cambios. Probá de nuevo.'),
      },
    );
  }

  return (
    <div className="flex flex-1 flex-col gap-4">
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
      {children}
      <div className="mt-auto flex justify-end gap-2">
        <Button type="button" variant="outline" className="max-md:h-11" onClick={onDone}>Cancelar</Button>
        <Button type="button" className="max-md:h-11" disabled={unchanged || mutation.isPending} onClick={save}>
          {mutation.isPending ? 'Guardando…' : 'Guardar cambios'}
        </Button>
      </div>
    </div>
  );
}

export function ClassSessionSheet({ entry, type, sectionId, isTeacher, teacherAttendance, onClose }) {
  const editable = entry ? canEditTopic(entry, isTeacher) : false;
  const showAttendance = Boolean(entry && teacherAttendance?.visible && !entry.canceled);
  const attendanceBlock = showAttendance ? (
    <TeacherAttendanceBlock entry={entry} type={type} sectionId={sectionId} canRecord={teacherAttendance.canRecord} isTeacher={isTeacher} />
  ) : null;
  return (
    <Sheet open={!!entry} onOpenChange={(open) => !open && onClose()}>
      <SheetContent className="w-full overflow-y-auto p-5 sm:max-w-[440px] max-md:h-[85vh] max-md:rounded-t-dialog" side="right">
        {entry && (
          <>
            <SheetHeader className="p-0">
              <SheetTitle>Clase del {formatClassDate(entry.classDate)}</SheetTitle>
              <SheetDescription>{formatClassTime(entry)} · {entry.classroom} · {entry.instructorName}</SheetDescription>
            </SheetHeader>
            {entry.canceled && <StatusPill tone="warning">Clase cancelada</StatusPill>}
            {editable ? (
              <EditForm entry={entry} type={type} sectionId={sectionId} onDone={onClose}>{attendanceBlock}</EditForm>
            ) : (
              <div className="flex flex-col gap-4">
                <ReadOnlyNotice>
                  {isTeacher && !entry.canceled ? 'Corregir un tema ya cargado se habilita próximamente.' : 'El tema lo carga el docente de la comisión.'}
                </ReadOnlyNotice>
                <ReadOnlyField label="Tema dictado" value={entry.topic} emptyText="Sin tema cargado" />
                <ReadOnlyField label="Observaciones" value={entry.observations} emptyText="Sin observaciones" />
                {attendanceBlock}
                <Button type="button" variant="outline" className="self-end max-md:h-11" onClick={onClose}>Cerrar</Button>
              </div>
            )}
          </>
        )}
      </SheetContent>
    </Sheet>
  );
}
