import { Link } from 'react-router-dom';
import { Card } from '@/components/Card';
import { ChevronRight, CircleCheck, TriangleAlert } from 'lucide-react';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { InfoTip } from '@/components/charts/InfoTip';
import { cn } from '@/lib/utils';
import { EVENT_ROW_CLASS, EventDateBlock } from '@/features/workspace/components/UpcomingEventsCard';

const TITLE = 'Mesas de examen que necesitan atención';
const TIP = 'Mesas con la fecha cumplida que esperan el cierre del acta y mesas próximas que todavía no tienen tribunal.';

const KIND_PILL = {
  close: { tone: 'success', icon: CircleCheck, label: 'Para cerrar' },
  noTribunal: { tone: 'warning', icon: TriangleAlert, label: 'Sin tribunal' },
};

function Row({ item, to }) {
  const pill = KIND_PILL[item.kind];
  return (
    <li>
      <Link to={to} className={cn(EVENT_ROW_CLASS, 'transition-colors hover:bg-neutral-bg/60 focus-visible:outline-2 focus-visible:outline-(--focus-ring)')}>
        <EventDateBlock isoDate={item.date} />
        <span className="min-w-0">
          <span className="block line-clamp-2 text-size-14 font-semibold text-ink">{item.title}</span>
          <span className="block truncate text-size-12 text-ink-faint">{item.subtitle}</span>
        </span>
        <StatusPill tone={pill.tone} icon={pill.icon}>{pill.label}</StatusPill>
        <ChevronRight className="h-4 w-4 text-ink-faint" aria-hidden="true" />
      </Link>
    </li>
  );
}

export function ExamBoardsAttentionCard({ boards, to }) {
  if (boards.state === 'forbidden') return null;
  return (
    <Card as="section" aria-label={TITLE} className="flex min-w-0 flex-col gap-3 p-4">
      <div className="flex items-center gap-1">
        <h3 className="font-heading text-size-16 font-semibold leading-tight text-ink">{TITLE}</h3>
        <InfoTip label={`Qué significa ${TITLE}`}>{TIP}</InfoTip>
      </div>
      {boards.state === 'loading' && <Skeleton className="h-14 w-full" />}
      {boards.state === 'error' && <p role="alert" className="text-size-14 font-semibold text-danger-ink">No pudimos cargar las mesas de examen</p>}
      {boards.state === 'ready' && boards.items.length === 0 && (
        <div className="flex flex-col items-center gap-1 py-6 text-center">
          <p className="font-semibold text-ink">Ninguna mesa necesita atención</p>
          <p className="text-size-13 text-ink-faint">Las mesas para cerrar o sin tribunal aparecen acá.</p>
        </div>
      )}
      {boards.state === 'ready' && boards.items.length > 0 && (
        <ol className="flex flex-col gap-2">
          {boards.items.map((item) => (
            <Row key={item.id} item={item} to={to} />
          ))}
        </ol>
      )}
    </Card>
  );
}
