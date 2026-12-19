import { Link } from 'react-router-dom';
import { Card } from '@/components/Card';
import { ArrowRight } from 'lucide-react';
import { PageContainer } from '@/components/PageContainer';
import { PageTitle } from '@/components/PageTitle';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { useAuth } from '@/context/AuthContext';
import { useMyModules } from '@/hooks/useMyModules';
import { HomeSummary } from '@/features/workspace/components/HomeSummary';
import { SummaryStatCard } from '@/features/workspace/components/SummaryStatCard';
import { MonthlyBillingRunCard } from '@/features/workspace/components/MonthlyBillingRunCard';
import { UpcomingEventsCard } from '@/features/workspace/components/UpcomingEventsCard';
import { splitCards, summarizePending, urgentCard } from '@/features/workspace/lib/homeCards';
import { useAdministrativoPendingCards, useAdministrativoSummaryCards } from '@/features/workspace/hooks/useStaffHomeCards';
import { useUpcomingEvents } from '@/features/workspace/hooks/useUpcomingEvents';
import { cn } from '@/lib/utils';

function PendingChip({ card }) {
  if (card.state === 'loading') return <Skeleton className="h-9 w-44 rounded-control" />;
  return (
    <Button asChild variant="outline" size="sm">
      <Link to={card.to}>
        {card.title}
        <span className="rounded-full bg-neutral-bg px-2 text-size-12 font-semibold tabular-nums text-ink-soft">{card.count}</span>
      </Link>
    </Button>
  );
}

function PendingStrip({ cards }) {
  const visible = cards.filter((card) => card.state === 'ready' || card.state === 'loading');
  if (visible.length === 0) return null;
  return (
    <Card as="section" aria-label="Con pendientes" className="flex flex-wrap items-center gap-2 p-3">
      <h2 className="mr-1 text-size-12 font-bold uppercase tracking-wide text-ink-faint">Con pendientes</h2>
      {visible.map((card) => (
        <PendingChip key={card.id} card={card} />
      ))}
    </Card>
  );
}

export function AdministrativoHome() {
  const { usuario } = useAuth();
  const modules = useMyModules();
  const summaryCards = useAdministrativoSummaryCards({ billingEnabled: modules.billingEnabled });
  const pendingCards = useAdministrativoPendingCards();
  const upcoming = useUpcomingEvents('administrativo');
  const firstName = usuario?.nombre ?? '';
  const allCards = [...summaryCards, ...pendingCards];

  if (summaryCards.every((card) => card.forbidden)) {
    return (
      <PageContainer>
        <LoadErrorState bare distinguishForbidden error={{ status: 403 }} />
      </PageContainer>
    );
  }

  const urgent = urgentCard(splitCards(allCards).pending);

  return (
    <PageContainer>
      <div className="flex flex-wrap items-end justify-between gap-4 max-sm:items-stretch">
        <div className="flex min-w-0 flex-col gap-1.5">
          <span className="text-size-13 font-semibold text-ink-faint">Administrativo</span>
          <PageTitle className="text-size-greeting font-semibold leading-tight max-sm:text-size-page-title">
            {firstName ? `Hola, ${firstName}` : 'Hola'}
          </PageTitle>
          <HomeSummary summary={summarizePending(allCards)} />
        </div>
        {urgent && (
          <Button asChild variant="primary" className="max-sm:w-full">
            <Link to={urgent.to}>
              Empezar por lo más urgente
              <ArrowRight className="size-4" aria-hidden="true" />
            </Link>
          </Button>
        )}
      </div>

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4 *:h-full">
        {summaryCards.map((card) => (
          <SummaryStatCard key={card.id} card={card} withAge />
        ))}
      </div>

      <PendingStrip cards={pendingCards} />

      <div className={cn('grid grid-cols-1 gap-4', modules.billingEnabled && 'lg:grid-cols-2')}>
        <UpcomingEventsCard card={upcoming} />
        {modules.billingEnabled && <MonthlyBillingRunCard />}
      </div>
    </PageContainer>
  );
}
