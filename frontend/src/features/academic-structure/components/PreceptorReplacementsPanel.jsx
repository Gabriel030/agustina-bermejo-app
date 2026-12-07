import { useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { EmptyState } from '@/components/EmptyState';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { LoadErrorState } from '@/components/LoadErrorState';
import { StatusPill } from '@/components/StatusPill';
import { DataTable } from '@/components/table/DataTable';
import { Button } from '@/components/ui/button';
import { CoverageAccessDenied } from '@/features/academic-structure/components/CoverageAccessDenied';
import { PreceptorReplacementActionDialog } from '@/features/academic-structure/components/PreceptorReplacementActionDialog';
import { PreceptorReplacementCreateDialog } from '@/features/academic-structure/components/PreceptorReplacementCreateDialog';
import { useRoleBasePath } from '@/features/academic-structure/hooks/useRoleBasePath';
import { usePreceptorReplacements } from '@/features/academic-structure/hooks/usePreceptorReplacements';
import {
  REPLACEMENT_ACTION_LABELS,
  REPLACEMENT_DEFAULT_GROUP,
  REPLACEMENT_GROUP_FILTERS,
  formatIsoDate,
  replacementActionFor,
  replacementCommissionNames,
  replacementGroupCounts,
  replacementStatus,
  replacementsInGroup,
} from '@/features/academic-structure/lib/preceptorReplacement';

const GROUP_PARAM = 'reemplazos';

const EMPTY_STATE_BY_GROUP = {
  CURRENT: { title: 'No hay reemplazos vigentes', description: 'Cuando un reemplazo esté en curso, aparece acá.' },
  UPCOMING: { title: 'No hay reemplazos próximos', description: 'Los reemplazos que todavía no empezaron aparecen acá.' },
  PAST: { title: 'No hay reemplazos vencidos o finalizados', description: 'Los reemplazos que terminaron aparecen acá.' },
};

function groupFromParam(value) {
  return REPLACEMENT_GROUP_FILTERS.some((filter) => filter.value === value) ? value : REPLACEMENT_DEFAULT_GROUP;
}

function ReplacementStatusCell({ coverage }) {
  const status = replacementStatus(coverage);
  return <StatusPill tone={status.tone}>{status.text}</StatusPill>;
}

export function PreceptorReplacementsPanel() {
  const basePath = useRoleBasePath();
  const [searchParams, setSearchParams] = useSearchParams();
  const group = groupFromParam(searchParams.get(GROUP_PARAM));
  const [pendingAction, setPendingAction] = useState(null);
  const [creating, setCreating] = useState(false);
  const replacementsQuery = usePreceptorReplacements();

  if (replacementsQuery.error?.status === 403) {
    return <CoverageAccessDenied homePath={`${basePath}/inicio`} />;
  }

  const coverages = replacementsQuery.data ?? [];
  const counts = replacementGroupCounts(coverages);
  const rows = replacementsInGroup(coverages, group);

  function changeGroup(value) {
    setSearchParams((previous) => {
      const params = new URLSearchParams(previous);
      if (value === REPLACEMENT_DEFAULT_GROUP) params.delete(GROUP_PARAM);
      else params.set(GROUP_PARAM, value);
      return params;
    });
  }

  const columns = [
    {
      id: 'holder',
      header: 'Titular',
      accessorKey: 'holderName',
      cell: ({ row }) => <span className="text-size-14 font-semibold text-ink">{row.original.holderName}</span>,
      enableSorting: false,
      meta: { cardTitle: true },
    },
    {
      id: 'replacement',
      header: 'Reemplazante',
      accessorKey: 'replacementName',
      cell: ({ row }) => <span className="text-size-14 text-ink">{row.original.replacementName}</span>,
      enableSorting: false,
    },
    {
      id: 'commissions',
      header: 'Comisiones y cohortes',
      cell: ({ row }) => <span className="text-size-13 text-ink-soft">{replacementCommissionNames(row.original).join(' · ')}</span>,
      enableSorting: false,
    },
    {
      id: 'period',
      header: 'Desde · hasta',
      cell: ({ row }) => (
        <span className="text-size-13 tabular-nums text-ink-soft">
          {formatIsoDate(row.original.startsOn)} · {formatIsoDate(row.original.endsOn)}
        </span>
      ),
      enableSorting: false,
    },
    {
      id: 'status',
      header: 'Estado',
      cell: ({ row }) => <ReplacementStatusCell coverage={row.original} />,
      enableSorting: false,
    },
    {
      id: 'action',
      header: '',
      cell: ({ row }) => {
        const action = replacementActionFor(row.original);
        if (!action) return null;
        return (
          <Button type="button" variant="outline" size="sm" onClick={() => setPendingAction({ coverage: row.original, action })}>
            {REPLACEMENT_ACTION_LABELS[action]}
          </Button>
        );
      },
      enableSorting: false,
      meta: { cardAction: true },
    },
  ];

  const emptyState = <EmptyState {...EMPTY_STATE_BY_GROUP[group]} />;

  return (
    <div className="flex flex-col gap-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <KpiSegmentedGroup label="Filtrar reemplazos por estado">
          {REPLACEMENT_GROUP_FILTERS.map((filter) => (
            <KpiFilterChip
              key={filter.value}
              variant="segmented"
              label={filter.label}
              count={replacementsQuery.data ? counts[filter.value] : '–'}
              pressed={group === filter.value}
              onClick={() => changeGroup(filter.value)}
            />
          ))}
        </KpiSegmentedGroup>
        <Button type="button" variant="primary" className="min-h-11 w-full md:min-h-8 md:w-auto" onClick={() => setCreating(true)}>
          Nuevo reemplazo
        </Button>
      </div>
      {replacementsQuery.isError ? (
        <LoadErrorState bare error={replacementsQuery.error} onRetry={replacementsQuery.refetch} resource="los reemplazos" />
      ) : (
        <DataTable
          columns={columns}
          data={rows}
          getRowId={(row) => String(row.id)}
          isLoading={replacementsQuery.isLoading}
          emptyState={emptyState}
          minWidth={760}
        />
      )}
      {creating && <PreceptorReplacementCreateDialog onClose={() => setCreating(false)} />}
      {pendingAction && (
        <PreceptorReplacementActionDialog
          coverage={pendingAction.coverage}
          action={pendingAction.action}
          onClose={() => setPendingAction(null)}
        />
      )}
    </div>
  );
}
