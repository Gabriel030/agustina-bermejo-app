import { SectionCode } from '@/components/SectionCode';
import { DataTable } from '@/components/table/DataTable';
import { StatusPill } from '@/components/StatusPill';
import { Checkbox } from '@/components/ui/checkbox';
import { useMediaQuery } from '@/hooks/useMediaQuery';
import {
  coverageTargetId,
  formatWithdrawalDay,
  isSelectableTarget,
  latestWithdrawalDate,
  previousHolderNames,
} from '@/features/academic-structure/lib/preceptorCoverage';

const COMPACT_VIEWPORT_QUERY = '(max-width: 767px)';

function selectAllState(targets, selection) {
  const selectable = targets.filter(isSelectableTarget);
  const selectedCount = selectable.filter((target) => selection[coverageTargetId(target)]).length;
  if (selectable.length > 0 && selectedCount === selectable.length) return true;
  return selectedCount > 0 ? 'indeterminate' : false;
}

function TargetCheckbox({ label, ...props }) {
  return (
    <label className="flex size-11 shrink-0 cursor-pointer items-center justify-center">
      <Checkbox aria-label={label} className="border-ink-faint" {...props} />
    </label>
  );
}

function TargetNameCell({ target, selection, onToggleTarget }) {
  const compact = useMediaQuery(COMPACT_VIEWPORT_QUERY);
  const selectable = isSelectableTarget(target);
  const id = coverageTargetId(target);
  const checkbox = (
    <Checkbox
      aria-label={`Seleccionar ${target.name}`}
      checked={Boolean(selection[id])}
      disabled={!selectable}
      onCheckedChange={() => onToggleTarget(target)}
      className="border-ink-faint"
    />
  );
  return (
    <div className="flex min-w-0 items-start justify-between gap-3">
      <div className="flex min-w-0 flex-col">
        <span className="truncate text-size-14 font-semibold text-ink">{target.name}</span>
        <SectionCode code={target.code} className="truncate text-size-12" />
        <span className="truncate text-size-12 text-ink-faint">{target.context}</span>
      </div>
      {compact && (
        <label className="flex min-h-11 shrink-0 items-center gap-2 text-size-13 text-ink-soft">
          {checkbox}
          Seleccionar
        </label>
      )}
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
  const withdrawnOn = latestWithdrawalDate(target);
  return (
    <div className="flex flex-col items-start gap-1">
      <span className="text-size-14 text-ink">{names.length ? names.join(', ') : 'Sin preceptor anterior'}</span>
      {names.length > 0 && (
        <StatusPill tone="danger">{withdrawnOn ? `Dado de baja ${formatWithdrawalDay(withdrawnOn)}` : 'Dado de baja'}</StatusPill>
      )}
    </div>
  );
}

export function CoverageTargetsTable({ targets, isLoading, selection, onToggleTarget, onToggleAllOnPage, emptyState, pagination, onPageChange }) {
  const columns = [
    {
      id: 'select',
      header: () => (
        <TargetCheckbox
          label="Seleccionar todas las comisiones de esta página"
          checked={selectAllState(targets, selection)}
          disabled={!targets.some(isSelectableTarget)}
          onCheckedChange={(checked) => onToggleAllOnPage(checked === true)}
        />
      ),
      cell: ({ row }) => {
        const target = row.original;
        return (
          <TargetCheckbox
            label={`Seleccionar ${target.name}`}
            checked={Boolean(selection[coverageTargetId(target)])}
            disabled={!isSelectableTarget(target)}
            onCheckedChange={() => onToggleTarget(target)}
          />
        );
      },
      enableSorting: false,
      meta: { headerClassName: 'w-14', hideInCard: true },
    },
    {
      id: 'name',
      header: 'Comisión o cohorte',
      accessorKey: 'name',
      cell: ({ row }) => <TargetNameCell target={row.original} selection={selection} onToggleTarget={onToggleTarget} />,
      enableSorting: false,
      meta: { cardTitle: true },
    },
    {
      id: 'students',
      header: 'Alumnos',
      accessorKey: 'studentCount',
      cell: ({ row }) => <span className="text-size-14 text-ink">{row.original.studentCount ?? '—'}</span>,
      enableSorting: false,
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
      pagination={pagination}
      onPageChange={onPageChange}
      columns={columns}
      data={targets}
      getRowId={coverageTargetId}
      isLoading={isLoading}
      emptyState={emptyState}
      minWidth={560}
    />
  );
}
