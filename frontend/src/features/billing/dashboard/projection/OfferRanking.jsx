import { useMemo, useState } from 'react';
import { EmptyState } from '@/components/EmptyState';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { InfoTip } from '@/components/InfoTip';
import { formatPercent } from '@/lib/formatNumber';
import { cn, formatMoney, moneyValue } from '@/lib/utils';
import { changeOf } from './forecastView';
import { Link } from 'react-router-dom';
import { useCan } from '@/hooks/useCan';
import { useActiveRole } from '@/hooks/useActiveRole';

const TITLE = 'Qué más aporta';

const OFFER_TYPES = [
  { value: 'PROGRAM', label: 'Carreras', searchLabel: 'Buscar carrera' },
  { value: 'COURSE', label: 'Cursos', searchLabel: 'Buscar curso' },
];

const CHANGE_TIP = 'Compara lo proyectado con lo cobrado en los 12 meses anteriores, en pesos corrientes.';

function Change({ changePercent }) {
  const change = changeOf(changePercent);
  if (!change) return <span className="text-ink-faint">—</span>;
  return (
    <span className={cn('font-bold', change.rising ? 'text-success-ink' : 'text-danger')}>
      {change.rising ? '▲' : '▼'} {change.text}
    </span>
  );
}

function buildColumns(offerPath) {
  return [
  {
    id: 'name',
    header: 'Oferta',
    accessorKey: 'name',
    meta: { cardTitle: true },
    cell: ({ row }) => {
      const path = offerPath(row.original);
      if (!path) return row.original.name;
      return (
        <Link to={path} className="font-semibold text-primary hover:underline">
          {row.original.name}
        </Link>
      );
    },
  },
  {
    id: 'activeStudents',
    header: 'Activos',
    accessorKey: 'activeStudents',
    meta: { align: 'right' },
  },
  {
    id: 'enrollmentFeePaid',
    header: 'Matrícula paga',
    accessorKey: 'enrollmentFeePaidStudents',
    meta: { align: 'right' },
  },
  {
    id: 'projected',
    header: 'Proyectado 12 m',
    accessorFn: (offer) => moneyValue(offer.projected),
    cell: ({ row }) => formatMoney(row.original.projected),
    meta: { align: 'right' },
  },
  {
    id: 'share',
    header: '% del total',
    accessorFn: (offer) => offer.sharePercent,
    cell: ({ row }) => formatPercent(row.original.sharePercent),
    meta: { align: 'right' },
  },
    {
      id: 'change',
      header: () => (
        <span className="inline-flex items-center gap-1 uppercase">
          Vs. 12 meses anteriores
          <InfoTip label="Qué compara">{CHANGE_TIP}</InfoTip>
        </span>
      ),
      accessorFn: (offer) => offer.changeVsPreviousPercent,
      cell: ({ row }) => <Change changePercent={row.original.changeVsPreviousPercent} />,
      enableSorting: false,
      meta: { align: 'right', cardLabel: 'Vs. 12 meses anteriores' },
    },
  ];
}

  const INITIAL_SORTING = [{ id: 'projected', desc: true }];

  function offerKey(offer) {
    return `${offer.offerType}-${offer.offerId}`;
  }

  function countOf(offers, type) {
    return offers.filter((offer) => offer.offerType === type).length;
  }

  export function OfferRanking({ offers, loading, error, onRetry, onSelect }) {
    const [type, setType] = useState('PROGRAM');
    const [search, setSearch] = useState('');
    const { roleBase: role } = useActiveRole();
    const canOpenPrograms = useCan('academicstructure.manage_programs') && (role === 'director' || role === 'administrativo');
    const canOpenCourses = useCan('academicstructure.manage_courses') && role === 'administrativo';
    const columns = useMemo(
      () =>
        buildColumns((offer) => {
          if (offer.offerType === 'PROGRAM') return canOpenPrograms ? `/gestion-academica/carreras/${offer.offerId}` : null;
          return canOpenCourses ? `/gestion-academica/cursos/${offer.offerId}` : null;
        }),
      [canOpenPrograms, canOpenCourses],
    );
    const activeType = OFFER_TYPES.find((candidate) => candidate.value === type);
    const term = search.trim().toLowerCase();
    const rows = useMemo(() => {
      const ofType = offers.filter((offer) => offer.offerType === type);
      return term ? ofType.filter((offer) => offer.name.toLowerCase().includes(term)) : ofType;
    }, [offers, type, term]);
    const isEmpty = !loading && !error && offers.length === 0;

    return (
      <section className="flex flex-col gap-3" aria-labelledby="offer-ranking-title">
        <h2 id="offer-ranking-title" className="font-heading text-size-14-5 font-semibold text-ink">
          {TITLE}
        </h2>
        {!isEmpty && (
          <>
            <KpiSegmentedGroup label="Tipo de oferta">
              {OFFER_TYPES.map((option) => (
                <KpiFilterChip
                  key={option.value}
                  variant="segmented"
                  label={option.label}
                  count={countOf(offers, option.value)}
                  pressed={type === option.value}
                  onClick={() => setType(option.value)}
                />
              ))}
            </KpiSegmentedGroup>
            <TableToolbar search={search} onSearchChange={setSearch} searchLabel={activeType.searchLabel} searchPlaceholder={activeType.searchLabel} />
          </>
        )}
        <DataTable
          columns={columns}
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
              title={isEmpty ? 'Todavía no hay ofertas con datos' : 'Sin resultados'}
              description={isEmpty ? 'Cuando haya alumnos activos con plan de cuotas, el ranking aparece acá.' : 'Probá con otro nombre.'}
            />
          }
        />
        {!isEmpty && <p className="text-xs text-ink-soft">Tocá una fila para ver su proyección mensual en el gráfico de arriba.</p>}
      </section>
    );
  }
