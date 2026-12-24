import { ChoiceChip } from '@/components/ChoiceChip';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { eventTypeMeta } from '@/features/workspace/components/calendar/calendarEventMeta';

export function CalendarFilters({ types, activeTypes, counts, subject, subjects, onToggleType, onChangeSubject }) {
  return (
    <div className="flex flex-col gap-3">
      <h2 className="font-heading text-size-14 font-semibold text-ink">Filtros</h2>
      <div className="flex flex-wrap gap-2">
        {types.map((type) => (
          <ChoiceChip
            key={type}
            selected={activeTypes.has(type)}
            onClick={() => onToggleType(type)}
            className="min-h-11 sm:min-h-0"
          >
            {eventTypeMeta(type).plural} <span className="tabular-nums">{counts[type]}</span>
          </ChoiceChip>
        ))}
      </div>
      <div className="flex flex-col gap-1">
        <label htmlFor="calendar-subject-filter" className="text-size-12 font-semibold text-ink-soft">
          Materia
        </label>
        <NativeSelect id="calendar-subject-filter" value={subject} onChange={(event) => onChangeSubject(event.target.value)}>
          <NativeSelectOption value="">Todas las materias</NativeSelectOption>
          {subjects.map((name) => (
            <NativeSelectOption key={name} value={name}>
              {name}
            </NativeSelectOption>
          ))}
        </NativeSelect>
        <p className="text-size-12 text-ink-faint">Los feriados se muestran siempre, aunque filtres por materia.</p>
      </div>
    </div>
  );
}
