import { ArrowDown, ArrowUp } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';
import { StatusPill } from '@/components/StatusPill';
import { TrendBarChart } from '@/components/charts';
import { DataTable } from '@/components/table/DataTable';
import { formatPercent } from '@/lib/formatNumber';
import { formatMoney, moneyValue } from '@/lib/utils';
import { HISTORY_SERIES, historyRowsOf, meanAbsoluteDeviation } from './historyView';

const TITLE = 'Historial: proyectado contra cobrado';

function DeviationCell({ row }) {
  const { percent, difference } = row.original;
  if (percent === null) return '—';
  const Icon = moneyValue(difference) < 0 ? ArrowDown : ArrowUp;
  return (
    <span className="inline-flex items-center gap-1">
      <Icon aria-hidden="true" className="size-3.5" />
      {formatPercent(Math.abs(percent))}
    </span>
  );
}

function closedMonthsText(count) {
  return count === 1 ? '1 mes cerrado' : `${count} meses cerrados`;
}

function MonthCell({ row }) {
  return (
    <div className="flex flex-col">
      <b>Foto de {row.original.monthLabel}</b>
      <span className="text-xs text-ink-soft">{closedMonthsText(row.original.closedMonths)}</span>
    </div>
  );
}

const COLUMNS = [
  {
    id: 'month',
    header: 'Mes',
    accessorKey: 'monthLabel',
    cell: MonthCell,
    meta: { cardTitle: true },
  },
  { id: 'expected', header: 'Proyectado', cell: ({ row }) => formatMoney(row.original.expected), enableSorting: false, meta: { align: 'right' } },
  { id: 'collected', header: 'Cobrado', cell: ({ row }) => formatMoney(row.original.collected), enableSorting: false, meta: { align: 'right' } },
  { id: 'deviation', header: 'Desvío', cell: DeviationCell, enableSorting: false, meta: { align: 'right' } },
];

export function ForecastHistory({ snapshots, currency, loading, error, onRetry }) {
  const rows = historyRowsOf(snapshots ?? []);
  const mean = meanAbsoluteDeviation(rows);
  const isEmpty = !loading && !error && rows.length === 0;

  return (
    <section className="flex flex-col gap-3" aria-label={TITLE}>
      {isEmpty ? (
        <EmptyState variant="initial" title="Todavía no hay fotos con meses cerrados" description="Guardá la foto del mes: cuando el mes cierre, acá ves cuánto se desvió la proyección." />
      ) : (
        <>
          <TrendBarChart
            title={TITLE}
            subtitle="Una foto por mes, para ver cuánto se desvió cada proyección"
            badge={mean === null ? undefined : <StatusPill tone="neutral">Desvío medio {formatPercent(mean)}</StatusPill>}
            data={rows}
            series={HISTORY_SERIES}
            toggleableLegend
            unit="money"
            currency={currency}
            categoryLabel="Mes"
            ariaLabel="Proyectado contra cobrado por mes"
            loading={loading}
            error={error}
            onRetry={onRetry}
          />
          <DataTable columns={COLUMNS} data={rows} getRowId={(row) => String(row.id)} isLoading={loading} isError={error} onRetry={onRetry} errorMessage="No pudimos cargar el historial." caption={TITLE} />
        </>
      )}
    </section>
  );
}
