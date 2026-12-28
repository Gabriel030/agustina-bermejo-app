import { useEffect, useMemo, useState } from 'react';
import { Info, Lock, Sparkles } from 'lucide-react';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { PageContainer } from '@/components/PageContainer';
import { Paginador } from '@/components/Paginador';
import { Button } from '@/components/ui/button';
import { useActiveRole } from '@/hooks/useActiveRole';
import { useHelpTasks } from '@/features/help/hooks/useHelpTasks';
import { HELP_ROLE_LABELS } from '@/features/help/lib/helpTasks';
import { canSeeReleaseNotes } from '@/features/release-notes/lib/releaseNotesAccess';
import { ReleaseNotesLoading } from '@/features/release-notes/components/ReleaseNotesLoading';
import { ReleaseSection } from '@/features/release-notes/components/ReleaseSection';
import { useReleaseNotes } from '@/features/release-notes/hooks/useReleaseNotes';
import {
  RELEASES_PAGE_SIZE,
  countNotesByType,
  filterReleasesByType,
  pageOfReleases,
} from '@/features/release-notes/lib/releaseNotesView';

const FILTERS = [
  { id: 'all', label: 'Todas' },
  { id: 'new', label: 'Nuevo' },
  { id: 'fix', label: 'Arreglado' },
];

function useNewReleaseNumbers({ isLoaded, unseen }) {
  const [numbers, setNumbers] = useState(null);
  if (isLoaded && numbers === null) setNumbers(new Set(unseen.map((entry) => entry.release)));
  return numbers ?? new Set();
}

function useMarkLatestSeen({ isLoaded, hasUnseen, latestVisibleRelease, markSeen }) {
  useEffect(() => {
    if (isLoaded && hasUnseen && latestVisibleRelease != null) markSeen(latestVisibleRelease);
  }, [isLoaded, hasUnseen, latestVisibleRelease, markSeen]);
}

function ReleaseNotesBody({ visible, newReleaseNumbers, publishedManualIds }) {
  const [filter, setFilter] = useState('all');
  const [page, setPage] = useState(1);
  const counts = useMemo(() => countNotesByType(visible), [visible]);
  const filtered = useMemo(() => filterReleasesByType(visible, filter), [visible, filter]);
  const current = pageOfReleases(filtered, page);

  const chooseFilter = (next) => {
    setFilter(next);
    setPage(1);
  };

  if (visible.length === 0) {
    return (
      <Card>
        <EmptyState icon={Sparkles} title="Todavía no hay novedades" description="Cuando el sistema se actualice, vas a ver acá qué cambió." />
      </Card>
    );
  }

  return (
    <>
      <KpiSegmentedGroup label="Tipo de novedad">
        {FILTERS.map(({ id, label }) => (
          <KpiFilterChip key={id} variant="segmented" label={label} count={counts[id]} pressed={filter === id} onClick={() => chooseFilter(id)} />
        ))}
      </KpiSegmentedGroup>
      {current.items.length === 0 ? (
        <Card>
          <EmptyState
            variant="filtered"
            title="No hay novedades de este tipo"
            description="Probá con otro filtro."
            action={
              <Button type="button" variant="outline" className="min-h-11 md:min-h-0" onClick={() => chooseFilter('all')}>
                Limpiar filtro
              </Button>
            }
          />
        </Card>
      ) : (
        current.items.map((entry) => (
          <ReleaseSection key={entry.release} entry={entry} isNew={newReleaseNumbers.has(entry.release)} publishedManualIds={publishedManualIds} />
        ))
      )}
      <Paginador page={current.page} totalPages={current.totalPages} onChange={setPage} total={current.total} pageSize={RELEASES_PAGE_SIZE} rangeNoun="versiones" alwaysShowRange />
    </>
  );
}

export function ReleaseNotesPage() {
  const { roleBase } = useActiveRole();
  const allowed = canSeeReleaseNotes(roleBase);
  const notes = useReleaseNotes({ enabled: allowed });
  const { data: helpTasks } = useHelpTasks();
  const publishedManualIds = useMemo(() => new Set((helpTasks ?? []).map((task) => task.id)), [helpTasks]);
  const newReleaseNumbers = useNewReleaseNumbers(notes);
  useMarkLatestSeen({ ...notes, isLoaded: notes.isLoaded && allowed });

  if (!allowed) {
    return (
      <PageContainer title="Novedades">
        <EmptyState icon={Lock} title="Las novedades son para el personal del instituto" />
      </PageContainer>
    );
  }

  return (
    <PageContainer title="Novedades" description="Lo que cambió en el sistema, versión por versión.">
      <Notice icon={Info}>Ves solo las novedades que aplican a tu rol ({HELP_ROLE_LABELS[roleBase] ?? roleBase}).</Notice>
      {notes.isError ? (
        <LoadErrorState resource="las novedades" onRetry={notes.retry} />
      ) : !notes.isLoaded ? (
        <ReleaseNotesLoading />
      ) : (
        <ReleaseNotesBody visible={notes.visible} newReleaseNumbers={newReleaseNumbers} publishedManualIds={publishedManualIds} />
      )}
    </PageContainer>
  );
}
