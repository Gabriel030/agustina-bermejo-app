import { useMemo } from 'react';
import { Eye } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Checkbox } from '@/components/ui/checkbox';
import { StatusPill } from '@/components/StatusPill';
import { EmptyState } from '@/components/EmptyState';
import { DataTable } from '@/components/table/DataTable';
import { formatearFecha } from '@/lib/comisiones';
import {
  KIND_OPTIONS,
  STATUS_OPTIONS,
  eligibleKey,
  eligibleStatusOf,
  isSelectable,
  kindLabelOf,
} from '@/features/graduation/certificates/lib/staffGraduationCertificates';
import { useNavigate } from 'react-router-dom';
import { useStudentRecordPath } from '@/hooks/useStudentRecordPath';

const DASH = '—';

function eligibleColumns({ selected, canSelectMore, onToggle, onPreview, onIssue }) {
  return [
    {
      id: 'select',
      header: '',
      enableSorting: false,
      meta: { headerClassName: 'w-12' },
      cell: ({ row }) => {
        const name = row.original.studentFullName;
        const checked = selected.has(eligibleKey(row.original));
        return (
          <Checkbox
            checked={checked}
            disabled={!isSelectable(row.original) || (!checked && !canSelectMore)}
            onCheckedChange={() => onToggle(row.original)}
            aria-label={`Seleccionar a ${name}`}
          />
        );
      },
    },
    {
      id: 'student',
      header: 'Alumno',
      accessorFn: (row) => row.studentFullName,
      meta: { cardTitle: true },
      cell: ({ row }) => <span className="font-heading text-size-14 font-semibold leading-tight text-ink">{row.original.studentFullName}</span>,
    },
    {
      id: 'title',
      header: 'Carrera o curso',
      accessorFn: (row) => row.titleName,
      meta: { cardBlock: true, filterable: true, filterType: 'text', filterTitle: 'carrera o curso' },
      cell: ({ row }) => <span className="text-size-13 text-ink">{row.original.titleName}</span>,
    },
    {
      id: 'kind',
      header: 'Tipo',
      accessorFn: (row) => row.kind,
      enableSorting: false,
      meta: { filterable: true, filterOptions: KIND_OPTIONS, cardBlock: true },
      cell: ({ row }) => <StatusPill tone="neutral">{kindLabelOf(row.original.kind)}</StatusPill>,
    },
    {
      id: 'graduationDate',
      header: 'Egreso',
      accessorFn: (row) => row.graduationDate,
      meta: { headerClassName: 'whitespace-nowrap', cardBlock: true },
      cell: ({ row }) => <span className="text-size-13 text-ink">{formatearFecha(row.original.graduationDate) ?? DASH}</span>,
    },
    {
      id: 'status',
      header: 'Estado',
      accessorFn: (row) => row.status,
      enableSorting: false,
      meta: { filterable: true, filterOptions: STATUS_OPTIONS, cardBlock: true },
      cell: ({ row }) => {
        const status = eligibleStatusOf(row.original.status);
        return (
          <StatusPill tone={status.tone} icon={status.icon}>
            {status.label}
          </StatusPill>
        );
      },
    },
    {
      id: 'actions',
      header: '',
      enableSorting: false,
      cell: ({ row }) => {
        const name = row.original.studentFullName;
        const blocked = !isSelectable(row.original);
        return (
          <div className="flex items-center justify-end gap-2">
            <Button size="sm" variant="outline" aria-label={`Vista previa de ${name}`} onClick={() => onPreview(row.original)}>
              <Eye aria-hidden="true" />
              Vista previa
            </Button>
            <Button size="sm" variant="primary" disabled={blocked} aria-label={`Emitir certificado de ${name}`} onClick={() => onIssue(row.original)}>
              Emitir
            </Button>
          </div>
        );
      },
    },
  ];
}

export function EligibleGraduatesTable({ rows, query, isLoading, isError, onRetry, selected, canSelectMore, onToggle, onPreview, onIssue, pagination, onPageChange, columnFilters, onColumnFiltersChange }) {
  const navigate = useNavigate();
  const recordPath = useStudentRecordPath();
  const columns = useMemo(
    () => eligibleColumns({ selected, canSelectMore, onToggle, onPreview, onIssue }),
    [selected, canSelectMore, onToggle, onPreview, onIssue],
  );
  return (
    <DataTable
      pagination={pagination}
      onPageChange={onPageChange}
      columnFilters={columnFilters}
      onColumnFiltersChange={onColumnFiltersChange}
      columns={columns}
      onRowClick={(row) => navigate(recordPath(row.studentId))}
      isRowClickable={(row) => Boolean(recordPath(row.studentId))}
      data={rows}
      getRowId={eligibleKey}
      isLoading={isLoading}
      isError={isError}
      onRetry={onRetry}
      errorMessage="No pudimos cargar los egresados"
      emptyState={
        <EmptyState
          title="No hay egresados para mostrar"
          description={query ? 'Probá con otro nombre o documento.' : 'Cuando un alumno cumpla los requisitos de egreso, aparece acá.'}
          variant={query ? 'filtered' : 'initial'}
        />
      }
    />
  );
}
