import { StatusPill } from '@/components/StatusPill';
import { GradingRuleSetRowActions } from '@/features/evaluation/components/GradingRuleSetRowActions';
import { statusPresentationOf, versionNumberOf } from '@/features/evaluation/lib/gradingRuleSetLabels';

const NUMERIC_META = { filterable: true, align: 'right', headerClassName: 'text-right' };

function formatUpdatedAt(ruleSet) {
  if (ruleSet.systemDefault) return 'Viene con la aplicación';
  if (!ruleSet.updatedAt) return 'Sin cambios todavía';
  return new Date(ruleSet.updatedAt).toLocaleDateString('es-AR', { day: 'numeric', month: 'short', year: 'numeric' });
}

export function buildGradingRuleSetColumns({ canManage, onEdit, onCopy, onRetire }) {
  const columns = [
    {
      id: 'name',
      header: 'Nombre',
      accessorFn: (ruleSet) => ruleSet.name,
      meta: { cardTitle: true, filterable: true, filterType: 'text', filterTitle: 'Nombre', headerClassName: 'min-w-[220px]' },
      cell: ({ row }) => (
        <div className="flex min-w-0 flex-col gap-0.5">
          <span className="font-heading text-size-14 font-semibold text-ink">{row.original.name}</span>
          <span className="text-size-12-5 text-ink-soft">Última modificación: {formatUpdatedAt(row.original)}</span>
        </div>
      ),
    },
    {
      id: 'status',
      header: 'Estado',
      accessorFn: (ruleSet) => statusPresentationOf(ruleSet).label,
      meta: { filterable: true, filterTitle: 'Estado' },
      cell: ({ row }) => {
        const presentation = statusPresentationOf(row.original);
        return <StatusPill tone={presentation.tone}>{presentation.label}</StatusPill>;
      },
    },
    {
      id: 'version',
      header: 'Versión',
      accessorFn: (ruleSet) => ruleSet.publishedVersionNumber ?? ruleSet.draftVersionNumber ?? 0,
      meta: { ...NUMERIC_META, filterTitle: 'Versión' },
      cell: ({ row }) => <span className="tabular-nums text-ink">{versionNumberOf(row.original)}</span>,
    },
  ];
  if (!canManage) return columns;
  return [
    ...columns,
    {
      id: 'actions',
      header: '',
      enableSorting: false,
      meta: { cardAction: true, align: 'right', headerClassName: 'w-px' },
      cell: ({ row }) => <GradingRuleSetRowActions ruleSet={row.original} onEdit={onEdit} onCopy={onCopy} onRetire={onRetire} />,
    },
  ];
}
