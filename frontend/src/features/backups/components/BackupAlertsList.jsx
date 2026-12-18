import { useState } from 'react';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { EmptyState } from '@/components/EmptyState';
import { StatusPill } from '@/components/StatusPill';
import { backupAlertLabel } from '@/features/backups/lib/backupLabels';
import { ALERT_LEVEL_PILLS, formatBackupMoment, pillFor, restoreTestReminder } from '@/features/backups/lib/backupFormat';

const TODAY_SORT_KEY = '9999';
const levelLabel = (level) => pillFor(ALERT_LEVEL_PILLS, level).label;

const COLUMNS = [
  {
    id: 'at',
    header: 'Fecha',
    accessorFn: (row) => row.at ?? TODAY_SORT_KEY,
    cell: ({ row }) =>
      row.original.at ? (
        <time dateTime={row.original.at} className="tabular-nums text-ink-soft">
          {formatBackupMoment(row.original.at)}
        </time>
      ) : (
        <span className="text-ink-soft">Hoy</span>
      ),
  },
  {
    id: 'level',
    header: 'Alerta',
    accessorFn: (row) => row.level,
    cell: ({ row }) => {
      const pill = pillFor(ALERT_LEVEL_PILLS, row.original.level);
      return <StatusPill tone={pill.tone}>{pill.label}</StatusPill>;
    },
    meta: { cardTitle: true, filterable: true, filterTitle: 'alerta', filterLabel: levelLabel },
  },
  {
    id: 'detail',
    header: 'Detalle',
    accessorFn: (row) => row.detail,
    cell: ({ row }) => <span className="whitespace-normal">{row.original.detail}</span>,
    meta: { cardBlock: true },
  },
];

function buildRows(alerts, reminder) {
  const rows = alerts.map((alert, index) => ({
    id: `${alert.at}-${alert.code}-${index}`,
    at: alert.at,
    level: alert.level,
    detail: backupAlertLabel(alert.code),
  }));
  return reminder ? [{ id: 'restore-test-reminder', at: null, level: 'WARNING', detail: reminder }, ...rows] : rows;
}

export function BackupAlertsList({ alerts, restoreTest }) {
  const [search, setSearch] = useState('');
  const rows = buildRows(alerts, restoreTestReminder(restoreTest));
  const query = search.trim().toLowerCase();
  const visibleRows = query
    ? rows.filter((row) => `${row.detail} ${levelLabel(row.level)}`.toLowerCase().includes(query))
    : rows;
  const emptyState = query ? (
    <EmptyState variant="filtered" title="Ninguna alerta coincide" description="Probá con otra búsqueda." />
  ) : (
    <EmptyState title="Sin alertas" description="No hubo alertas en los últimos 30 días." />
  );
  return (
    <section aria-labelledby="backup-alerts-heading" className="flex flex-col gap-3">
      <div className="flex flex-wrap items-baseline justify-between gap-2">
        <h2 id="backup-alerts-heading" className="font-heading text-size-16 font-bold text-ink">
          Alertas recientes
        </h2>
        <span className="text-size-12 text-ink-soft">Últimos 30 días</span>
      </div>
      <TableToolbar search={search} onSearchChange={setSearch} searchLabel="Buscar en las alertas" searchPlaceholder="Buscar alerta" />
      <DataTable
        caption="Alertas recientes"
        columns={COLUMNS}
        data={visibleRows}
        getRowId={(row) => row.id}
        minWidth={640}
        emptyState={emptyState}
      />
    </section>
  );
}
