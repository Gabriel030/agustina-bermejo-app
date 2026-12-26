function EmptyValue({ message = 'Todavía no se cargó este rubro.' }) {
  return <p className="text-size-13 text-ink-faint">{message}</p>;
}

function TextValue({ block, values }) {
  const text = values[block.key];
  if (text.trim().length === 0) return <EmptyValue />;
  return <p className="whitespace-pre-line text-size-14 leading-relaxed text-ink">{text}</p>;
}

function FormationValue({ values }) {
  if (values.formationGroup.trim().length === 0) return <EmptyValue />;
  return <p className="text-size-14 text-ink">{`${values.formationGroup} · orden ${values.formationOrder}`}</p>;
}

function HoursValue({ values }) {
  if (values.resolutionHours === '' && values.weeklyModules === '') return <EmptyValue />;
  const hours = values.resolutionHours || '—';
  const modules = values.weeklyModules || '—';
  return <p className="text-size-14 text-ink tabular-nums">{`${hours} horas reloj · ${modules} módulos por semana`}</p>;
}

function OutcomesValue({ values }) {
  if (values.learningOutcomes.length === 0) return <EmptyValue />;
  return (
    <ol className="flex flex-col gap-2">
      {values.learningOutcomes.map((outcome, index) => (
        <li key={`${index}-${outcome.text}`} className="flex items-start gap-3">
          <span className="flex size-6 shrink-0 items-center justify-center rounded-full bg-neutral-bg text-size-12 font-bold text-ink-soft tabular-nums">
            {index + 1}
          </span>
          <p className="text-size-14 text-ink">{outcome.text}</p>
        </li>
      ))}
    </ol>
  );
}

function UnitsValue({ values }) {
  if (values.units.length === 0) return <EmptyValue message="Todavía no se cargó ninguna unidad." />;
  return (
    <ol className="flex flex-col gap-3">
      {values.units.map((unit, index) => {
        const topics = unit.topics.split('\n').filter((topic) => topic.trim().length > 0);
        return (
          <li key={`${index}-${unit.title}`} className="flex items-start gap-3">
            <span className="flex size-6 shrink-0 items-center justify-center rounded-full bg-neutral-bg text-size-12 font-bold text-ink-soft tabular-nums">
              {index + 1}
            </span>
            <div className="flex min-w-0 flex-col gap-1.5">
              <h3 className="text-size-14 font-bold text-ink">{unit.title}</h3>
              {unit.content.trim().length > 0 && <p className="text-size-13 text-ink-soft">{unit.content}</p>}
              {topics.length > 0 && (
                <ul className="flex flex-wrap gap-1.5">
                  {topics.map((topic) => (
                    <li key={topic} className="rounded-full bg-neutral-bg px-2.5 py-0.5 text-size-12 text-ink-soft">
                      {topic}
                    </li>
                  ))}
                </ul>
              )}
            </div>
          </li>
        );
      })}
    </ol>
  );
}

const VALUE_BY_TYPE = {
  text: TextValue,
  formation: FormationValue,
  hours: HoursValue,
  outcomes: OutcomesValue,
  units: UnitsValue,
};

export function SyllabusBlockValue({ block, values }) {
  const Value = VALUE_BY_TYPE[block.type];
  return <Value block={block} values={values} />;
}
