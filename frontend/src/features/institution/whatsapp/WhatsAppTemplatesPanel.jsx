import { useMemo, useState } from 'react';
import { FileCheck } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { StatusPill } from '@/components/StatusPill';
import { Card } from '@/components/Card';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { formatDate } from '@/lib/billing';
import { templateStatus, templateUsage } from './whatsAppApi';

function buildColumns(messageTemplates) {
  return [
    {
      id: 'name',
      header: 'Plantilla',
      accessorFn: (mapping) => mapping.providerTemplateName,
      cell: ({ row }) => <span className="font-mono text-size-13 font-semibold break-all text-ink">{row.original.providerTemplateName}</span>,
      meta: { cardTitle: true },
    },
    {
      id: 'usage',
      header: 'Uso',
      accessorFn: (mapping) => templateUsage(mapping, messageTemplates),
      cell: ({ getValue }) => <StatusPill tone="neutral">{getValue()}</StatusPill>,
      meta: { filterable: true, filterTitle: 'uso' },
    },
    {
      id: 'language',
      header: 'Idioma',
      accessorFn: (mapping) => mapping.languageCode,
      meta: { filterable: true, filterAlways: true, filterTitle: 'idioma' },
    },
    {
      id: 'status',
      header: 'Estado en Meta',
      accessorFn: (mapping) => templateStatus(mapping.status).label,
      cell: ({ row }) => {
        const status = templateStatus(row.original.status);
        return <StatusPill tone={status.tone}>{status.label}</StatusPill>;
      },
      meta: { filterable: true, filterTitle: 'estado en Meta' },
    },
    {
      id: 'updatedAt',
      header: 'Modificada',
      accessorFn: (mapping) => mapping.updatedAt,
      cell: ({ row }) => <span className="tabular-nums">{formatDate(row.original.updatedAt)}</span>,
      meta: { filterable: true, filterType: 'range', rangeKind: 'date', filterTitle: 'fecha de modificación' },
    },
  ];
}

export function WhatsAppTemplatesPanel({ query, messageTemplates }) {
  const [search, setSearch] = useState('');
  const columns = useMemo(() => buildColumns(messageTemplates), [messageTemplates]);

  if (query.isError) return <Card><LoadErrorState bare error={query.error} onRetry={() => query.refetch()} resource="las plantillas" /></Card>;
  if (query.isPending) return <Card className="h-40" aria-busy="true" aria-label="Cargando plantillas" />;

  const text = search.trim().toLowerCase();
  const visible = text ? query.data.filter((mapping) => mapping.providerTemplateName.toLowerCase().includes(text)) : query.data;
  const emptyState = text ? (
    <EmptyState variant="filtered" title="Ninguna plantilla coincide" description="Probá con otra búsqueda." />
  ) : (
    <EmptyState
      icon={FileCheck}
      title="Sin plantillas vinculadas"
      description="Sin una plantilla aprobada, WhatsApp no puede enviar nada. Pedile a soporte que las vincule."
    />
  );

  return (
    <div className="flex flex-col gap-3">
      <TableToolbar search={search} onSearchChange={setSearch} searchLabel="Buscar plantillas" searchPlaceholder="Buscar plantilla" />
      <DataTable
        caption="Plantillas de WhatsApp"
        columns={columns}
        data={visible}
        getRowId={(mapping) => String(mapping.id)}
        initialSorting={[{ id: 'updatedAt', desc: true }]}
        minWidth={720}
        emptyState={emptyState}
      />
    </div>
  );
}
