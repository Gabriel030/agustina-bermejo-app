import { useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { CalendarDays } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { DataTable } from '@/components/table/DataTable';
import { Button } from '@/components/ui/button';
import { CoverageAccessDenied } from '@/features/academic-structure/components/CoverageAccessDenied';
import { CoverageLoadError } from '@/features/academic-structure/components/CoverageLoadError';
import { PreceptorReplacementActionDialog } from '@/features/academic-structure/components/PreceptorReplacementActionDialog';
import { PreceptorReplacementCards } from '@/features/academic-structure/components/PreceptorReplacementCards';
import { PreceptorReplacementCreateDialog } from '@/features/academic-structure/components/PreceptorReplacementCreateDialog';
import { useMediaQuery } from '@/hooks/useMediaQuery';
import { useRoleBasePath } from '@/features/academic-structure/hooks/useRoleBasePath';
import { usePreceptorReplacements } from '@/features/academic-structure/hooks/usePreceptorReplacements';
import { pluralize } from '@/features/academic-structure/lib/preceptorCoverage';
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
const ACCESS_DENIED_DESCRIPTION =
  'Reasignar y crear reemplazos requiere el permiso de cobertura de preceptores. El Subdirector no accede a esta pantalla.';

const EMPTY_STATE_BY_GROUP = {
  CURRENT: { title: 'No hay reemplazos vigentes', description: 'Cuando un reemplazo esté en curso, aparece acá.' },
  UPCOMING: { title: 'No hay reemplazos próximos', description: 'Los reemplazos que todavía no empezaron aparecen acá.' },
  PAST: { title: 'No hay reemplazos vencidos o finalizados', description: 'Los reemplazos que terminaron aparecen acá.' },
};

function groupFromParam(value) {
  return REPLACEMENT_GROUP_FILTERS.some((filter) => filter.value === value) ? value : REPLACEMENT_DEFAULT_GROUP;
}

function ReplacementsLoading() {
  return (
    <div role="status" aria-busy="true" aria-label="Cargando reemplazos" className="flex flex-col gap-3.5 p-4">
      <Skeleton className="h-4 w-2/5" />
      <Skeleton className="h-9 w-full" />
      <Skeleton className="h-9 w-full" />
      <p className="text-size-13 text-ink-soft">Cargando reemplazos…</p>
    </div>
  );
}

function ReplacementStatusCell({ coverage }) {
  const status = replacementStatus(coverage);
  return <StatusPill tone={status.tone}>{status.text}</StatusPill>;
}

function AssignmentsCell({ coverage }) {
  const names = replacementCommissionNames(coverage);
  return (
    <div className="flex flex-col gap-0.5">
      <span className="text-size-13 font-semibold tabular-nums text-ink">
        {names.length} {pluralize(names.length, 'asignación', 'asignaciones')}
      </span>
      <span className="text-size-12 text-ink-soft">{names.join(' · ')}</span>
    </div>
  );
}

export function PreceptorReplacementsPanel() {
  const basePath = useRoleBasePath();
  const [searchParams, setSearchParams] = useSearchParams();
  const group = groupFromParam(searchParams.get(GROUP_PARAM));
  const [pendingAction, setPendingAction] = useState(null);
  const [creating, setCreating] = useState(false);
  const replacementsQuery = usePreceptorReplacements();
  const cardLayout = useMediaQuery('(max-width: 1023px)');

  if (replacementsQuery.error?.status === 403) {
    return <CoverageAccessDenied homePath={`${basePath}/inicio`} description={ACCESS_DENIED_DESCRIPTION} />;
  }

  const coverages = replacementsQuery.data ?? [];
  const counts = replacementGroupCounts(coverages);
  const rows = replacementsInGroup(coverages, group);
  const isEmptyList = replacementsQuery.isSuccess && coverages.length === 0;
  const hasCoverages = replacementsQuery.isSuccess && coverages.length > 0;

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
      id: 'assignments',
      header: 'Asignaciones',
      cell: ({ row }) => <AssignmentsCell coverage={row.original} />,
      enableSorting: false,
    },
    {
      id: 'startsOn',
      header: 'Desde',
      cell: ({ row }) => <span className="text-size-13 tabular-nums text-ink-soft">{formatIsoDate(row.original.startsOn)}</span>,
      enableSorting: false,
    },
    {
      id: 'endsOn',
      header: 'Hasta',
      cell: ({ row }) => <span className="text-size-13 tabular-nums text-ink-soft">{formatIsoDate(row.original.endsOn)}</span>,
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
          <Button type="button" variant="outline" className="min-h-11" onClick={() => setPendingAction({ coverage: row.original, action })}>
            {REPLACEMENT_ACTION_LABELS[action]}
          </Button>
        );
      },
      enableSorting: false,
      meta: { cardAction: true },
    },
  ];

  const newReplacementButton = (
    <Button type="button" variant="primary" className="min-h-11 w-full md:w-auto" onClick={() => setCreating(true)}>
      Nuevo reemplazo
    </Button>
  );

  let body;
  if (replacementsQuery.isError) {
    body = <CoverageLoadError title="No pudimos cargar los reemplazos" onRetry={replacementsQuery.refetch} />;
  } else if (replacementsQuery.isLoading) {
    body = <ReplacementsLoading />;
  } else if (!hasCoverages) {
    body = (
      <EmptyState
        icon={<CalendarDays className="size-6 text-ink-soft" aria-hidden="true" />}
        title="Todavía no hay reemplazos"
        description="Creá uno cuando un titular activo se ausente."
        action={newReplacementButton}
      />
    );
  } else {
    body = (
      <>
        <KpiSegmentedGroup label="Filtrar reemplazos por estado">
          {REPLACEMENT_GROUP_FILTERS.map((filter) => (
            <KpiFilterChip
              key={filter.value}
              variant="segmented"
              label={filter.label}
              count={counts[filter.value]}
              pressed={group === filter.value}
              onClick={() => changeGroup(filter.value)}
            />
          ))}
        </KpiSegmentedGroup>
        {cardLayout ? (
          rows.length > 0 ? (
            <PreceptorReplacementCards coverages={rows} onAction={setPendingAction} />
          ) : (
            <EmptyState {...EMPTY_STATE_BY_GROUP[group]} />
          )
        ) : (
          <DataTable
            columns={columns}
            data={rows}
            getRowId={(row) => String(row.id)}
            emptyState={<EmptyState {...EMPTY_STATE_BY_GROUP[group]} />}
            minWidth={640}
          />
        )}
        <p className="text-size-12 tabular-nums text-ink-soft">
          Mostrando {rows.length} de {coverages.length}
        </p>
      </>
    );
  }

  return (
    <div className="flex flex-col gap-4">
      {!isEmptyList && <div className="flex justify-end">{newReplacementButton}</div>}
      {body}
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
