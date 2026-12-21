import { Link } from 'react-router-dom';
import { Card } from '@/components/Card';
import { ArrowRight, Check, CircleCheck } from 'lucide-react';
import { PageContainer } from '@/components/PageContainer';
import { Stagger } from '@/components/Stagger';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Button } from '@/components/ui/button';
import { useAuth } from '@/context/AuthContext';
import { PrimerosPasosPrompt } from '@/features/onboarding';
import { AttendanceRiskCard } from '@/features/attendance';
import { NewsCarousel } from '@/features/news';
import { HomeTaskCard } from '@/features/workspace/components/HomeTaskCard';
import { HomeSummary } from '@/features/workspace/components/HomeSummary';
import { HomeStatusStrip } from '@/features/workspace/components/HomeStatusStrip';
import { UpcomingEventsCard } from '@/features/workspace/components/UpcomingEventsCard';
import { splitCards, summarizePending, urgentCard } from '@/features/workspace/lib/homeCards';

function gridItemClass(child) {
  return child.props.card?.wide ? '*:h-full sm:col-span-2' : '*:h-full';
}

function AllClearState() {
  return (
    <Card className="flex flex-col items-center gap-2 px-6 py-12 text-center">
      <span className="grid size-14 place-items-center rounded-full bg-success-bg text-success-ink">
        <Check className="size-7" aria-hidden="true" />
      </span>
      <h2 className="font-heading text-size-16 font-semibold text-ink">Todo al día</h2>
      <p className="text-size-14 text-ink-faint">No tenés nada pendiente hoy.</p>
    </Card>
  );
}

export function RoleHome({ roleLabel, riskRole, cards, upcoming, highlightUrgent = true, showAllCards = false, attention = null, showNews = false }) {
  const { usuario } = useAuth();
  const firstName = usuario?.nombre ?? '';
  const everyCardForbidden = cards.length > 0 && cards.every((card) => card.forbidden);

  if (everyCardForbidden) {
    return (
      <PageContainer>
        <LoadErrorState bare distinguishForbidden error={{ status: 403 }} />
      </PageContainer>
    );
  }

  const stripCards = cards.filter((card) => card.compact);
  const { allClear, pending: allPending } = splitCards(cards);
  const { pending, unsettled, forbidden, clear } = splitCards(cards.filter((card) => !card.compact));
  const urgent = urgentCard(allPending);
  const summary = summarizePending(cards);

  return (
    <PageContainer>
      {showNews && <NewsCarousel />}
      <div className="flex flex-wrap items-end justify-between gap-4 max-sm:items-stretch">
        <div className="flex min-w-0 flex-col gap-1.5">
          <span className="text-size-13 font-semibold text-ink-faint">{roleLabel}</span>
          <h1 className="font-heading text-size-greeting font-semibold leading-tight tracking-tight text-ink max-sm:text-size-page-title">
            {firstName ? `Hola, ${firstName}` : 'Hola'}
          </h1>
          <HomeSummary summary={summary} />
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

      {allClear && !showAllCards ? (
        <PrimerosPasosPrompt fallback={<AllClearState />} />
      ) : (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
          <Stagger className={gridItemClass}>
            {[
              ...(showAllCards ? cards : [...pending, ...unsettled, ...forbidden]).map((card) => (
                <HomeTaskCard key={card.id} card={card} highlighted={highlightUrgent && card === urgent} />
              )),
              ...(riskRole ? [<AttendanceRiskCard key="at-risk" role={riskRole} />] : []),
            ]}
          </Stagger>
        </div>
      )}

      {stripCards.length > 0 && <HomeStatusStrip cards={stripCards} />}

      {!allClear && !showAllCards && clear.length > 0 && (
        <div className="flex flex-wrap items-center gap-2 text-size-13 font-semibold text-success-ink">
          <span className="mr-1 text-size-12 font-bold uppercase tracking-wide text-ink-faint">Al día</span>
          <CircleCheck className="size-4" aria-hidden="true" />
          Sin pendientes: {clear.map((card) => card.title).join(' · ')}
        </div>
      )}

      {attention ? (
        <div className="grid grid-cols-1 items-start gap-4 lg:grid-cols-2">
          <UpcomingEventsCard card={upcoming} />
          {attention}
        </div>
      ) : (
        <UpcomingEventsCard card={upcoming} />
      )}

      {allClear && riskRole && (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
          <AttendanceRiskCard role={riskRole} />
        </div>
      )}
    </PageContainer>
  );
}
