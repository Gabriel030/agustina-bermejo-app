import { useState } from 'react';
import { Link } from 'react-router-dom';
import { ChevronLeft, ChevronRight, Lock, RefreshCw, TriangleAlert } from 'lucide-react';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { parsearFecha } from '@/lib/comisiones';
import { cn } from '@/lib/utils';
import { InfoTip } from '@/components/charts/InfoTip';
import { CardFrame } from '@/features/workspace/components/HomeTaskCard';

const UPCOMING_TIP = 'Lo que viene en el calendario: clases, mesas de examen, evaluaciones, feriados, cierres de período e inscripciones.';

const EVENT_TYPE_PILL = {
  exam: { tone: 'accent', label: 'Mesa de examen' },
  holiday: { tone: 'neutral', label: 'Feriado' },
  close: { tone: 'warning', label: 'Cierre de período' },
  enrollment: { tone: 'success', label: 'Inscripción' },
  start: { tone: 'neutral', label: 'Inicio de período' },
  class: { tone: 'accent', label: 'Clase' },
  due: { tone: 'warning', label: 'Vencimiento' },
  assignment: { tone: 'neutral', label: 'Entrega' },
  evaluation: { tone: 'highlight', label: 'Evaluación' },
};

const PAGE_SIZE = 5;

export const EVENT_ROW_CLASS = 'grid grid-cols-[3.5rem_minmax(0,1fr)_auto_auto] items-center gap-3 rounded-control border border-border bg-surface p-2';

function eventDateParts(isoDate) {
  const date = parsearFecha(isoDate);
  const day = String(date.getDate()).padStart(2, '0');
  const weekday = date.toLocaleDateString('es-AR', { weekday: 'short' }).replace('.', '');
  const month = date.toLocaleDateString('es-AR', { month: 'short' }).replace('.', '');
  return { day, weekdayMonth: `${weekday} ${month}` };
}

export function EventDateBlock({ isoDate }) {
  const { day, weekdayMonth } = eventDateParts(isoDate);
  return (
    <time dateTime={isoDate} className="grid h-11 w-14 place-items-center rounded-control bg-neutral-bg text-center leading-tight">
      <span className="font-heading text-size-16 font-bold tabular-nums text-ink">{day}</span>
      <span className="text-size-12 font-bold uppercase text-ink-faint">{weekdayMonth}</span>
    </time>
  );
}

function EventRowContent({ event }) {
  const pill = EVENT_TYPE_PILL[event.type];
  return (
    <>
      <EventDateBlock isoDate={event.date} />
      <span className="min-w-0">
        <span className="block line-clamp-2 text-size-14 font-semibold text-ink">{event.title}</span>
        {event.subtitle && <span className="block truncate text-size-12 text-ink-faint tabular-nums">{event.subtitle}</span>}
      </span>
      <StatusPill tone={pill.tone}>{pill.label}</StatusPill>
      {event.to ? <ChevronRight className="h-4 w-4 text-ink-faint" aria-hidden="true" /> : <span className="w-4" aria-hidden="true" />}
    </>
  );
}

function UpcomingEventRow({ event }) {
  if (!event.to) {
    return (
      <li className={EVENT_ROW_CLASS}>
        <EventRowContent event={event} />
      </li>
    );
  }
  return (
    <li>
      <Link to={event.to} className={cn(EVENT_ROW_CLASS, 'transition-colors hover:bg-neutral-bg/60 focus-visible:outline-2 focus-visible:outline-(--focus-ring)')}>
        <EventRowContent event={event} />
      </Link>
    </li>
  );
}

function UpcomingEventsHeader({ card, withTip = false, withCalendarLink = false }) {
  return (
    <div className="col-span-2 flex min-h-9 min-w-0 items-center justify-between gap-2">
      <div className="flex min-w-0 items-center gap-1">
        <h3 className="font-heading text-size-16 font-semibold leading-tight text-ink">{card.title}</h3>
        {withTip && <InfoTip label={`Qué significa ${card.title}`}>{UPCOMING_TIP}</InfoTip>}
      </div>
      {withCalendarLink && card.calendarTo && (
        <Button asChild variant="text" size="inline" className="shrink-0 gap-1 text-size-13 font-semibold">
          <Link to={card.calendarTo}>
            Ver calendario
            <ChevronRight className="h-4 w-4" aria-hidden="true" />
          </Link>
        </Button>
      )}
    </div>
  );
}

function UpcomingEventsLoading({ card }) {
  return (
    <CardFrame card={card} tone="neutral">
      <UpcomingEventsHeader card={card} withTip />
      <div className="col-span-3 mt-2 flex flex-col gap-2" role="status" aria-busy="true">
        <span className="sr-only">Cargando próximos eventos</span>
        {[0, 1, 2].map((row) => (
          <div key={row} className={EVENT_ROW_CLASS}>
            <Skeleton className="h-11 w-14 rounded-control" />
            <Skeleton className="h-3.5 w-3/5" />
          </div>
        ))}
      </div>
    </CardFrame>
  );
}

function UpcomingEventsError({ card }) {
  return (
    <CardFrame card={card} tone="neutral">
      <div className="col-span-2 flex flex-col gap-2">
        <h3 className="flex min-h-9 items-center font-heading text-size-16 font-semibold text-ink">{card.title}</h3>
        <div role="alert" className="flex items-center gap-2 text-size-14 font-semibold text-danger-ink">
          <TriangleAlert className="h-[18px] w-[18px]" />
          <span>No pudimos cargar los próximos eventos</span>
        </div>
        <div>
          <Button type="button" variant="text" onClick={card.retry}>
            <RefreshCw className="h-4 w-4" />
            Reintentar
          </Button>
        </div>
      </div>
    </CardFrame>
  );
}

function UpcomingEventsForbidden({ card }) {
  return (
    <CardFrame card={card} tone="neutral">
      <div className="col-span-2 flex flex-col gap-2">
        <h3 className="flex min-h-9 items-center font-heading text-size-16 font-semibold text-ink">{card.title}</h3>
        <div className="flex items-center gap-2 text-size-14 font-semibold text-ink-faint">
          <Lock className="h-[18px] w-[18px]" />
          <span>No tenés acceso a esto</span>
        </div>
      </div>
    </CardFrame>
  );
}

function UpcomingEventsPager({ page, pageCount, onChange }) {
  return (
    <nav aria-label="Páginas de próximos eventos" className="flex items-center justify-between px-1">
      <Button type="button" variant="ghost" size="inline" className="min-h-11 gap-1 px-2" disabled={page === 0} onClick={() => onChange(page - 1)}>
        <ChevronLeft className="h-4 w-4" aria-hidden="true" />
        Anterior
      </Button>
      <span className="text-size-12 text-ink-faint tabular-nums" aria-live="polite">
        {page + 1} de {pageCount}
      </span>
      <Button type="button" variant="ghost" size="inline" className="min-h-11 gap-1 px-2" disabled={page >= pageCount - 1} onClick={() => onChange(page + 1)}>
        Siguiente
        <ChevronRight className="h-4 w-4" aria-hidden="true" />
      </Button>
    </nav>
  );
}

function UpcomingEventsReady({ card }) {
  const [page, setPage] = useState(0);
  const pageCount = Math.max(1, Math.ceil(card.events.length / PAGE_SIZE));
  const currentPage = Math.min(page, pageCount - 1);
  const visibleEvents = card.events.slice(currentPage * PAGE_SIZE, (currentPage + 1) * PAGE_SIZE);
  return (
    <CardFrame card={card} tone="neutral">
      <UpcomingEventsHeader card={card} withTip withCalendarLink />
      <div className="col-span-3 mt-2 flex min-w-0 flex-col gap-2">
        {card.events.length === 0 ? (
          <div className="flex flex-col items-center gap-1 py-6 text-center">
            <p className="font-semibold text-ink">No hay eventos próximos</p>
            <p className="text-size-13 text-ink-faint">Cuando se programe algo, lo vas a ver acá.</p>
          </div>
        ) : (
          <ol className="flex flex-col gap-2">
            {visibleEvents.map((event) => (
              <UpcomingEventRow key={event.id} event={event} />
            ))}
          </ol>
        )}
        {pageCount > 1 && <UpcomingEventsPager page={currentPage} pageCount={pageCount} onChange={setPage} />}
      </div>
    </CardFrame>
  );
}

export function UpcomingEventsCard({ card }) {
  if (card.state === 'loading') return <UpcomingEventsLoading card={card} />;
  if (card.state === 'forbidden') return <UpcomingEventsForbidden card={card} />;
  if (card.state === 'error') return <UpcomingEventsError card={card} />;
  return <UpcomingEventsReady card={card} />;
}
