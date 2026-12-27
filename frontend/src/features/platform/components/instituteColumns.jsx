import { Link } from 'react-router-dom';
import { StatusPill } from '@/components/StatusPill';
import { HEALTH_FILTER_OPTIONS, healthOf, lastReportAgeText, reasonsSummary } from '@/features/platform/lib/instanceHealth';
import { activeModulesText, pendingText, webAddressLine } from '@/features/platform/lib/instituteView';

export function buildInstituteColumns(basePath) {
  return [
    {
      id: 'name',
      header: 'Instituto',
      accessorFn: (institute) => institute.name,
      meta: { rowHeader: true, cardTitle: true, filterable: true, filterType: 'text', filterTitle: 'Instituto', headerClassName: 'w-[22%]' },
      cell: ({ row }) => (
        <div className="flex min-w-0 flex-col whitespace-normal">
          <Link to={`${basePath}/institutos/${row.original.id}`} className="inline-flex min-h-11 items-center font-bold text-ink hover:underline">
            {row.original.name}
          </Link>
          <span className="break-all text-size-12 text-ink-faint">{webAddressLine(row.original)}</span>
        </div>
      ),
    },
    {
      id: 'version',
      header: 'Versión',
      accessorFn: (institute) => institute.appVersion ?? 'Sin dato',
      meta: { cardBlock: true, filterable: true, filterTitle: 'Versión', headerClassName: 'w-[8%]' },
      cell: ({ row }) => <span className="tabular-nums text-ink-soft">{row.original.appVersion ?? 'Sin dato'}</span>,
    },
    {
      id: 'state',
      header: 'Estado',
      accessorFn: (institute) => healthOf(institute).label,
      meta: { cardBlock: true, filterable: true, filterTitle: 'Estado', filterOptions: HEALTH_FILTER_OPTIONS, headerClassName: 'w-[14%]' },
      cell: ({ row }) => {
        const state = healthOf(row.original);
        return (
          <StatusPill tone={state.tone}>
            {state.label}
          </StatusPill>
        );
      },
    },
    {
      id: 'reasons',
      header: 'Qué pasa',
      accessorFn: (institute) => reasonsSummary(institute.health)?.first ?? '',
      meta: { cardBlock: true, headerClassName: 'w-[20%]' },
      cell: ({ row }) => {
        const summary = reasonsSummary(row.original.health);
        if (!summary) return <span className="text-size-13 text-ink-faint">—</span>;
        return (
          <span className="flex flex-wrap items-center gap-2 whitespace-normal text-size-13 text-ink-soft">
            {summary.first}
            {summary.more > 0 && <StatusPill tone="neutral" icon={null}>+{summary.more}</StatusPill>}
          </span>
        );
      },
    },
    {
      id: 'modules',
      header: 'Módulos activos',
      accessorFn: (institute) => activeModulesText(institute),
      meta: { cardBlock: true, headerClassName: 'w-[16%]' },
      cell: ({ row }) => <span className="whitespace-normal text-size-13 text-ink-soft">{activeModulesText(row.original)}</span>,
    },
    {
      id: 'pending',
      header: 'Cambios',
      accessorFn: (institute) => pendingText(institute),
      meta: { cardBlock: true, filterable: true, filterTitle: 'Cambios', headerClassName: 'w-[10%]' },
      cell: ({ row }) =>
        row.original.pendingChanges.length > 0 ? (
          <StatusPill tone="warning" dot>
            {pendingText(row.original)}
          </StatusPill>
        ) : (
          <span className="text-size-13 text-ink-faint">Sin cambios</span>
        ),
    },
    {
      id: 'lastReport',
      header: 'Último reporte',
      accessorFn: (institute) => institute.lastReportAt ?? '',
      meta: { cardBlock: true, headerClassName: 'w-[10%]' },
      cell: ({ row }) => <span className="text-size-13 tabular-nums text-ink-soft">{lastReportAgeText(row.original.lastReportAt)}</span>,
    },
  ];
}
