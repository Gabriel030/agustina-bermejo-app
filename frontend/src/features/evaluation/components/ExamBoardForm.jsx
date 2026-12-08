import { ChoiceChip } from '@/components/ChoiceChip';
import { GlassCard } from '@/components/GlassCard';
import { Input } from '@/components/ui/input';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { ToggleGroup, ToggleGroupItem } from '@/components/ui/toggle-group';
import { SUBJECT_KIND, SUBJECT_KIND_LABEL, examBoardFieldAria } from '../lib/examBoardForm';
import { ExamBoardField } from './ExamBoardField';

const TOUCH_INPUT = 'min-h-11 md:min-h-8';
const TOUCH_SELECT = '[&_select]:h-11 md:[&_select]:h-8';
const KIND_ITEM = 'min-h-11 px-4 text-ink-soft data-[state=on]:bg-accent-soft data-[state=on]:text-primary md:min-h-8';

function OptionSelect({ value, onChange, options, placeholder, aria }) {
  return (
    <NativeSelect className={TOUCH_SELECT} value={value} onChange={(event) => onChange(event.target.value)} {...aria}>
      <NativeSelectOption value="">{placeholder}</NativeSelectOption>
      {options.map((option) => (
        <NativeSelectOption key={option.value} value={String(option.value)}>
          {option.label}
        </NativeSelectOption>
      ))}
    </NativeSelect>
  );
}

export function ExamBoardForm({ values, onChange, errors, warnings, options }) {
  const isCourseSubject = values.kind === SUBJECT_KIND.COURSE_SUBJECT;
  const subjectField = isCourseSubject ? 'courseSubjectId' : 'subjectId';

  function toggleInstructor(instructorId) {
    const selected = values.tribunalInstructorIds;
    const next = selected.includes(instructorId) ? selected.filter((id) => id !== instructorId) : [...selected, instructorId];
    onChange('tribunalInstructorIds', next);
  }

  return (
    <GlassCard className="flex flex-col gap-5 p-4 sm:p-6">
      <div className="flex flex-col gap-1.5">
        <span id="exam-board-kind-label" className="text-size-14 font-medium text-ink">
          Tipo de materia
        </span>
        <ToggleGroup
          type="single"
          variant="outline"
          spacing={0}
          value={values.kind}
          onValueChange={(next) => next && onChange('kind', next)}
          aria-labelledby="exam-board-kind-label"
        >
          {Object.values(SUBJECT_KIND).map((kind) => (
            <ToggleGroupItem key={kind} value={kind} className={KIND_ITEM}>
              {SUBJECT_KIND_LABEL[kind]}
            </ToggleGroupItem>
          ))}
        </ToggleGroup>
      </div>

      <div className="grid gap-4 md:grid-cols-2">
        <ExamBoardField id="exam-board-subject" label={SUBJECT_KIND_LABEL[values.kind]} error={errors[subjectField]}>
          <OptionSelect
            value={values[subjectField]}
            onChange={(next) => onChange(subjectField, next)}
            options={isCourseSubject ? options.courseSubjectOptions : options.subjectOptions}
            placeholder="Elegí una opción"
            aria={examBoardFieldAria('exam-board-subject', { error: errors[subjectField] })}
          />
        </ExamBoardField>
        <ExamBoardField id="exam-board-term" label="Período" error={errors.termId}>
          <OptionSelect
            value={values.termId}
            onChange={(next) => onChange('termId', next)}
            options={options.termOptions}
            placeholder="Elegí un período"
            aria={examBoardFieldAria('exam-board-term', { error: errors.termId })}
          />
        </ExamBoardField>
      </div>

      <div className="grid gap-4 md:grid-cols-2">
        <ExamBoardField id="exam-board-date" label="Fecha y hora del examen" error={errors.examDate} warning={warnings.examDate}>
          <Input
            type="datetime-local"
            className={TOUCH_INPUT}
            value={values.examDate}
            onChange={(event) => onChange('examDate', event.target.value)}
            {...examBoardFieldAria('exam-board-date', { error: errors.examDate, warning: warnings.examDate })}
          />
        </ExamBoardField>
        <ExamBoardField id="exam-board-classroom" label="Aula" optional>
          <Input
            className={TOUCH_INPUT}
            value={values.classroom}
            onChange={(event) => onChange('classroom', event.target.value)}
            {...examBoardFieldAria('exam-board-classroom', {})}
          />
        </ExamBoardField>
      </div>

      <div className="grid gap-4 md:grid-cols-2">
        <ExamBoardField id="exam-board-registration-start" label="Abre la inscripción" optional>
          <Input
            type="datetime-local"
            className={TOUCH_INPUT}
            value={values.registrationStart}
            onChange={(event) => onChange('registrationStart', event.target.value)}
            {...examBoardFieldAria('exam-board-registration-start', {})}
          />
        </ExamBoardField>
        <ExamBoardField id="exam-board-registration-end" label="Cierra la inscripción" optional error={errors.registrationEnd}>
          <Input
            type="datetime-local"
            className={TOUCH_INPUT}
            value={values.registrationEnd}
            onChange={(event) => onChange('registrationEnd', event.target.value)}
            {...examBoardFieldAria('exam-board-registration-end', { error: errors.registrationEnd })}
          />
        </ExamBoardField>
      </div>

      <div className="flex flex-col gap-2">
        <span id="exam-board-tribunal-label" className="text-size-14 font-medium text-ink">
          Tribunal <span className="font-normal text-ink-faint">(opcional)</span>
        </span>
        <div role="group" aria-labelledby="exam-board-tribunal-label" className="flex flex-wrap gap-2">
          {options.instructorOptions.map((instructor) => (
            <ChoiceChip
              key={instructor.value}
              selected={values.tribunalInstructorIds.includes(instructor.value)}
              onClick={() => toggleInstructor(instructor.value)}
              className="min-h-11 md:min-h-8"
            >
              {instructor.label}
            </ChoiceChip>
          ))}
        </div>
      </div>
    </GlassCard>
  );
}
