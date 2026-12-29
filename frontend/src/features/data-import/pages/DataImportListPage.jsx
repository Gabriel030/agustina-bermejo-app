import { useMemo, useState } from 'react';
import { FileUp, Plus } from 'lucide-react';
import { Link, useNavigate } from 'react-router-dom';
import { EmptyState } from '@/components/EmptyState';
import { PageContainer } from '@/components/PageContainer';
import { StatusPill } from '@/components/StatusPill';
import { DataTable } from '@/components/table/DataTable';
import { rangeFilter } from '@/components/table/filterState';
import { TableToolbar } from '@/components/table/TableToolbar';
import { Button } from '@/components/ui/button';
import { formatDateTime } from '@/lib/billing';
import { formatDecimal } from '@/lib/formatNumber';
import { useDataImports } from '../hooks/useDataImports';
import {
  BATCH_STATUS_ICONS,
  BATCH_STATUS_LABELS,
  BATCH_STATUS_TONES,
  batchErrorCount,
  batchFileNames,
  batchRowCount,
  batchTemplateLabels,
} from '../importLabels';

const BASE_PATH = '/director/importacion-inicial';
const EMPTY = <span className="text-ink-faint">—</span>;

function matchesSearch(batch, text) {
  const needle = text.trim().toLowerCase();
  if (!needle) return true;
  return [batch.name, batchTemplateLabels(batch), ...(batch.files ?? []).map((file) => file.originalName)]
    .filter(Boolean)
    .some((value) => value.toLowerCase().includes(needle));
}

const COLUMNS = [
  {
    id: 'template',
    header: 'Plantilla',
    accessorFn: (batch) => `${batchTemplateLabels(batch) ?? batch.name} ${batchFileNames(batch) ?? ''}`.trim(),
    meta: { cardTitle: true, filterable: true, filterType: 'text', filterTitle: 'plantilla', headerClassName: 'w-[28%]' },
    cell: ({ row }) => {
      const batch = row.original;
      return (
        <div className="flex min-w-0 flex-col whitespace-normal" title={batch.name}>
          <Link to={`${BASE_PATH}/${batch.id}`} aria-label={`Abrir importación ${batch.name}`} className="font-bold text-ink hover:underline">
            {batchTemplateLabels(batch) ?? batch.name}
          </Link>
          <span className="truncate text-size-12 text-ink-soft">{batchFileNames(batch) ?? 'Sin archivos'}</span>
        </div>
      );
    },
  },
  {
    id: 'createdAt',
    header: 'Fecha',
    accessorFn: (batch) => batch.createdAt,
    meta: { filterable: true, filterType: 'range', rangeKind: 'date', filterTitle: 'fecha', headerClassName: 'w-[16%]' },
    filterFn: (row, columnId, range) => {
      const day = String(row.getValue(columnId)).slice(0, 10);
      if (range?.from && day < range.from) return false;
      if (range?.to && day > range.to) return false;
      return true;
    },
    cell: ({ row }) => <span className="tabular-nums">{formatDateTime(row.original.createdAt)}</span>,
  },
  {
    id: 'createdBy',
    header: 'Cargó',
    accessorFn: (batch) => batch.createdByName ?? '',
    meta: { filterable: true, filterTitle: 'persona', headerClassName: 'w-[16%]' },
    cell: ({ row }) => (row.original.createdByName ? <span>{row.original.createdByName}</span> : EMPTY),
  },
  {
    id: 'rows',
    header: 'Filas',
    accessorFn: batchRowCount,
    meta: { align: 'right', filterable: true, filterType: 'range', rangeKind: 'count', filterTitle: 'filas', headerClassName: 'w-[10%]' },
    cell: ({ row }) => <span className="tabular-nums">{formatDecimal(batchRowCount(row.original))}</span>,
  },
  {
    id: 'errors',
    header: 'Errores',
    accessorFn: (batch) => batchErrorCount(batch) ?? -1,
    meta: { align: 'right', filterable: true, filterType: 'range', rangeKind: 'count', filterTitle: 'errores', headerClassName: 'w-[10%]' },
    filterFn: (row, columnId, range) => row.getValue(columnId) >= 0 && rangeFilter(row, columnId, range),
    cell: ({ row }) => {
      const errors = batchErrorCount(row.original);
      if (errors == null) return EMPTY;
      return <span className={errors > 0 ? 'font-bold tabular-nums text-danger' : 'tabular-nums'}>{formatDecimal(errors)}</span>;
    },
  },
  {
    id: 'status',
    header: 'Estado',
    accessorFn: (batch) => BATCH_STATUS_LABELS[batch.status] ?? batch.status,
    meta: { filterable: true, filterTitle: 'estado', headerClassName: 'w-[20%]' },
    cell: ({ row }) => (
      <StatusPill tone={BATCH_STATUS_TONES[row.original.status] ?? 'neutral'} icon={BATCH_STATUS_ICONS[row.original.status]}>
        {BATCH_STATUS_LABELS[row.original.status] ?? row.original.status}
      </StatusPill>
    ),
  },
];

export function DataImportListPage() {
  const navigate = useNavigate();
  const [search, setSearch] = useState('');
  const query = useDataImports();
  const batches = useMemo(() => (query.data ?? []).filter((batch) => matchesSearch(batch, search)), [query.data, search]);
  const isSearching = search.trim() !== '';

  const filteredEmpty = (
    <EmptyState
      variant="filtered"
      title="Ninguna importación coincide"
      description="Probá con otro nombre de plantilla o de archivo."
      action={
        <Button variant="outline" onClick={() => setSearch('')} className="min-h-11 md:min-h-8">
          Limpiar búsqueda
        </Button>
      }
    />
  );

  return (
    <PageContainer
      title="Importación inicial"
      description="Cargá la historia del instituto desde plantillas. Primero se revisa sin escribir nada."
      action={
        <Button asChild className="max-md:h-11 max-md:w-full">
          <Link to={`${BASE_PATH}/nueva`}>
            <Plus className="size-4" aria-hidden="true" />
            Nueva importación
          </Link>
        </Button>
      }
    >
      <div className="flex flex-col gap-3">
        <TableToolbar
          search={search}
          onSearchChange={setSearch}
          searchLabel="Buscar importaciones"
          searchPlaceholder="Buscar por plantilla o archivo"
        />
        <DataTable
          columns={COLUMNS}
          data={batches}
          getRowId={(batch) => String(batch.id)}
          initialSorting={[{ id: 'createdAt', desc: true }]}
          isLoading={query.isLoading}
          isError={query.isError}
          onRetry={query.refetch}
          errorMessage="No pudimos cargar las importaciones."
          onRowClick={(batch) => navigate(`${BASE_PATH}/${batch.id}`)}
          minWidth={760}
          emptyState={
            isSearching ? (
              filteredEmpty
            ) : (
              <EmptyState icon={FileUp} title="Todavía no hay importaciones" description="Creá la primera para cargar personas desde una plantilla." />
            )
          }
        />
      </div>
    </PageContainer>
  );
}
