import { useMemo } from 'react';
import { ChevronDown, ChevronUp } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { DataTable } from '@/components/table/DataTable';
import { STANDARD_PAGE_SIZE } from '@/lib/pagination';
import { useRoleCatalog } from '@/hooks/useRoleCatalog';
import { NewsItemActionsMenu } from '@/features/news/components/NewsItemActionsMenu';
import { NewsItemStatusButton } from '@/features/news/components/NewsItemStatusButton';
import { audienceLabelOf, formatEditedAt, linkLabelOf, statusPillOf, validityLabelOf } from '@/features/news/lib/newsItems';

function AudienceLabel({ item }) {
  const { customRoles } = useRoleCatalog();
  return <span className="text-size-13 text-ink-soft">{audienceLabelOf(item, customRoles)}</span>;
}

function buildColumns({ onOpen, onMove, canReorder }) {
  return [
    {
      id: 'displayOrder',
      header: 'Orden',
      accessorFn: (item) => item.displayOrder,
      enableColumnFilter: false,
      cell: ({ row }) => (
        <div className="flex items-center gap-1">
          <Button type="button" variant="ghost" size="icon" className="max-md:size-11" aria-label={`Subir ${row.original.title}`} disabled={!canReorder} onClick={() => onMove(row.original, -1)}>
            <ChevronUp aria-hidden="true" className="size-4" />
          </Button>
          <Button type="button" variant="ghost" size="icon" className="max-md:size-11" aria-label={`Bajar ${row.original.title}`} disabled={!canReorder} onClick={() => onMove(row.original, 1)}>
            <ChevronDown aria-hidden="true" className="size-4" />
          </Button>
        </div>
      ),
    },
    {
      id: 'title',
      header: 'Título',
      accessorFn: (item) => item.title,
      meta: { cardTitle: true, filterable: true, filterType: 'text', filterTitle: 'título', headerClassName: 'min-w-[220px]' },
      cell: ({ row }) => (
        <Button
          type="button"
          variant="ghost"
          size="inline"
          className="max-w-full justify-start text-left font-semibold text-ink hover:bg-transparent"
          onClick={() => onOpen(row.original)}
        >
          {row.original.title}
        </Button>
      ),
    },
    {
      id: 'status',
      header: 'Estado',
      accessorFn: (item) => statusPillOf(item).label,
      meta: { filterable: true, filterTitle: 'estado', filterAlways: true },
      cell: ({ row }) => {
        const pill = statusPillOf(row.original);
        return <StatusPill tone={pill.tone}>{pill.label}</StatusPill>;
      },
    },
    {
      id: 'validity',
      header: 'Vigencia',
      accessorFn: (item) => validityLabelOf(item),
      enableColumnFilter: false,
      cell: ({ row }) => <span className="text-size-13 tabular-nums text-ink-soft">{validityLabelOf(row.original)}</span>,
    },
    {
      id: 'audience',
      header: 'Público',
      accessorFn: (item) => audienceLabelOf(item),
      enableColumnFilter: false,
      cell: ({ row }) => <AudienceLabel item={row.original} />,
    },
    {
      id: 'link',
      header: 'Enlace',
      accessorFn: (item) => linkLabelOf(item.linkUrl) ?? '',
      enableColumnFilter: false,
      cell: ({ row }) => <span className="block max-w-[260px] truncate text-size-13 text-ink-soft">{linkLabelOf(row.original.linkUrl) ?? '—'}</span>,
    },
    {
      id: 'updatedAt',
      header: 'Última edición',
      accessorFn: (item) => item.updatedAt,
      enableColumnFilter: false,
      cell: ({ row }) => <span className="text-size-13 tabular-nums text-ink-soft">{formatEditedAt(row.original.updatedAt)}</span>,
    },
    {
      id: 'actions',
      header: '',
      enableSorting: false,
      cell: ({ row }) => (
        <div className="flex items-center justify-end gap-1">
          <NewsItemStatusButton item={row.original} />
          <NewsItemActionsMenu item={row.original} onEdit={onOpen} />
        </div>
      ),
    },
  ];
}

export function NewsItemsTable({ items, emptyState, onOpen, onMove, canReorder }) {
  const columns = useMemo(() => buildColumns({ onOpen, onMove, canReorder }), [onOpen, onMove, canReorder]);
  return (
    <DataTable
      columns={columns}
      data={items}
      onRowClick={onOpen}
      getRowId={(item) => String(item.id)}
      initialSorting={[{ id: 'displayOrder', desc: false }]}
      pageSize={STANDARD_PAGE_SIZE}
      caption="Novedades del instituto"
      emptyState={emptyState}
    />
  );
}
