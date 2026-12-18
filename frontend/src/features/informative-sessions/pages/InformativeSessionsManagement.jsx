import { useCallback, useMemo, useState } from 'react';
import { Plus, CalendarDays } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { LoadErrorState } from '@/components/LoadErrorState';
import { PageContainer } from '@/components/PageContainer';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { TableToolbar } from '@/components/table/TableToolbar';
import { SessionCancelPrompt } from '@/features/informative-sessions/components/SessionCancelPrompt';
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

function normalizeText(value) {
  return String(value ?? '').normalize('NFD').replace(/\p{Diacritic}/gu, '').toLowerCase();
}

function LoadingState() {
  return (
    <div className="flex flex-col gap-3" aria-busy="true">
      <span className="sr-only">Cargando reuniones</span>
      {[0, 1, 2, 3].map((row) => (
        <Skeleton key={row} className="h-12" />
      ))}
    </div>
  );
}

export function InformativeSessionsManagement() {
  const sessions = useManagedInformativeSessions();
  const { data: programs } = useCatalogPrograms();
  const [tab, setTab] = useState('upcoming');
  const [search, setSearch] = useState('');
  const [dialog, setDialog] = useState(null);
  const programList = useMemo(() => programs ?? [], [programs]);
  const programNames = useMemo(() => new Map(programList.map((program) => [program.id, program.name])), [programList]);
  const searchTerm = search.trim();
  const openSession = useCallback(
    (session) => setDialog(tab === 'upcoming' ? { mode: 'edit', session } : { mode: 'detail', session }),
    [tab],
  );
  const cancelSession = useCallback((session) => setDialog({ mode: 'cancel', session }), []);
  const closeDialog = useCallback(() => setDialog(null), []);

  const forbidden = sessions.isError && sessions.error?.status === 403;
  const counts = { upcoming: sessions.upcoming.length, past: sessions.past.length, cancelled: sessions.cancelled.length };

  const visible = useMemo(() => {
    const items = sessions[tab];
    if (!searchTerm) return items;
    const needle = normalizeText(searchTerm);
    return items.filter((session) => normalizeText(`${session.title} ${programNames.get(session.relatedProgramId) ?? ''}`).includes(needle));
  }, [sessions, tab, searchTerm, programNames]);

  const emptyState = searchTerm ? (
    <EmptyState
      variant="filtered"
      title="Ninguna reunión coincide con la búsqueda"
      description="Probá con otro nombre de reunión o de carrera."
      action={<Button type="button" variant="outline" className="max-md:h-11" onClick={() => setSearch('')}>Limpiar búsqueda</Button>}
    />
  ) : (
    <EmptyState icon={CalendarDays} {...EMPTY_COPY[tab]} />
  );

  function renderBody() {
    if (sessions.isLoading) return <LoadingState />;
    if (sessions.isError) {
      return <LoadErrorState error={sessions.error} onRetry={sessions.refetch} resource="las reuniones" distinguishForbidden />;
    }
    return (
      <SessionsList
        key={tab}
        sessions={visible}
        programNames={programNames}
        caption={TABS.find((candidate) => candidate.value === tab).caption}
        showFullPill={tab === 'upcoming'}
        descending={tab === 'past'}
        onOpen={openSession}
        onCancel={tab === 'upcoming' ? cancelSession : undefined}
        emptyState={emptyState}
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
      {!forbidden && (
        <KpiSegmentedGroup label="Estado de las reuniones" className="max-sm:grid-cols-3 max-sm:[&>button:last-of-type:nth-of-type(odd)]:col-span-1">
          {TABS.map(({ value, label }) => (
            <KpiFilterChip
              key={value}
              variant="segmented"
              label={label}
              count={sessions.isLoading || sessions.isError ? '–' : counts[value]}
              pressed={tab === value}
              onClick={() => setTab(value)}
            />
          ))}
        </KpiSegmentedGroup>
      )}

      <div className="flex flex-col gap-3" aria-live="polite">
        {!forbidden && (
          <TableToolbar
            search={search}
            onSearchChange={setSearch}
            searchLabel="Buscar reuniones"
            searchPlaceholder="Buscar por reunión o carrera"
          />
        )}
        {renderBody()}
      </div>

      {dialog?.mode === 'create' && <SessionFormDialog session={null} programs={programList} onClose={closeDialog} />}
      {dialog?.mode === 'edit' && <SessionFormDialog session={dialog.session} programs={programList} onClose={closeDialog} />}
      {dialog?.mode === 'cancel' && <SessionCancelPrompt session={dialog.session} onClose={closeDialog} />}
      {dialog?.mode === 'detail' && (
        <SessionDetailDialog session={dialog.session} programName={programNames.get(dialog.session.relatedProgramId)} onClose={closeDialog} />
      )}
    </PageContainer>
  );
}
