import { useEffect, useMemo, useState } from 'react';
import { Info, Lock, Sparkles } from 'lucide-react';
import { Buscador } from '@/components/Buscador';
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
import { RoleName } from '@/components/RoleName';
import { HELP_ROLE_LABELS } from '@/features/help/lib/helpTasks';
import { canSeeReleaseNotes } from '@/features/release-notes/lib/releaseNotesAccess';
import { ReleaseNotesLoading } from '@/features/release-notes/components/ReleaseNotesLoading';
import { ReleaseSection } from '@/features/release-notes/components/ReleaseSection';
import { useReleaseNotes } from '@/features/release-notes/hooks/useReleaseNotes';
import {
  RELEASES_PAGE_SIZE,
  countNotesByType,
  filterReleasesByQuery,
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

function useOpenReleases({ visible, newReleaseNumbers, query }) {
  const [browsing, setBrowsing] = useState({});
  const [searching, setSearching] = useState({});
  const isSearching = query !== '';

  const isOpenByDefault = (release) => {
    if (isSearching) return true;
    return newReleaseNumbers.size > 0 ? newReleaseNumbers.has(release) : release === visible[0].release;
  };
  const isOpen = (release) => (isSearching ? searching : browsing)[release] ?? isOpenByDefault(release);
  const toggle = (release) => {
    const setOverrides = isSearching ? setSearching : setBrowsing;
    const next = !isOpen(release);
    setOverrides((overrides) => ({ ...overrides, [release]: next }));
  };
  const resetSearching = () => setSearching({});

  return { isOpen, toggle, resetSearching };
}

function searchSummary(releases) {
  if (releases.length === 0) return 'Sin resultados';
  const matches = releases.reduce((sum, entry) => sum + entry.notes.length, 0);
  return `${matches} ${matches === 1 ? 'coincidencia' : 'coincidencias'} en ${releases.length} ${releases.length === 1 ? 'versión' : 'versiones'}`;
}

function NoMatches({ search, filter, onClearSearch, onClearFilter }) {
  const both = search !== '' && filter !== 'all';
  const clear = () => {
    onClearSearch();
    onClearFilter();
  };
  let description = 'Probá con otro filtro.';
  let label = 'Limpiar filtro';
  if (search) {
    description = both ? 'Probá con otra palabra o quitá el filtro de tipo.' : 'Probá con otra palabra.';
    label = both ? 'Limpiar filtros' : 'Limpiar búsqueda';
  }
  return (
    <Card>
      <EmptyState
        variant="filtered"
        className="wrap-anywhere"
        title={search ? `No encontramos novedades con «${search}»` : 'No hay novedades de este tipo'}
        description={description}
        action={
          <Button type="button" variant="outline" className="min-h-11 md:min-h-0" onClick={clear}>
            {label}
          </Button>
        }
      />
    </Card>
  );
}

function ReleaseNotesBody({ visible, newReleaseNumbers, publishedManualIds }) {
  const [filter, setFilter] = useState('all');
  const [query, setQuery] = useState('');
  const [page, setPage] = useState(1);
  const search = query.trim();
  const counts = useMemo(() => countNotesByType(visible), [visible]);
  const filtered = useMemo(() => filterReleasesByType(filterReleasesByQuery(visible, search), filter), [visible, search, filter]);
  const current = pageOfReleases(filtered, page);
  const releases = search ? filtered : current.items;
  const { isOpen, toggle, resetSearching } = useOpenReleases({ visible, newReleaseNumbers, query: search });

  const chooseFilter = (next) => {
    setFilter(next);
    setPage(1);
  };
  const changeQuery = (next) => {
    setQuery(next);
    setPage(1);
    resetSearching();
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
      <Buscador value={query} onChange={changeQuery} placeholder="Buscar en las novedades…" ariaLabel="Buscar en las novedades" />
      <p role="status" className="text-size-12-5 text-ink-faint tabular-nums empty:sr-only">
        {search ? searchSummary(filtered) : ''}
      </p>
      {releases.length === 0 ? (
        <NoMatches search={search} filter={filter} onClearSearch={() => changeQuery('')} onClearFilter={() => chooseFilter('all')} />
      ) : (
        releases.map((entry) => (
          <ReleaseSection
            key={entry.release}
            entry={entry}
            isNew={newReleaseNumbers.has(entry.release)}
            open={isOpen(entry.release)}
            onToggle={() => toggle(entry.release)}
            query={search}
            publishedManualIds={publishedManualIds}
          />
        ))
      )}
      {!search && (
        <Paginador page={current.page} totalPages={current.totalPages} onChange={setPage} total={current.total} pageSize={RELEASES_PAGE_SIZE} rangeNoun="versiones" alwaysShowRange />
      )}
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
      <Notice icon={Info}>Ves solo las novedades que aplican a tu rol ({HELP_ROLE_LABELS[roleBase] ?? <RoleName code={roleBase.toUpperCase()} />}).</Notice>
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
