import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';

export const IN_USE_LABEL = 'En uso';
export const UNUSED_LABEL = 'Sin uso';

export function regimeLabel(scheme) {
  if (!scheme.hasFinal) return 'Sin final';
  return scheme.promotionMinGrade != null ? `Promocional desde ${scheme.promotionMinGrade}` : 'Final obligatorio';
}

export function minimumsLabel(scheme) {
  return scheme.hasFinal ? `${scheme.minRegularGrade} / ${scheme.minApprovalGrade}` : String(scheme.minApprovalGrade);
}

const NUMERIC_META = { filterable: true, align: 'right', headerClassName: 'text-right' };

export function buildEvaluationSchemeColumns({ onEdit, onDuplicate }) {
  return [
    {
      id: 'name',
      header: 'Nombre',
      accessorFn: (scheme) => scheme.name,
      meta: { cardTitle: true, filterable: true, filterType: 'text', filterTitle: 'Nombre', headerClassName: 'min-w-[200px]' },
      cell: ({ row }) => <span className="font-heading text-size-14 font-semibold text-ink">{row.original.name}</span>,
    },
    {
      id: 'exams',
      header: 'Parciales',
      accessorFn: (scheme) => scheme.examCountExpected,
      meta: { ...NUMERIC_META, filterTitle: 'Parciales' },
      cell: ({ row }) => <span className="tabular-nums text-ink">{row.original.examCountExpected}</span>,
    },
    {
      id: 'coursework',
      header: 'TPs',
      accessorFn: (scheme) => scheme.tpCountExpected ?? 0,
      meta: { ...NUMERIC_META, filterTitle: 'TPs' },
      cell: ({ row }) => <span className="tabular-nums text-ink">{row.original.tpCountExpected ?? 0}</span>,
    },
    {
      id: 'regime',
      header: 'Régimen',
      accessorFn: regimeLabel,
      meta: { filterable: true, filterTitle: 'Régimen' },
      cell: ({ row }) => <span className="text-size-13 text-ink">{regimeLabel(row.original)}</span>,
    },
    {
      id: 'minimums',
      header: 'Mínimos',
      accessorFn: minimumsLabel,
      meta: { ...NUMERIC_META, filterTitle: 'Mínimos' },
      cell: ({ row }) => <span className="tabular-nums text-ink">{minimumsLabel(row.original)}</span>,
    },
    {
      id: 'recovery',
      header: 'Recuperatorios',
      accessorFn: (scheme) => scheme.recoveryQuota ?? 1,
      meta: { ...NUMERIC_META, filterTitle: 'Recuperatorios' },
      cell: ({ row }) => <span className="tabular-nums text-ink">{row.original.recoveryQuota ?? 1}</span>,
    },
    {
      id: 'status',
      header: 'Estado',
      accessorFn: (scheme) => (scheme.inUse ? IN_USE_LABEL : UNUSED_LABEL),
      meta: { filterable: true, filterTitle: 'Estado' },
      cell: ({ row }) => (
        <StatusPill tone={row.original.inUse ? 'neutral' : 'success'}>{row.original.inUse ? IN_USE_LABEL : UNUSED_LABEL}</StatusPill>
      ),
    },
    {
      id: 'actions',
      header: '',
      enableSorting: false,
      meta: { cardAction: true, align: 'right', headerClassName: 'w-px' },
      cell: ({ row }) => (
        <div className="flex items-center justify-end gap-2">
          {!row.original.inUse && (
            <Button variant="outline" size="sm" aria-label={`Editar ${row.original.name}`} onClick={() => onEdit(row.original)} className="min-h-11 md:min-h-7">
              Editar
            </Button>
          )}
          <Button variant="outline" size="sm" aria-label={`Duplicar ${row.original.name}`} onClick={() => onDuplicate(row.original)} className="min-h-11 md:min-h-7">
            Duplicar
          </Button>
        </div>
      ),
    },
  ];
}
