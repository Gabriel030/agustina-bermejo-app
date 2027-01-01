import { useId } from 'react';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { NativeSelect } from '@/components/ui/native-select';
import { SectionPendingScheduleNotice } from '@/features/academic-structure/components/SectionPendingScheduleNotice';
import { SectionScheduleRequestAction } from '@/features/academic-structure/components/SectionScheduleRequestAction';
import { WEEKDAYS } from '@/features/academic-structure/lib/classroomAvailability';
import { formatSlot } from '@/features/academic-structure/lib/sectionScheduleRequest';
import { toSlotDrafts } from '@/features/academic-structure/lib/courseEditionEdit';

const NEW_SLOT = { classroomId: null, dayOfWeek: 'MONDAY', startTime: '08:00', endTime: '12:00' };

function Field({ label, children }) {
  const id = useId();
  return (
    <div className="flex min-w-0 flex-col gap-1.5">
      <label htmlFor={id} className="text-size-12 font-medium uppercase tracking-wide text-ink-faint">{label}</label>
      {children(id)}
    </div>
  );
}

function SlotFields({ index, slot, classrooms, onChange, onRemove }) {
  return (
    <div role="group" aria-label={`Horario ${index + 1}`} className="grid grid-cols-1 gap-3 sm:grid-cols-[1fr_1.4fr_auto_auto_auto] sm:items-end">
      <Field label="Día">
        {(id) => (
          <NativeSelect id={id} value={slot.dayOfWeek} onChange={(e) => onChange({ ...slot, dayOfWeek: e.target.value })}>
            {WEEKDAYS.map((day) => <option key={day.id} value={day.id}>{day.label}</option>)}
          </NativeSelect>
        )}
      </Field>
      <Field label="Aula">
        {(id) => (
          <NativeSelect id={id} value={slot.classroomId ?? ''} onChange={(e) => onChange({ ...slot, classroomId: e.target.value ? Number(e.target.value) : null })}>
            <option value="">Elegí un aula…</option>
            {classrooms.map((room) => <option key={room.id} value={room.id}>{`${room.name} (${room.capacity} lugares)`}</option>)}
          </NativeSelect>
        )}
      </Field>
      <Field label="Desde">
        {(id) => <Input id={id} type="time" value={slot.startTime} onChange={(e) => onChange({ ...slot, startTime: e.target.value })} />}
      </Field>
      <Field label="Hasta">
        {(id) => <Input id={id} type="time" value={slot.endTime} onChange={(e) => onChange({ ...slot, endTime: e.target.value })} />}
      </Field>
      <Button type="button" variant="ghost" size="sm" className="min-h-11" onClick={onRemove}>Quitar</Button>
    </div>
  );
}

export function CourseEditionSectionFields({ section, cycle, draft, assignments, instructors, classrooms, canChangeInstructor, editsSchedule, requestsSchedule, onChange }) {
  const lead = assignments.find((assignment) => assignment.role === 'LEAD');
  const slots = draft.slots ?? toSlotDrafts(section.slots);
  const changeSlot = (index, slot) => onChange({ ...draft, slots: slots.map((current, i) => (i === index ? slot : current)) });

  return (
    <fieldset className="flex flex-col gap-3 rounded-control border border-surface-border p-4">
      <legend className="px-1 font-heading text-size-13-5 font-semibold text-ink">{section.subjectName}</legend>
      {canChangeInstructor ? (
        <Field label="Docente titular">
          {(id) => (
            <NativeSelect id={id} value={draft.instructorId ?? lead?.instructorId ?? ''} onChange={(e) => onChange({ ...draft, instructorId: e.target.value ? Number(e.target.value) : null })}>
              <option value="" disabled>Sin titular</option>
              {instructors.map((instructor) => <option key={instructor.id} value={instructor.id}>{instructor.name}</option>)}
            </NativeSelect>
          )}
        </Field>
      ) : (
        <p className="text-size-13 text-ink">{`Docente titular: ${lead?.instructorNombre ?? 'Sin titular'}`}</p>
      )}
      {editsSchedule ? (
        <>
          {slots.map((slot, index) => (
            <SlotFields
              key={index}
              index={index}
              slot={slot}
              classrooms={classrooms}
              onChange={(next) => changeSlot(index, next)}
              onRemove={() => onChange({ ...draft, slots: slots.filter((_, i) => i !== index) })}
            />
          ))}
          <Button type="button" variant="outline" size="sm" className="min-h-11 w-fit" onClick={() => onChange({ ...draft, slots: [...slots, NEW_SLOT] })}>
            Agregar horario
          </Button>
        </>
      ) : (
        <div className="flex flex-col gap-2">
          <p className="text-size-13 text-ink">{section.slots.length ? section.slots.map((slot) => formatSlot(slot)).join(', ') : 'Sin horario'}</p>
          {cycle.status === 'PENDING_APPROVAL' && <p className="text-size-12 text-ink-faint">El horario está en revisión y no se puede cambiar.</p>}
          {cycle.status === 'APPROVED' && <p className="text-size-12 text-ink-faint">Cambiar el aula o el horario pide autorización.</p>}
          {requestsSchedule && <div><SectionScheduleRequestAction section={section} cycle={cycle} sectionKind="COURSE" /></div>}
          <SectionPendingScheduleNotice section={section} />
        </div>
      )}
    </fieldset>
  );
}
