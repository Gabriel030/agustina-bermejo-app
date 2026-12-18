import { useMemo } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { EmptyState } from '@/components/EmptyState';
import { StatusPill } from '@/components/StatusPill';
import { DataTable } from '@/components/table/DataTable';
import { ageLabel } from '@/lib/aprobaciones';
import { STANDARD_PAGE_SIZE } from '@/lib/pagination';
import { GRADUATION_VERIFICATION_TRAY, verificationStatusLabel } from '@/features/graduation/lib/graduationVerification';

const DASH = '—';

function toLocalDay(date) {
  if (!date) return null;
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${date.getFullYear()}-${month}-${day}`;
}

function dateOf(graduation, isHistory) {
  const value = isHistory ? (graduation.decidedAt ?? graduation.requestedAt) : graduation.requestedAt;
  return value ? new Date(value) : null;
}

function verificationColumns(isHistory) {
  const dateLabel = isHistory ? 'Decidido' : 'Solicitado';
  return [
    {
      id: 'student',
      header: 'Alumno',
      accessorFn: (row) => row.studentName,
      meta: { cardTitle: true, filterable: true, filterType: 'text', filterTitle: 'alumno' },
      cell: ({ row }) => (
        <Link
          to={`${GRADUATION_VERIFICATION_TRAY}/${row.original.id}`}
          className="font-heading text-size-14 font-semibold leading-tight text-ink hover:underline"
        >
          {row.original.studentName}
        </Link>
      ),
    },
    {
      id: 'program',
      header: 'Carrera o curso',
      accessorFn: (row) => row.programName,
      enableSorting: false,
      meta: { cardBlock: true, filterable: true, filterType: 'text', filterTitle: 'carrera o curso' },
      cell: ({ row }) => <span className="text-size-13 text-ink">{row.original.programName}</span>,
    },
    {
      id: 'kind',
      header: 'Tipo',
      accessorFn: () => 'Carrera',
      enableSorting: false,
      meta: { cardBlock: true, filterable: true },
      cell: () => <StatusPill tone="neutral">Carrera</StatusPill>,
    },
    {
      id: 'date',
      header: dateLabel,
      accessorFn: (row) => toLocalDay(dateOf(row, isHistory)),
      sortUndefined: 'last',
      meta: { cardBlock: true, headerClassName: 'whitespace-nowrap', filterable: true, filterType: 'range', rangeKind: 'date', filterTitle: dateLabel.toLowerCase() },
      cell: ({ row }) => {
        const date = dateOf(row.original, isHistory);
        if (!date) return <span className="text-size-13 text-ink-faint">{DASH}</span>;
        return (
          <div className="text-size-13 text-ink">
            {date.toLocaleDateString('es-AR', { day: 'numeric', month: 'short', year: 'numeric' })}
            {!isHistory && <div className="text-size-12 text-ink-faint">{ageLabel(date)}</div>}
          </div>
        );
      },
    },
    {
      id: 'status',
      header: 'Estado',
      accessorFn: (row) => verificationStatusLabel(row.status).label,
      enableSorting: false,
      meta: { cardBlock: true, filterable: true },
      cell: ({ row }) => {
        const pill = verificationStatusLabel(row.original.status);
        const reason = row.original.status === 'REJECTED' ? row.original.rejectionReason : null;
        return (
          <div className="flex flex-col items-start gap-1">
            <StatusPill tone={pill.tone} icon={pill.icon}>
              {pill.label}
            </StatusPill>
            {reason && <span className="text-size-12 whitespace-normal text-ink-faint">Motivo: “{reason}”</span>}
          </div>
        );
      },
    },
  ];
}

export function VerificationTable({ rows, isHistory, query, isLoading, isError, onRetry, columnFilters, onColumnFiltersChange }) {
  const navigate = useNavigate();
  const columns = useMemo(() => verificationColumns(isHistory), [isHistory]);
  const hasRows = rows.length > 0;
  const emptyTitle = query || hasRows ? 'Nada coincide con la búsqueda' : isHistory ? 'Todavía no hay egresos en el historial' : 'Nada por verificar';
  return (
    <DataTable
      columns={columns}
      data={rows}
      getRowId={(row) => String(row.id)}
      isLoading={isLoading}
      isError={isError}
      onRetry={onRetry}
      errorMessage="No pudimos cargar los egresos."
      onRowClick={(row) => navigate(`${GRADUATION_VERIFICATION_TRAY}/${row.id}`)}
      initialSorting={[{ id: 'date', desc: isHistory }]}
      columnFilters={columnFilters}
      onColumnFiltersChange={onColumnFiltersChange}
      pageSize={STANDARD_PAGE_SIZE}
      minWidth={720}
      emptyState={<EmptyState title={emptyTitle} className="py-6" />}
    />
  );
}
