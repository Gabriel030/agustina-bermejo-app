import { DataTable } from '@/components/table/DataTable';
import { StatusPill } from '@/components/StatusPill';
import { Checkbox } from '@/components/ui/checkbox';
import {
  coverageTargetId,
  isSelectableTarget,
  previousHolderNames,
} from '@/features/academic-structure/lib/preceptorCoverage';

function selectAllState(targets, selection) {
  const selectable = targets.filter(isSelectableTarget);
  const selectedCount = selectable.filter((target) => selection[coverageTargetId(target)]).length;
  if (selectable.length > 0 && selectedCount === selectable.length) return true;
  return selectedCount > 0 ? 'indeterminate' : false;
}

function TargetNameCell({ target }) {
  return (
    <div className="flex min-w-0 flex-col">
      <span className="truncate text-size-14 font-semibold text-ink">{target.name}</span>
      <span className="truncate text-size-12 text-ink-faint">{target.context}</span>
    </div>
  );
}

function PreviousHolderCell({ target }) {
  if (target.status === 'WITH_ACTIVE_REPLACEMENT') {
    return (
      <div className="flex flex-col items-start gap-1">
        <span className="text-size-14 text-ink">{previousHolderNames(target).join(', ')}</span>
        <StatusPill tone="accent">Con reemplazo vigente</StatusPill>
      </div>
    );
  }
  const names = previousHolderNames(target);
  return (
    <div className="flex flex-col items-start gap-1">
      <span className="text-size-14 text-ink">{names.length ? names.join(', ') : 'Sin preceptor anterior'}</span>
      {names.length > 0 && <StatusPill tone="danger">Dado de baja</StatusPill>}
    </div>
  );
}

export function CoverageTargetsTable({ targets, isLoading, selection, onToggleTarget, onToggleAllOnPage, emptyState }) {
  const columns = [
    {
      id: 'select',
      header: () => (
        <Checkbox
          aria-label="Seleccionar todas las comisiones de esta página"
          checked={selectAllState(targets, selection)}
          disabled={!targets.some(isSelectableTarget)}
          onCheckedChange={(checked) => onToggleAllOnPage(checked === true)}
        />
      ),
      cell: ({ row }) => {
        const target = row.original;
        return (
          <Checkbox
            aria-label={`Seleccionar ${target.name}`}
            checked={Boolean(selection[coverageTargetId(target)])}
            disabled={!isSelectableTarget(target)}
            onCheckedChange={() => onToggleTarget(target)}
          />
        );
      },
      enableSorting: false,
      meta: { headerClassName: 'w-12', cardAction: true },
    },
    {
      id: 'name',
      header: 'Comisión o cohorte',
      accessorKey: 'name',
      cell: ({ row }) => <TargetNameCell target={row.original} />,
      enableSorting: false,
      meta: { cardTitle: true },
    },
    {
      id: 'holder',
      header: 'Preceptor anterior',
      cell: ({ row }) => <PreviousHolderCell target={row.original} />,
      enableSorting: false,
    },
  ];

  return (
    <DataTable
      columns={columns}
      data={targets}
      getRowId={coverageTargetId}
      isLoading={isLoading}
      emptyState={emptyState}
      minWidth={560}
    />
  );
}
