import { useMemo, useState } from 'react';
import { EmptyState } from '@/components/EmptyState';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { formatPercent } from '@/lib/formatNumber';
import { formatMoney, moneyValue } from '@/lib/utils';
import { OFFER_TYPE_LABELS } from './forecastView';

const TITLE = 'Qué más aporta';
const SEARCH_LABEL = 'Buscar carrera o curso';

const COLUMNS = [
  { id: 'name', header: 'Oferta', accessorKey: 'name', meta: { cardTitle: true } },
  {
    id: 'type',
    header: 'Tipo',
    accessorFn: (offer) => OFFER_TYPE_LABELS[offer.offerType],
    meta: { filterable: true, filterTitle: 'Tipo', filterOptions: Object.values(OFFER_TYPE_LABELS).map((label) => ({ value: label, label })) },
  },
  {
    id: 'projected',
    header: 'Proyectado',
    accessorFn: (offer) => moneyValue(offer.projected),
    cell: ({ row }) => formatMoney(row.original.projected),
    meta: { align: 'right' },
  },
  {
    id: 'share',
    header: 'Participación',
    accessorFn: (offer) => offer.sharePercent,
    cell: ({ row }) => formatPercent(row.original.sharePercent),
    meta: { align: 'right' },
  },
];

const INITIAL_SORTING = [{ id: 'projected', desc: true }];

function offerKey(offer) {
  return `${offer.offerType}-${offer.offerId}`;
}

export function OfferRanking({ offers, loading, error, onRetry, onSelect }) {
  const [search, setSearch] = useState('');
  const term = search.trim().toLowerCase();
  const rows = useMemo(() => (term ? offers.filter((offer) => offer.name.toLowerCase().includes(term)) : offers), [offers, term]);
  const isEmpty = !loading && !error && offers.length === 0;

  return (
    <section className="flex flex-col gap-3" aria-labelledby="offer-ranking-title">
      <h2 id="offer-ranking-title" className="font-heading text-size-14-5 font-semibold text-ink">
        {TITLE}
      </h2>
      {!isEmpty && <TableToolbar search={search} onSearchChange={setSearch} searchLabel={SEARCH_LABEL} searchPlaceholder={SEARCH_LABEL} />}
      <DataTable
        columns={COLUMNS}
        data={rows}
        getRowId={offerKey}
        isLoading={loading}
        isError={error}
        onRetry={onRetry}
        errorMessage="No pudimos cargar el ranking."
        caption={TITLE}
        initialSorting={INITIAL_SORTING}
        onRowClick={onSelect}
        emptyState={
          <EmptyState
            variant={isEmpty ? 'initial' : 'filtered'}
            title={isEmpty ? 'No hay ingresos proyectados por oferta' : 'Nada coincide con la búsqueda'}
            description={isEmpty ? 'Ninguna carrera ni curso tiene cuotas por emitir en este alcance.' : 'Probá con otro nombre.'}
          />
        }
      />
    </section>
  );
}
