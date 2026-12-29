import { useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { EmptyState } from '@/components/EmptyState';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { Tabs, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { useMediaQuery } from '@/hooks/useMediaQuery';
import { CloseDefinitionDialog } from './CloseDefinitionDialog';

export function DefinitionsSection({
  title,
  tip,
  searchLabel,
  emptyTitle,
  emptyDescription,
  entries,
  isLoading,
  isError,
  onRetry,
  columns,
  detailPath,
  mobileGroups,
  closing,
  appliesDirectly,
  onCloseDialog,
  onSeeRequests,
}) {
  const navigate = useNavigate();
  const isCardMode = useMediaQuery('(max-width: 767px)');
  const [group, setGroup] = useState('all');
  const [search, setSearch] = useState('');
  const activeGroup = mobileGroups.find((candidate) => candidate.id === group) ?? mobileGroups[0];
  const term = search.trim().toLowerCase();
  const rows = useMemo(() => {
    const grouped = isCardMode ? (entries ?? []).filter(activeGroup.match) : (entries ?? []);
    return term ? grouped.filter((entry) => entry.name.toLowerCase().includes(term)) : grouped;
  }, [entries, isCardMode, activeGroup, term]);
  const isEmpty = !isLoading && !isError && !(entries ?? []).length;

  return (
    <section className="flex flex-col gap-3" aria-label={title}>
      {!isEmpty && (
        <TableToolbar
          search={search}
          onSearchChange={setSearch}
          searchLabel={searchLabel}
          searchPlaceholder={searchLabel}
          searchHint={tip}
        />
      )}
      {isCardMode && !isEmpty && !isLoading && !isError && (
        <Tabs value={activeGroup.id} onValueChange={setGroup}>
          <TabsList variant="line">
            {mobileGroups.map((candidate) => (
              <TabsTrigger key={candidate.id} value={candidate.id}>
                {candidate.label}
              </TabsTrigger>
            ))}
          </TabsList>
        </Tabs>
      )}
      <DataTable
        columns={columns}
        data={rows}
        getRowId={(entry) => String(entry.id)}
        isLoading={isLoading}
        isError={isError}
        onRetry={onRetry}
        errorMessage="No pudimos cargar los datos."
        caption={title}
        onRowClick={(entry) => navigate(detailPath(entry))}
        minWidth={760}
        emptyState={
          <EmptyState
            variant={isEmpty ? 'initial' : 'filtered'}
            title={isEmpty ? emptyTitle : 'Nada coincide con este filtro'}
            description={isEmpty ? emptyDescription : 'Probá con otra opción.'}
          />
        }
      />
      {closing && (
        <CloseDefinitionDialog
          open
          definition={closing}
          appliesDirectly={appliesDirectly}
          onClose={onCloseDialog}
          onClosed={onCloseDialog}
          onSeeRequests={onSeeRequests}
        />
      )}
    </section>
  );
}
