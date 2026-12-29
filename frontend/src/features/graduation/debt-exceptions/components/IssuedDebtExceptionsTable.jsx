import { useMemo, useState } from 'react';
import { Buscador } from '@/components/Buscador';
import { EmptyState } from '@/components/EmptyState';
import { StatusPill } from '@/components/StatusPill';
import { DataTable } from '@/components/table/DataTable';
import { STANDARD_PAGE_SIZE } from '@/lib/pagination';
import { formatearFecha } from '@/lib/comisiones';
import { useDebtExceptions } from '@/features/graduation/debt-exceptions/hooks/useDebtExceptions';
import { usageOf, validityDaysBetween } from '@/features/graduation/debt-exceptions/lib/debtException';
import { useNavigate } from 'react-router-dom';
import { useStudentRecordPath } from '@/hooks/useStudentRecordPath';

const DASH = '—';

const COLUMNS = [
  {
    id: 'student',
    header: 'Alumno',
    accessorFn: (row) => row.studentName ?? '',
    enableColumnFilter: true,
    meta: { cardTitle: true, filterable: true, filterType: 'text', filterTitle: 'alumno' },
    cell: ({ row }) => <span className="font-heading text-size-14 font-semibold text-ink">{row.original.studentName ?? DASH}</span>,
  },
  {
    id: 'reason',
    header: 'Motivo',
    accessorFn: (row) => row.reason ?? '',
    enableColumnFilter: true,
    meta: { filterable: true, filterType: 'text', filterTitle: 'motivo' },
    cell: ({ row }) => <span className="text-size-13 text-ink">{row.original.reason ?? DASH}</span>,
  },
  {
    id: 'validity',
    header: 'Vence en',
    accessorFn: (row) => validityDaysBetween(row.issuedAt, row.expiresAt) ?? 0,
    enableColumnFilter: true,
    meta: { headerClassName: 'whitespace-nowrap', filterable: true, filterType: 'range', rangeKind: 'amount', filterTitle: 'días de vigencia' },
    cell: ({ row }) => {
      const days = validityDaysBetween(row.original.issuedAt, row.original.expiresAt);
      return <span className="text-size-13 text-ink">{days === null ? DASH : `${days} días`}</span>;
    },
  },
  {
    id: 'issuedAt',
    header: 'Emitida el',
    accessorFn: (row) => row.issuedAt,
    enableColumnFilter: true,
    meta: { headerClassName: 'whitespace-nowrap', filterable: true, filterType: 'range', rangeKind: 'date', filterTitle: 'fecha de emisión' },
    cell: ({ row }) => <span className="text-size-13 text-ink">{formatearFecha(row.original.issuedAt) ?? DASH}</span>,
  },
  {
    id: 'usage',
    header: 'Uso',
    accessorFn: (row) => usageOf(row),
    enableSorting: false,
    enableColumnFilter: true,
    meta: { filterable: true, filterTitle: 'uso' },
    cell: ({ row }) => {
      const usage = usageOf(row.original);
      return <StatusPill tone={usage === 'Usada' ? 'neutral' : 'success'}>{usage}</StatusPill>;
    },
  },
];

export function IssuedDebtExceptionsTable() {
  const navigate = useNavigate();
  const recordPath = useStudentRecordPath();
  const query = useDebtExceptions();
  const [search, setSearch] = useState('');
  const needle = search.trim().toLowerCase();
  const rows = useMemo(
    () => (query.data?.content ?? []).filter((row) => !needle || (row.studentName ?? '').toLowerCase().includes(needle)),
    [query.data, needle],
  );
  return (
    <section aria-labelledby="issued-exceptions-title" className="flex flex-col gap-3">
      <h2 id="issued-exceptions-title" className="font-heading text-size-20 font-bold text-ink">
        Excepciones emitidas
      </h2>
      <Buscador ariaLabel="Buscar por alumno" placeholder="Buscar por alumno" value={search} onChange={setSearch} />
      <DataTable
        columns={COLUMNS}
        onRowClick={(row) => navigate(recordPath(row.studentId))}
        isRowClickable={(row) => Boolean(recordPath(row.studentId))}
        data={rows}
        getRowId={(row) => String(row.id)}
        initialSorting={[{ id: 'issuedAt', desc: true }]}
        pageSize={STANDARD_PAGE_SIZE}
        isLoading={query.isLoading}
        isError={query.isError}
        onRetry={query.refetch}
        errorMessage="No pudimos cargar las excepciones emitidas"
        emptyState={
          needle ? (
            <EmptyState variant="filtered" title="No hay excepciones para mostrar" description="Probá con otra búsqueda." />
          ) : (
            <EmptyState title="Todavía no se emitió ninguna excepción" description="Las constancias emitidas por excepción quedan acá." />
          )
        }
      />
    </section>
  );
}
