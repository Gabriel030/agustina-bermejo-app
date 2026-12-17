import { PageContainer } from '@/components/PageContainer';
import { PageTitle } from '@/components/PageTitle';
import { Stagger } from '@/components/Stagger';
import { LoadErrorState } from '@/components/LoadErrorState';
import { useAuth } from '@/context/AuthContext';
import { HomeTaskCard } from '@/features/workspace/components/HomeTaskCard';
import { InstituteStatusCard } from '@/features/workspace/components/InstituteStatusCard';
import { UpcomingEventsCard } from '@/features/workspace/components/UpcomingEventsCard';
import { useDirectorSummaryCards } from '@/features/workspace/hooks/useDirectorSummaryCards';
import { useInstituteStatusRows } from '@/features/workspace/hooks/useInstituteStatusRows';
import { useUpcomingEvents } from '@/features/workspace/hooks/useUpcomingEvents';

export function DirectorHome() {
  const { usuario } = useAuth();
  const firstName = usuario?.nombre ?? '';
  const cards = useDirectorSummaryCards();
  const statusRows = useInstituteStatusRows();
  const upcoming = useUpcomingEvents('director');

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
      </div>

      <h2 className="sr-only">Resumen del instituto</h2>
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <Stagger className="*:h-full">
          {cards.map((card) => (
            <HomeTaskCard key={card.id} card={card} />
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
