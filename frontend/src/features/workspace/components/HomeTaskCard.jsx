import { Link } from 'react-router-dom';
import { ChevronRight, CircleCheck, ClipboardCheck, FileText, GraduationCap, Inbox, Lock, Receipt, RefreshCw, TriangleAlert, UserCheck, UserPlus, Wallet, CalendarClock, Armchair } from 'lucide-react';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { InfoTip } from '@/components/charts/InfoTip';
import { cn } from '@/lib/utils';
import { ageText, ageTone } from '@/features/workspace/lib/homeCards';

const ICONS = {
  inbox: Inbox,
  lock: Lock,
  alert: TriangleAlert,
  calendar: CalendarClock,
  receipt: Receipt,
  cap: GraduationCap,
  file: FileText,
  userPlus: UserPlus,
  clip: ClipboardCheck,
  userCheck: UserCheck,
  wallet: Wallet,
  seat: Armchair,
};

const ICON_TONE = {
  danger: 'bg-danger-bg text-danger-ink',
  warning: 'bg-warning-bg text-warning-ink',
  neutral: 'bg-neutral-bg text-neutral-ink',
  highlight: 'bg-highlight-bg text-highlight-ink',
};

const FOOT_TONE = {
  danger: 'text-danger-ink',
  warning: 'text-warning-ink',
  neutral: 'text-ink-faint',
};

export function CardFrame({ card, tone, children, className }) {
  const Icon = ICONS[card.icon];
  return (
    <article
      aria-label={card.title}
      className={cn(
        'relative grid grid-cols-[auto_minmax(0,1fr)_auto] content-start items-start gap-x-3 rounded-card border border-border bg-surface p-4',
        card.wide && 'sm:col-span-2',
        className,
      )}
    >
      <span className={cn('grid h-9 w-9 place-items-center rounded-control', ICON_TONE[tone])}>
        <Icon className="h-[18px] w-[18px]" />
      </span>
      {children}
    </article>
  );
}

function LoadingCard({ card }) {
  return (
    <CardFrame card={card} tone="neutral">
      <div className="col-span-2 flex flex-col gap-2" aria-busy="true">
        <Skeleton className="mt-2 h-4 w-3/4" />
        <Skeleton className="h-8 w-2/5" />
        <Skeleton className="h-3.5 w-3/5" />
      </div>
    </CardFrame>
  );
}

function ErrorCard({ card }) {
  return (
    <CardFrame card={card} tone="neutral">
      <div className="col-span-2 flex flex-col gap-2">
        <h3 className="flex min-h-9 items-center font-heading text-size-16 font-semibold text-ink">{card.title}</h3>
        <div role="alert" className="flex items-center gap-2 text-size-14 font-semibold text-danger-ink">
          <TriangleAlert className="h-[18px] w-[18px]" />
          <span>No pudimos cargar esta tarjeta</span>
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

function ForbiddenCard({ card }) {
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

function BreakdownRows({ rows }) {
  return (
    <div className="relative z-10 col-span-3 mt-3 flex flex-col">
      {rows.map((row) => (
        <Link key={row.to} to={row.to} className="flex min-h-11 items-center justify-between gap-2 border-t border-border px-1 text-size-14 font-medium text-ink hover:bg-neutral-bg/60">
          <span>{row.label}</span>
          <span className="flex items-center gap-1 font-semibold tabular-nums text-ink-soft">
            {row.count}
            <ChevronRight className="h-4 w-4" />
          </span>
        </Link>
      ))}
    </div>
  );
}

export function HomeTaskCard({ card, highlighted = false }) {
  if (card.state === 'loading') return <LoadingCard card={card} />;
  if (card.state === 'forbidden') return <ForbiddenCard card={card} />;
  if (card.state === 'error') return <ErrorCard card={card} />;
  const tone = card.tone ?? ageTone(card.ageDays);
  const foot = card.foot ?? (highlighted ? null : ageText(card.ageDays));
  const isClear = card.count === 0;
  return (
    <CardFrame
      card={card}
      tone={highlighted ? 'highlight' : tone}
      className={cn(
        'transition-colors duration-(--dur-fast)',
        highlighted ? 'border-2 border-highlight p-[15px] has-[a:focus-visible]:outline-2 has-[a:focus-visible]:outline-offset-2 has-[a:focus-visible]:outline-(--focus-ring)' : 'focus-within:border-primary hover:border-primary',
      )}
    >
      <div className="flex min-w-0 flex-col gap-2">
        <h3 className="flex min-h-9 items-center font-heading text-size-16 font-semibold leading-tight text-ink">
          <Link to={card.to} className="after:absolute after:inset-0 after:rounded-card focus-visible:outline-none">
            {card.title}
          </Link>
        </h3>
        <div className="flex min-h-8 items-baseline gap-1.5">
          <span className="font-heading text-size-greeting font-semibold leading-none tabular-nums text-ink">{card.display ?? card.count}</span>
          <span className="text-size-13 text-ink-faint">{card.unit}</span>
        </div>
        {card.support && <p className="text-size-13 text-ink-soft">{card.support}</p>}
        {isClear && card.showWhenClear ? (
          <div className="flex items-center gap-1.5 text-size-12 font-semibold text-success-ink">
            <CircleCheck className="size-3.5" aria-hidden="true" />
            Al día
          </div>
        ) : (
          foot && (
            <div className={cn('flex items-center gap-1.5 text-size-12 font-semibold', FOOT_TONE[tone])}>
              <span className="h-1.5 w-1.5 rounded-full bg-current" />
              {foot}
            </div>
          )
        )}
        {card.linkLabel && (
          <span aria-hidden="true" className="inline-flex items-center gap-1 text-size-13 font-semibold text-primary">
            {card.linkLabel}
            <ChevronRight className="size-4" />
          </span>
        )}
      </div>
      <div className="col-start-3 flex h-9 items-center">
        <InfoTip label={`Qué significa ${card.title}`} className="z-10">{card.tip}</InfoTip>
      </div>
      {card.chevron && <ChevronRight aria-hidden="true" className="pointer-events-none absolute right-4 bottom-4 size-5 text-ink-faint" />}
      {card.rows && <BreakdownRows rows={card.rows} />}
    </CardFrame>
  );
}
