import { CircleAlert, Clock } from 'lucide-react';
import { SectionCode } from '@/components/SectionCode';
import { Button } from '@/components/ui/button';
import { DataTable } from '@/components/table/DataTable';
import { StatusPill } from '@/components/StatusPill';
import { Checkbox } from '@/components/ui/checkbox';
import { useMediaQuery } from '@/hooks/useMediaQuery';
import {
  COVERAGE_KIND_OPTIONS,
  coverageKindLabel,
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

function PreceptorCell({ target }) {
  const names = previousHolderNames(target);
  const withdrawnOn = latestWithdrawalDate(target);
  const previous = names.length ? `Antes: ${names.join(', ')}${withdrawnOn ? ` · baja ${formatWithdrawalDay(withdrawnOn)}` : ''}` : null;
  return (
    <div className="flex flex-col gap-0.5">
      <span className="text-size-14 font-semibold text-danger">Sin asignar</span>
      {previous && <span className="text-size-12 text-ink-soft">{previous}</span>}
    </div>
  );
}

function CoveragePill({ target }) {
  if (target.status === 'WITH_ACTIVE_REPLACEMENT') {
    return (
      <StatusPill tone="accent" icon={Clock}>
        Con reemplazo vigente
      </StatusPill>
    );
  }
  return (
    <StatusPill tone="danger" icon={CircleAlert}>
      Sin preceptor activo
    </StatusPill>
  );
}

export function CoverageTargetsTable({ targets, isLoading, selection, onToggleTarget, onToggleAllOnPage, onAssign, emptyState, pagination, onPageChange, columnFilters, onColumnFiltersChange }) {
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
      header: 'Comisión',
      accessorKey: 'name',
      cell: ({ row }) => <TargetNameCell target={row.original} selection={selection} onToggleTarget={onToggleTarget} />,
      meta: { cardTitle: true },
    },
    {
      id: 'kind',
      header: 'Tipo',
      accessorKey: 'kind',
      enableSorting: false,
      cell: ({ row }) => <StatusPill tone="neutral">{coverageKindLabel(row.original.kind)}</StatusPill>,
      meta: { filterable: true, filterOptions: COVERAGE_KIND_OPTIONS, cardBlock: true },
    },
    {
      id: 'students',
      header: 'Alumnos',
      accessorKey: 'studentCount',
      cell: ({ row }) => <span className="text-size-14 tabular-nums text-ink">{row.original.studentCount ?? '—'}</span>,
      meta: { cardBlock: true },
    },
    {
      id: 'holder',
      header: 'Preceptor',
      cell: ({ row }) => <PreceptorCell target={row.original} />,
      enableSorting: false,
      meta: { cardBlock: true },
    },
    {
      id: 'coverage',
      header: 'Cobertura',
      cell: ({ row }) => <CoveragePill target={row.original} />,
      enableSorting: false,
      meta: { cardBlock: true },
    },
    {
      id: 'assign',
      header: '',
      enableSorting: false,
      cell: ({ row }) =>
        isSelectableTarget(row.original) ? (
          <Button type="button" variant="secondary" size="sm" className="max-md:min-h-11" onClick={() => onAssign(row.original)}>
            Asignar preceptor
          </Button>
        ) : null,
      meta: { cardAction: true },
    },
  ];

  return (
    <DataTable
      pagination={pagination}
      onPageChange={onPageChange}
      columnFilters={columnFilters}
      onColumnFiltersChange={onColumnFiltersChange}
      columns={columns}
      data={targets}
      getRowId={coverageTargetId}
      isLoading={isLoading}
      emptyState={emptyState}
      minWidth={560}
    />
  );
}
