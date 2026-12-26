import { eventTypeMeta } from '@/features/workspace/components/calendar/calendarEventMeta';

export function CalendarLegend({ types }) {
  return (
    <ul aria-label="Leyenda" className="flex flex-wrap gap-x-4 gap-y-1 text-size-12 text-ink-soft">
      {types.map((type) => {
        const meta = eventTypeMeta(type);
        return (
          <li key={type}>
            <span aria-hidden="true" className={meta.tone}>{meta.glyph}</span> {meta.label}
          </li>
        );
      })}
      <li>
        <span className="line-through">Tachado</span> cancelado
      </li>
    </ul>
  );
}
