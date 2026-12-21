import { useCallback, useMemo, useState } from 'react';
import { toast } from '@/components/ui/toast-store';
import { describeError } from '@/api/describeError';
import { Megaphone, Plus } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { PageContainer } from '@/components/PageContainer';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { TableToolbar } from '@/components/table/TableToolbar';
import { NewsItemSheet } from '@/features/news/components/NewsItemSheet';
import { NewsItemsTable } from '@/features/news/components/NewsItemsTable';
import { useNewsItems, useReorderNewsItems } from '@/features/news/hooks/useNewsItems';
import { PUBLISHED_LIMIT, STATUS_FILTERS, countsOf, filterByStatus, matchesSearch, movedIds } from '@/features/news/lib/newsItems';

const EMPTY_COPY = {
  ALL: { title: 'Todavía no hay novedades', description: 'Creá la primera: aparece en el carrusel del Inicio del alumnado cuando la publiques.' },
  PUBLISHED: { title: 'No hay novedades publicadas', description: 'Publicá un borrador para que el alumnado la vea en su Inicio.' },
  SCHEDULED: { title: 'No hay novedades programadas', description: 'Las que tienen una fecha «desde» futura aparecen acá hasta que empiezan.' },
  EXPIRED: { title: 'No hay novedades vencidas', description: 'Las que superan su fecha «hasta» aparecen acá; podés editarlas para volver a mostrarlas.' },
  DRAFT: { title: 'No hay borradores', description: 'Las novedades que retirás vuelven acá como borrador.' },
};

function LoadingState() {
  return (
    <div className="flex flex-col gap-3" aria-busy="true">
      <span className="sr-only">Cargando novedades</span>
      {[0, 1, 2, 3].map((row) => (
        <Skeleton key={row} className="h-12" />
      ))}
    </div>
  );
}

export function NewsManagement() {
  const news = useNewsItems();
  const reorder = useReorderNewsItems();
  const [status, setStatus] = useState('ALL');
  const [search, setSearch] = useState('');
  const [sheet, setSheet] = useState({ mode: null, item: null });
  const closeSheet = useCallback(() => setSheet({ mode: null, item: null }), []);
  const openItem = useCallback((item) => setSheet({ mode: 'edit', item }), []);

  const items = useMemo(() => news.data ?? [], [news.data]);
  const counts = countsOf(items);
  const searching = search.trim() !== '';
  const visible = useMemo(() => filterByStatus(items, status).filter((item) => matchesSearch(item, search)), [items, status, search]);
  const canReorder = status === 'ALL' && !searching && !reorder.isPending;
  const moveItem = useCallback(
    (item, delta) => {
      const ids = movedIds(items, item.id, delta);
      if (!ids) return;
      reorder.mutate(ids, {
        onSuccess: () => toast.success('Orden guardado: el Inicio lo respeta.'),
        onError: (error) => toast.error(describeError(error).message),
      });
    },
    [items, reorder],
  );
  const forbidden = news.isError && news.error?.status === 403;
  const loaded = !news.isPending && !news.isError;

  const emptyState = searching ? (
    <EmptyState
      variant="filtered"
      title="Ninguna novedad coincide con la búsqueda"
      description="Probá con otras palabras del título o del texto."
      action={
        <Button type="button" variant="outline" className="max-md:h-11" onClick={() => setSearch('')}>
          Limpiar búsqueda
        </Button>
      }
    />
  ) : (
    <EmptyState
      icon={Megaphone}
      {...EMPTY_COPY[status]}
      action={
        status === 'ALL' && (
          <Button type="button" variant="primary" onClick={() => setSheet({ mode: 'create', item: null })}>
            Crear novedad
          </Button>
        )
      }
    />
  );

  function renderBody() {
    if (news.isPending) return <LoadingState />;
    if (news.isError) return <LoadErrorState error={news.error} onRetry={news.refetch} resource="las novedades" distinguishForbidden />;
    return <NewsItemsTable key={status} items={visible} emptyState={emptyState} onOpen={openItem} onMove={moveItem} canReorder={canReorder} />;
  }

  return (
    <PageContainer
      title="Novedades"
      description="Lo que el alumnado ve en el carrusel de su Inicio. Puede haber hasta 5 publicadas a la vez."
      action={
        forbidden ? null : (
          <Button type="button" variant="primary" className="max-md:w-full" onClick={() => setSheet({ mode: 'create', item: null })}>
            <Plus aria-hidden="true" />
            Nueva novedad
          </Button>
        )
      }
    >
      {loaded && counts.OCCUPIED >= PUBLISHED_LIMIT && (
        <Notice tone="warning">Ya hay {PUBLISHED_LIMIT} novedades publicadas. Retirá una para poder publicar otra.</Notice>
      )}
      {!forbidden && (
        <KpiSegmentedGroup label="Estado de las novedades" className="max-sm:grid-cols-3">
          {STATUS_FILTERS.map(({ value, label }) => (
            <KpiFilterChip
              key={value}
              variant="segmented"
              label={label}
              count={loaded ? counts[value] : '–'}
              pressed={status === value}
              onClick={() => setStatus(value)}
            />
          ))}
        </KpiSegmentedGroup>
      )}
      {loaded && (
        <p className="m-0 flex items-center gap-2 text-size-13 text-ink-soft" data-testid="news-visible-cap">
          <span aria-hidden="true" className="inline-flex gap-1">
            {Array.from({ length: PUBLISHED_LIMIT }, (_, index) => (
              <i key={index} className={`h-1.5 w-3.5 rounded-full ${index < counts.PUBLISHED ? 'bg-primary' : 'bg-border'}`} />
            ))}
          </span>
          Visibles en el Inicio: <b className="text-ink">{counts.PUBLISHED} de {PUBLISHED_LIMIT}</b>
        </p>
      )}
      <div className="flex flex-col gap-3" aria-live="polite">
        {!forbidden && (
          <TableToolbar search={search} onSearchChange={setSearch} searchLabel="Buscar novedades" searchPlaceholder="Buscar por título o texto" />
        )}
        {renderBody()}
      </div>
      <NewsItemSheet mode={sheet.mode} item={sheet.item} onClose={closeSheet} />
    </PageContainer>
  );
}
