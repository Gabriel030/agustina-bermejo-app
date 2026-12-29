import { useMemo } from 'react';
import { EmptyState } from '@/components/EmptyState';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { DataTable } from '@/components/table/DataTable';
import { STANDARD_PAGE_SIZE } from '@/lib/pagination';
import { SignatoryActivityButton } from '@/features/graduation/signatories/components/SignatoryActivityButton';
import { activityOf, signatureGroupsOf } from '@/features/graduation/signatories/lib/certificateSignatories';

const GROUP_LABELS = ['Certificados', 'Constancias', 'Reportes'];

function includesAnySelected(row, columnId, selected) {
  if (!Array.isArray(selected)) return true;
  return selected.some((label) => signatureGroupsOf(row.original).includes(label));
}
includesAnySelected.autoRemove = (value) => !Array.isArray(value);

function buildColumns({ canEdit, onOpen }) {
  const columns = [
    {
      id: 'name',
      header: 'Firmante',
      accessorFn: (row) => row.name,
      enableColumnFilter: true,
      meta: { cardTitle: true, filterable: true, filterType: 'text', filterTitle: 'firmante' },
      cell: ({ row }) => (
        <Button type="button" variant="link" size="inline" className="font-semibold text-primary" onClick={() => onOpen(row.original)}>
          {row.original.name}
        </Button>
      ),
    },
    {
      id: 'role',
      header: 'Cargo',
      accessorFn: (row) => row.role,
      enableColumnFilter: true,
      meta: { filterable: true, filterTitle: 'cargo' },
      cell: ({ row }) => <span className="text-size-13 text-ink">{row.original.role}</span>,
    },
    {
      id: 'signs',
      header: 'Firma',
      accessorFn: (row) => signatureGroupsOf(row).join(', '),
      enableSorting: false,
      enableColumnFilter: true,
      filterFn: includesAnySelected,
      meta: {
        filterable: true,
        filterTitle: 'documentos que firma',
        filterOptions: GROUP_LABELS.map((label) => ({ value: label, label })),
        keepOrder: true,
        filterAlways: true,
      },
      cell: ({ row }) => (
        <div className="flex flex-wrap gap-1.5">
          {signatureGroupsOf(row.original).map((label) => (
            <StatusPill key={label} tone="accent">
              {label}
            </StatusPill>
          ))}
        </div>
      ),
    },
    {
      id: 'status',
      header: 'Estado',
      accessorFn: (row) => activityOf(row).label,
      enableSorting: false,
      enableColumnFilter: true,
      meta: { filterable: true, filterTitle: 'estado' },
      cell: ({ row }) => {
        const activity = activityOf(row.original);
        return <StatusPill tone={activity.tone}>{activity.label}</StatusPill>;
      },
    },
  ];
  if (canEdit) {
    columns.push({
      id: 'actions',
      header: '',
      enableSorting: false,
      cell: ({ row }) => (
        <div className="flex justify-end">
          <SignatoryActivityButton signatory={row.original} />
        </div>
      ),
    });
  }
  return columns;
}

export function SignatoriesTable({ rows, canEdit, searching, onOpen }) {
  const columns = useMemo(() => buildColumns({ canEdit, onOpen }), [canEdit, onOpen]);
  return (
    <DataTable
      columns={columns}
      data={rows}
      onRowClick={onOpen}
      getRowId={(row) => String(row.id)}
      initialSorting={[{ id: 'name', desc: false }]}
      pageSize={STANDARD_PAGE_SIZE}
      caption="Firmantes"
      emptyState={
        searching ? (
          <EmptyState variant="filtered" title="No hay firmantes para mostrar" description="Probá con otra búsqueda." />
        ) : (
          <EmptyState title="Todavía no hay firmantes cargados" description="Sin firmantes no se pueden emitir certificados ni constancias." />
        )
      }
    />
  );
}
