import { Link } from 'react-router-dom';
import { ArrowRight, Check, CircleCheck } from 'lucide-react';
import { Card } from '@/components/Card';
import { PageContainer } from '@/components/PageContainer';
import { PageTitle } from '@/components/PageTitle';
import { Stagger } from '@/components/Stagger';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { useAuth } from '@/context/AuthContext';
import { useActiveRole } from '@/hooks/useActiveRole';
import { useMyModules } from '@/hooks/useMyModules';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { roleLabel } from '@/lib/activeRole';
import { cn } from '@/lib/utils';
import { PrimerosPasosPrompt } from '@/features/onboarding';
import { AttendanceRiskCard } from '@/features/attendance';
import { NewsCarousel } from '@/features/news';
import { MissingHolidaysNotice } from '@/features/academic-structure';
import { ExamBoardsAttentionCard } from '@/features/workspace/components/ExamBoardsAttentionCard';
import { HomeCardCollector } from '@/features/workspace/components/HomeCardSources';
import { HomeStatusStrip } from '@/features/workspace/components/HomeStatusStrip';
import { HomeSummary } from '@/features/workspace/components/HomeSummary';
import { HomeTaskCard } from '@/features/workspace/components/HomeTaskCard';
import { InstituteStatusCard } from '@/features/workspace/components/InstituteStatusCard';
import { MonthlyBillingRunCard } from '@/features/workspace/components/MonthlyBillingRunCard';
import { SummaryStatCard } from '@/features/workspace/components/SummaryStatCard';
import { UpcomingEventsCard } from '@/features/workspace/components/UpcomingEventsCard';
import { useInstituteStatusRows } from '@/features/workspace/hooks/useInstituteStatusRows';
import { usePreceptorExamBoardsAttention } from '@/features/workspace/hooks/useStaffHomeCards';
import { useUpcomingEvents } from '@/features/workspace/hooks/useUpcomingEvents';
import { grantedHomeCards } from '@/features/workspace/lib/homeCatalog';
import { splitCards, summarizePending, urgentCard } from '@/features/workspace/lib/homeCards';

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

function pendingSentence(card) {
  if (card?.state !== 'ready') return null;
  if (card.count === 0) return 'No tenés trámites esperando tu decisión.';
  return `Tenés ${card.count} ${card.count === 1 ? 'trámite esperando' : 'trámites esperando'} tu decisión.`;
}

function gridItemClass(child) {
  return child.props.card?.wide ? '*:h-full sm:col-span-2' : '*:h-full';
}

function InstituteStatusPanel() {
  return <InstituteStatusCard rows={useInstituteStatusRows()} />;
}

function ExamBoardsPanel() {
  return <ExamBoardsAttentionCard boards={usePreceptorExamBoardsAttention()} to="/mesas-de-examen" />;
}

function ForbiddenHome() {
  return (
    <PageContainer>
      <LoadErrorState bare distinguishForbidden error={{ status: 403 }} />
    </PageContainer>
  );
}

function HomeBoard({ cards, granted, roleBase }) {
  const { usuario } = useAuth();
  const upcoming = useUpcomingEvents(roleBase);
  const firstName = usuario?.nombre ?? '';
  const has = (id) => granted.includes(id);

  const summaryCards = cards.filter((card) => card.slot === 'summary');
  const pendingCards = cards.filter((card) => card.slot === 'pending');
  const taskCards = cards.filter((card) => card.slot === 'task');
  const primaryCards = summaryCards.length > 0 ? summaryCards : taskCards;

  if (primaryCards.length > 0 && primaryCards.every((card) => card.forbidden)) return <ForbiddenHome />;

  const decisionCard = summaryCards.find((card) => card.id === 'approvals');
  const urgencyPool = [...(decisionCard ? [] : summaryCards), ...pendingCards, ...taskCards];
  const urgent = decisionCard ? null : urgentCard(splitCards(urgencyPool).pending);
  const sentence = pendingSentence(decisionCard);

  const teaches = has('todayAttendance');
  const stripCards = taskCards.filter((card) => card.compact);
  const { allClear } = splitCards(taskCards);
  const { pending, unsettled, forbidden, clear } = splitCards(taskCards.filter((card) => !card.compact));
  const highlightUrgent = !teaches && stripCards.length === 0;
  const listed = teaches ? taskCards : [...pending, ...unsettled, ...forbidden];
  const showsRisk = has('attendanceRiskDetail');
  const everythingClear = taskCards.length > 0 && allClear;

  const sidePanels = [
    has('instituteStatus') && <InstituteStatusPanel key="instituteStatus" />,
    has('examBoardsAttention') && <ExamBoardsPanel key="examBoards" />,
    has('monthlyBillingRun') && <MonthlyBillingRunCard key="monthlyRun" />,
  ].filter(Boolean);

  return (
    <PageContainer>
      {has('news') && <NewsCarousel />}
      <div className="flex flex-wrap items-end justify-between gap-4 max-sm:items-stretch">
        <div className="flex min-w-0 flex-col gap-1.5">
          <span className="text-size-13 font-semibold text-ink-faint">{roleLabel(roleBase?.toUpperCase())}</span>
          <PageTitle className="text-size-greeting font-semibold leading-tight max-sm:text-size-page-title">
            {firstName ? `Hola, ${firstName}` : 'Hola'}
          </PageTitle>
          {decisionCard
            ? sentence && <p className="text-size-14 text-ink-soft sm:text-size-16">{sentence}</p>
            : <HomeSummary summary={summarizePending(urgencyPool)} />}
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

      {has('holidaysNotice') && <MissingHolidaysNotice holidaysPath="/feriados" />}

      {summaryCards.length > 0 && (
        <>
          <h2 className="sr-only">Resumen del instituto</h2>
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4 *:h-full">
            <Stagger className="*:h-full">
              {summaryCards.map((card) => (
                <SummaryStatCard key={card.id} card={card} withAge={!decisionCard} />
              ))}
            </Stagger>
          </div>
        </>
      )}

      <PendingStrip cards={pendingCards} />

      {everythingClear && !teaches ? (
        <PrimerosPasosPrompt fallback={<AllClearState />} />
      ) : (
        taskCards.length > 0 && (
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
            <Stagger className={gridItemClass}>
              {[
                ...listed.map((card) => (
                  <HomeTaskCard key={card.id} card={card} highlighted={highlightUrgent && card === urgent} />
                )),
                ...(showsRisk ? [<AttendanceRiskCard key="at-risk" />] : []),
              ]}
            </Stagger>
          </div>
        )
      )}

      {stripCards.length > 0 && <HomeStatusStrip cards={stripCards} />}

      {!everythingClear && !teaches && clear.length > 0 && (
        <div className="flex flex-wrap items-center gap-2 text-size-13 font-semibold text-success-ink">
          <span className="mr-1 text-size-12 font-bold uppercase tracking-wide text-ink-faint">Al día</span>
          <CircleCheck className="size-4" aria-hidden="true" />
          Sin pendientes: {clear.map((card) => card.title).join(' · ')}
        </div>
      )}

      {sidePanels.length > 0 ? (
        <div className={cn('grid grid-cols-1 items-start gap-4', 'lg:grid-cols-2')}>
          <UpcomingEventsCard card={upcoming} />
          {sidePanels}
        </div>
      ) : (
        <UpcomingEventsCard card={upcoming} />
      )}

      {everythingClear && showsRisk && (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
          <AttendanceRiskCard />
        </div>
      )}
    </PageContainer>
  );
}

export function StaffHome() {
  const { roleBase } = useActiveRole();
  const { permissionCodes, isLoading, isError, refetch } = useMyPermissions();
  const modules = useMyModules();

  if (isError) {
    return (
      <PageContainer>
        <LoadErrorState bare error={{}} onRetry={refetch} />
      </PageContainer>
    );
  }
  if (isLoading || modules.isLoading || !permissionCodes) {
    return (
      <PageContainer>
        <div aria-busy="true" className="flex flex-col gap-4">
          <Skeleton className="h-16 w-64" />
          <Skeleton className="h-40 w-full" />
        </div>
      </PageContainer>
    );
  }

  const granted = grantedHomeCards(permissionCodes, modules);
  return (
    <HomeCardCollector grantedIds={granted}>
      {(cards) => <HomeBoard cards={cards} granted={granted} roleBase={roleBase} />}
    </HomeCardCollector>
  );
}
