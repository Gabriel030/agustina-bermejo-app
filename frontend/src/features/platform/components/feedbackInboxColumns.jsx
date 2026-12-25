import { StatusPill } from '@/components/StatusPill';
import { feedbackEnvironmentLabel, feedbackRoleLabel, feedbackStatusLabel, feedbackStatusTone, formatFeedbackMoment } from '@/features/platform/lib/feedbackInbox';

export const FEEDBACK_COLUMNS = [
  {
    id: 'title',
    header: 'Título',
    accessorFn: (item) => item.title,
    meta: { cardTitle: true },
    cell: ({ row }) => <span className="block font-semibold [overflow-wrap:anywhere]">{row.original.title}</span>,
  },
  {
    id: 'status',
    header: 'Estado',
    accessorFn: (item) => item.status,
    cell: ({ row }) => <StatusPill tone={feedbackStatusTone(row.original.status)}>{feedbackStatusLabel(row.original.status)}</StatusPill>,
  },
  {
    id: 'institute',
    header: 'Instituto',
    accessorFn: (item) => item.instituteName,
    enableSorting: false,
    meta: { filterable: true, filterSingle: true, filterTitle: 'instituto' },
    cell: ({ row }) => <span>{row.original.instituteName}</span>,
  },
  {
    id: 'environment',
    header: 'Ambiente',
    accessorFn: (item) => item.environment,
    enableSorting: false,
    meta: { filterable: true, filterSingle: true, filterTitle: 'ambiente' },
    cell: ({ row }) => <span>{feedbackEnvironmentLabel(row.original.environment)}</span>,
  },
  {
    id: 'role',
    header: 'Rol',
    accessorFn: (item) => item.activeRole,
    enableSorting: false,
    meta: { filterable: true, filterSingle: true, filterTitle: 'rol' },
    cell: ({ row }) => <span>{feedbackRoleLabel(row.original.activeRole)}</span>,
  },
  {
    id: 'screen',
    header: 'Pantalla',
    accessorFn: (item) => item.screenName,
    enableSorting: false,
    meta: { filterable: true, filterSingle: true, filterTitle: 'pantalla' },
    cell: ({ row }) => <span className="[overflow-wrap:anywhere]">{row.original.aboutScreen ? row.original.screenName : '—'}</span>,
  },
  {
    id: 'submittedAt',
    header: 'Enviado',
    accessorFn: (item) => item.submittedAt,
    meta: { filterable: true, filterType: 'range', rangeKind: 'date', filterTitle: 'fecha' },
    cell: ({ row }) => <span className="whitespace-nowrap tabular-nums">{formatFeedbackMoment(row.original.submittedAt)}</span>,
  },
];
