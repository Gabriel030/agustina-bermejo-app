import { milliseconds, valueOrNoData } from '@/features/platform/lib/lastReportView';

export const ROUTE_COLUMNS = [
  { id: 'route', header: 'Ruta', accessorFn: (route) => `${route.method} ${route.route}`, meta: { cardTitle: true } },
  { id: 'count', header: 'Pedidos', accessorFn: (route) => route.count, meta: { cardBlock: true }, cell: ({ row }) => <span className="tabular-nums">{valueOrNoData(row.original.count)}</span> },
  { id: 'errors4xx', header: '4xx', accessorFn: (route) => route.errors4xx, meta: { cardBlock: true }, cell: ({ row }) => <span className="tabular-nums">{valueOrNoData(row.original.errors4xx)}</span> },
  { id: 'errors5xx', header: '5xx', accessorFn: (route) => route.errors5xx, meta: { cardBlock: true }, cell: ({ row }) => <span className="tabular-nums">{valueOrNoData(row.original.errors5xx)}</span> },
  { id: 'p95Ms', header: 'p95', accessorFn: (route) => route.p95Ms, meta: { cardBlock: true }, cell: ({ row }) => <span className="tabular-nums">{milliseconds(row.original.p95Ms)}</span> },
];
