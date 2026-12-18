import { ClipboardCheck, CircleX, TrendingUp, Wallet } from 'lucide-react';
import { PageContainer } from '@/components/PageContainer';
import { PageTitle } from '@/components/PageTitle';
import { Stagger } from '@/components/Stagger';
import { StatCard } from '@/components/StatCard';
import { LoadErrorState } from '@/components/LoadErrorState';
import { cn } from '@/lib/utils';
import { useAuth } from '@/context/AuthContext';
import { HomeTaskCard } from '@/features/workspace/components/HomeTaskCard';
import { InstituteStatusCard } from '@/features/workspace/components/InstituteStatusCard';
import { UpcomingEventsCard } from '@/features/workspace/components/UpcomingEventsCard';
import { useDirectorSummaryCards } from '@/features/workspace/hooks/useDirectorSummaryCards';
import { useInstituteStatusRows } from '@/features/workspace/hooks/useInstituteStatusRows';
import { useUpcomingEvents } from '@/features/workspace/hooks/useUpcomingEvents';

const ICONS = { inbox: ClipboardCheck, wallet: Wallet, alert: CircleX, receipt: TrendingUp };

const COUNT_TONE = { warning: 'text-warning-ink', danger: 'text-danger-ink' };

function pendingSentence(card) {
  if (card?.state !== 'ready') return null;
  if (card.count === 0) return 'No tenés trámites esperando tu decisión.';
  return `Tenés ${card.count} ${card.count === 1 ? 'trámite esperando' : 'trámites esperando'} tu decisión.`;
}

function SummaryCard({ card }) {
  if (card.state !== 'ready') return <HomeTaskCard card={card} />;
  return (
    <StatCard label={card.title} icon={ICONS[card.icon]} to={card.to} hint={card.support}>
      <span className={cn('font-heading text-size-greeting font-semibold leading-tight', card.count > 0 && COUNT_TONE[card.tone])}>{card.display ?? card.count}</span>
    </StatCard>
  );
}

export function DirectorHome() {
  const { usuario } = useAuth();
  const firstName = usuario?.nombre ?? '';
  const cards = useDirectorSummaryCards();
  const statusRows = useInstituteStatusRows();
  const upcoming = useUpcomingEvents('director');
  const sentence = pendingSentence(cards[0]);

  if (cards.every((card) => card.forbidden)) {
    return (
      <PageContainer>
        <LoadErrorState bare distinguishForbidden error={{ status: 403 }} />
      </PageContainer>
    );
  }

  return (
    <PageContainer>
      <div className="flex min-w-0 flex-col gap-1.5">
        <span className="text-size-13 font-semibold text-ink-faint">Director</span>
        <PageTitle className="text-size-greeting font-semibold leading-tight max-sm:text-size-page-title">{firstName ? `Hola, ${firstName}` : 'Hola'}</PageTitle>
        {sentence && <p className="text-size-14 text-ink-soft sm:text-size-16">{sentence}</p>}
      </div>

      <h2 className="sr-only">Resumen del instituto</h2>
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <Stagger className="*:h-full">
          {cards.map((card) => (
            <SummaryCard key={card.id} card={card} />
          ))}
        </Stagger>
      </div>

      <div className="grid grid-cols-1 items-start gap-4 lg:grid-cols-2">
        <UpcomingEventsCard card={upcoming} />
        <InstituteStatusCard rows={statusRows} />
      </div>
    </PageContainer>
  );
}
