import { Link } from 'react-router-dom';
import { StatusPill } from '@/components/StatusPill';
import { CONNECTION_FILTER_OPTIONS, activeModulesText, connectionOf, lastSeenText, pendingText, webAddressLine } from '@/features/platform/lib/instituteView';

export function buildInstituteColumns(basePath) {
  return [
    {
      id: 'name',
      header: 'Instituto',
      accessorFn: (institute) => institute.name,
      meta: { rowHeader: true, cardTitle: true, filterable: true, filterType: 'text', filterTitle: 'Instituto', headerClassName: 'w-[26%]' },
      cell: ({ row }) => (
        <div className="flex min-w-0 flex-col whitespace-normal">
          <Link to={`${basePath}/institutos/${row.original.id}`} className="font-bold text-ink hover:underline">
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
      meta: { cardBlock: true, filterable: true, filterTitle: 'Versión', headerClassName: 'w-[10%]' },
      cell: ({ row }) => <span className="tabular-nums text-ink-soft">{row.original.appVersion ?? 'Sin dato'}</span>,
    },
    {
      id: 'state',
      header: 'Estado',
      accessorFn: (institute) => connectionOf(institute).label,
      meta: { cardBlock: true, filterable: true, filterTitle: 'Estado', filterOptions: CONNECTION_FILTER_OPTIONS, headerClassName: 'w-[14%]' },
      cell: ({ row }) => {
        const state = connectionOf(row.original);
        return (
          <StatusPill tone={state.tone} dot>
            {state.label}
          </StatusPill>
        );
      },
    },
    {
      id: 'modules',
      header: 'Módulos activos',
      accessorFn: (institute) => activeModulesText(institute),
      meta: { cardBlock: true, headerClassName: 'w-[22%]' },
      cell: ({ row }) => <span className="whitespace-normal text-size-13 text-ink-soft">{activeModulesText(row.original)}</span>,
    },
    {
      id: 'pending',
      header: 'Cambios',
      accessorFn: (institute) => pendingText(institute),
      meta: { cardBlock: true, filterable: true, filterTitle: 'Cambios', headerClassName: 'w-[12%]' },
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
      id: 'lastSeen',
      header: 'Última comunicación',
      accessorFn: (institute) => institute.lastSeenAt ?? '',
      meta: { cardBlock: true, headerClassName: 'w-[14%]' },
      cell: ({ row }) => <span className="text-size-13 tabular-nums text-ink-soft">{lastSeenText(row.original)}</span>,
    },
  ];
}
