import { useCallback, useMemo, useState } from 'react';
import { Plus } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';
import { GlassCard } from '@/components/GlassCard';
import { LoadErrorState } from '@/components/LoadErrorState';
import { PageContainer } from '@/components/PageContainer';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { SessionDetailDialog } from '@/features/informative-sessions/components/SessionDetailDialog';
import { SessionFormDialog } from '@/features/informative-sessions/components/SessionFormDialog';
import { SessionsList } from '@/features/informative-sessions/components/SessionsList';
import { useManagedInformativeSessions } from '@/features/informative-sessions/hooks/useManagedInformativeSessions';
import { useCatalogPrograms } from '@/hooks/useCatalogo';

const TABS = [
  { value: 'upcoming', label: 'Próximas', caption: 'Reuniones próximas' },
  { value: 'past', label: 'Realizadas', caption: 'Reuniones realizadas' },
  { value: 'cancelled', label: 'Canceladas', caption: 'Reuniones canceladas' },
];

const EMPTY_COPY = {
  upcoming: { title: 'No hay reuniones próximas', description: 'Cuando programes una, el alumnado la ve en «Reuniones informativas».' },
  past: { title: 'Todavía no hay reuniones realizadas', description: 'Acá quedan las que ya pasaron.' },
  cancelled: { title: 'No hay reuniones canceladas', description: 'Las que canceles quedan registradas acá.' },
};

function LoadingState() {
  return (
    <GlassCard className="flex flex-col gap-3 p-4" aria-busy="true">
      <span className="sr-only">Cargando reuniones</span>
      {[0, 1, 2, 3].map((row) => (
        <Skeleton key={row} className="h-12" />
      ))}
    </GlassCard>
  );
}

export function InformativeSessionsManagement() {
  const sessions = useManagedInformativeSessions();
  const { data: programs } = useCatalogPrograms();
  const [tab, setTab] = useState('upcoming');
  const [dialog, setDialog] = useState(null);
  const programList = useMemo(() => programs ?? [], [programs]);
  const programNames = useMemo(() => new Map(programList.map((program) => [program.id, program.name])), [programList]);
  const openSession = useCallback(
    (session) => setDialog(tab === 'upcoming' ? { mode: 'edit', session } : { mode: 'detail', session }),
    [tab],
  );
  const closeDialog = useCallback(() => setDialog(null), []);
  const forbidden = sessions.isError && sessions.error?.status === 403;

  function renderBody(value) {
    if (sessions.isLoading) return <LoadingState />;
    if (sessions.isError) {
      return <LoadErrorState error={sessions.error} onRetry={sessions.refetch} resource="las reuniones" distinguishForbidden />;
    }
    const items = sessions[value];
    if (items.length === 0) {
      return (
        <GlassCard className="flex flex-1 flex-col p-12">
          <EmptyState
            icon="🗓️"
            {...EMPTY_COPY[value]}
            action={
              value === 'upcoming' ? (
                <Button variant="primary" onClick={() => setDialog({ mode: 'create' })}>
                  Nueva reunión
                </Button>
              ) : undefined
            }
          />
        </GlassCard>
      );
    }
    return (
      <SessionsList
        sessions={items}
        programNames={programNames}
        caption={TABS.find((candidate) => candidate.value === value).caption}
        showFullPill={value === 'upcoming'}
        descending={value === 'past'}
        onOpen={openSession}
      />
    );
  }

  return (
    <PageContainer
      title="Reuniones informativas"
      description="Programá las reuniones que el alumnado ve en «Reuniones informativas»."
      action={
        forbidden ? null : (
          <Button variant="primary" className="max-md:w-full" onClick={() => setDialog({ mode: 'create' })}>
            <Plus aria-hidden="true" />
            Nueva reunión
          </Button>
        )
      }
    >
      <Tabs value={tab} onValueChange={setTab} className="gap-4">
        <TabsList variant="line" aria-label="Estado de las reuniones">
          {TABS.map(({ value, label }) => (
            <TabsTrigger key={value} value={value}>
              {label}
            </TabsTrigger>
          ))}
        </TabsList>
        {TABS.map(({ value }) => (
          <TabsContent key={value} value={value} aria-live="polite">
            {renderBody(value)}
          </TabsContent>
        ))}
      </Tabs>
      {dialog?.mode === 'create' && <SessionFormDialog session={null} programs={programList} onClose={closeDialog} />}
      {dialog?.mode === 'edit' && <SessionFormDialog session={dialog.session} programs={programList} onClose={closeDialog} />}
      {dialog?.mode === 'detail' && (
        <SessionDetailDialog session={dialog.session} programName={programNames.get(dialog.session.relatedProgramId)} onClose={closeDialog} />
      )}
    </PageContainer>
  );
}
