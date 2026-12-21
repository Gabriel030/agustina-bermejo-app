import { Link } from 'react-router-dom';
import { EmptyState } from '@/components/EmptyState';
import { StatusPill } from '@/components/StatusPill';
import { DataTable } from '@/components/table/DataTable';
import { Button } from '@/components/ui/button';
import { formatDate, formatMoney } from '@/lib/billing';
import { STANDING_CONFIG } from './accountStatements';

const NO_DEBT = { amount: '0', currency: 'ARS' };
const STANDING_OPTIONS = [
  { value: 'BLOCKED', label: STANDING_CONFIG.BLOCKED.label },
  { value: 'OVERDUE', label: STANDING_CONFIG.OVERDUE.label },
  { value: 'UP_TO_DATE', label: STANDING_CONFIG.UP_TO_DATE.label },
];

const COLUMNS = [
  {
    id: 'student',
    accessorFn: (item) => item.fullName,
    header: 'Alumno',
    meta: { cardTitle: true, headerClassName: 'min-w-[220px]' },
    cell: ({ row }) => (
      <div className="flex min-w-0 flex-col whitespace-normal">
        <Link
          to={`?alumno=${row.original.studentId}`}
          className="inline-flex w-fit items-center font-heading text-size-14 font-semibold leading-tight text-ink hover:underline pointer-coarse:min-h-11"
        >
          {row.original.fullName}
        </Link>
        <span className="text-size-12 text-ink-faint">Legajo {row.original.file}</span>
      </div>
    ),
  },
  {
    id: 'career',
    accessorFn: (item) => item.careerName,
    header: 'Carrera',
    meta: { filterable: true, filterSingle: true, filterTitle: 'carrera', filterAlways: true },
    cell: ({ row }) => <span className="text-size-13 text-ink">{row.original.careerName ?? '—'}</span>,
  },
  {
    id: 'overdueInstallments',
    accessorFn: (item) => item.overdueInstallments,
    header: 'Cuotas vencidas',
    meta: { align: 'right' },
    cell: ({ row }) => <span className="tabular-nums text-size-13 text-ink">{row.original.overdueInstallments}</span>,
  },
  {
    id: 'debt',
    accessorFn: (item) => item.overdueDebt,
    header: 'Deuda',
    meta: { align: 'right' },
    cell: ({ row }) => (
      <span className={`tabular-nums text-size-13 font-semibold ${row.original.overdueDebt ? 'text-danger' : 'text-ink'}`}>
        {formatMoney(row.original.overdueDebt ?? NO_DEBT)}
      </span>
    ),
  },
  {
    id: 'lastPayment',
    accessorFn: (item) => item.lastPaymentDate,
    header: 'Último pago',
    cell: ({ row }) =>
      row.original.lastPaymentDate ? (
        <span className="tabular-nums text-size-13 text-ink">{formatDate(row.original.lastPaymentDate)}</span>
      ) : (
        <span className="text-size-13 text-ink-faint">Sin pagos</span>
      ),
  },
  {
    id: 'standing',
    accessorFn: (item) => item.standing,
    header: 'Estado',
    meta: { filterable: true, filterSingle: true, filterTitle: 'estado', filterAlways: true, keepOrder: true },
    cell: ({ row }) => {
      const standing = STANDING_CONFIG[row.original.standing];
      return <StatusPill tone={standing.tone}>{standing.label}</StatusPill>;
    },
  },
];

export function AccountStatementsTable({
  data,
  isLoading,
  isFetching,
  isError,
  onRetry,
  page,
  totalPages,
  totalCount,
  onPageChange,
  sorting,
  onSortingChange,
  columnFilters,
  onColumnFiltersChange,
  careers,
  isFiltered,
  onClearFilters,
  onOpenStudent,
}) {
  const emptyState = isFiltered ? (
    <EmptyState
      variant="filtered"
      title="Ningún alumno coincide con la búsqueda"
      description="Probá con otro nombre, DNI o legajo, o quitá los filtros."
      action={
        <Button type="button" variant="outline" className="max-md:h-11" onClick={onClearFilters}>
          Limpiar filtros
        </Button>
      }
    />
  ) : (
    <EmptyState title="Todavía no hay alumnos con estado de cuenta" description="Cuando haya alumnos inscriptos con facturación, aparecen acá." />
  );

  return (
    <DataTable
      manual
      columns={COLUMNS}
      data={data}
      getRowId={(row) => String(row.studentId)}
      isLoading={isLoading}
      isFetching={isFetching}
      isError={isError}
      onRetry={onRetry}
      errorMessage="No pudimos cargar los estados de cuenta"
      minWidth={900}
      caption="Estados de cuenta de los alumnos"
      sorting={sorting}
      onSortingChange={onSortingChange}
      columnFilters={columnFilters}
      onColumnFiltersChange={onColumnFiltersChange}
      facets={{ career: (careers ?? []).map((name) => ({ value: name, label: name })), standing: STANDING_OPTIONS }}
      pagination={{ page: page + 1, totalPages, totalCount }}
      onPageChange={(next) => onPageChange(next - 1)}
      onRowClick={(row) => onOpenStudent(row.studentId)}
      emptyState={emptyState}
      filteredEmptyState={emptyState}
    />
  );
}
