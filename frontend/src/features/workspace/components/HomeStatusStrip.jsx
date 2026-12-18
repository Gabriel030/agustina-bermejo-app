import { Link } from 'react-router-dom';
import { CircleCheck } from 'lucide-react';

const LABEL_CLASS = 'text-size-12 font-bold uppercase tracking-wide text-ink-faint';

export function HomeStatusStrip({ cards }) {
  const ready = cards.filter((card) => card.state === 'ready');
  const pending = ready.filter((card) => card.count > 0);
  const clear = ready.filter((card) => card.count === 0);
  if (ready.length === 0) return null;
  return (
    <section aria-label="Estado de los demás pendientes" className="flex flex-wrap items-center gap-x-6 gap-y-2">
      <div className="flex flex-wrap items-center gap-2">
        <span className={LABEL_CLASS}>Al día</span>
        {clear.length === 0 ? (
          <span className="text-size-13 text-ink-soft">Nada por ahora</span>
        ) : (
          <span className="flex items-center gap-1.5 text-size-13 font-semibold text-success-ink">
            <CircleCheck className="size-4" aria-hidden="true" />
            {clear.map((card) => card.title).join(' · ')}
          </span>
        )}
      </div>
      {pending.length > 0 && (
        <div className="flex flex-wrap items-center gap-2">
          <span className={LABEL_CLASS}>Con pendientes</span>
          {pending.map((card) => (
            <Link
              key={card.id}
              to={card.to}
              className="inline-flex min-h-11 items-center gap-2 rounded-full border border-border bg-surface px-3.5 text-size-13 font-semibold text-ink transition-colors hover:border-primary focus-visible:outline-2 focus-visible:outline-(--focus-ring) sm:min-h-9"
            >
              {card.title}
              <span className="grid min-w-6 place-items-center rounded-full bg-neutral-bg px-1.5 text-size-12 font-bold tabular-nums text-ink-soft">{card.count}</span>
            </Link>
          ))}
        </div>
      )}
    </section>
  );
}
