import { createContext, useContext, useMemo } from 'react';
import { DataTable } from '@/components/table/DataTable';
import { EmptyState } from '@/components/EmptyState';
import { PlanVersionActions } from '@/features/academic-structure/components/plan-versions/PlanVersionActions';
import { PlanVersionStatusCell } from '@/features/academic-structure/components/plan-versions/PlanVersionStatusCell';
import { describeGraduationDeadline, describeValidity } from '@/features/academic-structure/lib/curriculumPlans';

const PlanVersionsContext = createContext({ today: null, actions: {} });

function StatusCell({ plan }) {
  const { today } = useContext(PlanVersionsContext);
  return <PlanVersionStatusCell plan={plan} today={today} />;
}

function ActionsCell({ plan }) {
  const { actions } = useContext(PlanVersionsContext);
  return (
    <div className="flex flex-wrap items-start justify-end gap-2 whitespace-normal">
      <PlanVersionActions plan={plan} subjectCount={plan.subjectCount} {...actions} />
    </div>
  );
}

const COLUMNS = [
  {
    id: 'version',
    header: 'Versión',
    enableSorting: false,
    meta: { cardTitle: true, headerClassName: 'w-[22%]' },
    cell: ({ row }) => (
      <div className="whitespace-normal">
        <span className="block font-semibold text-ink">{row.original.name}</span>
        <span className="text-size-12 text-ink-faint">v{row.original.versionNumber}</span>
      </div>
    ),
  },
  {
    id: 'status',
    header: 'Estado',
    enableSorting: false,
    meta: { headerClassName: 'w-[16%]' },
    cell: ({ row }) => <StatusCell plan={row.original} />,
  },
  {
    id: 'validity',
    header: 'Vigencia',
    enableSorting: false,
    meta: { headerClassName: 'w-[17%]' },
    cell: ({ row }) => <span className="whitespace-normal tabular-nums">{describeValidity(row.original)}</span>,
  },
  {
    id: 'graduationDeadline',
    header: 'Límite de egreso',
    enableSorting: false,
    meta: { headerClassName: 'w-[11%]' },
    cell: ({ row }) => <span className="whitespace-normal tabular-nums">{describeGraduationDeadline(row.original)}</span>,
  },
  {
    id: 'subjects',
    header: 'Materias',
    enableSorting: false,
    meta: { headerClassName: 'w-[8%]' },
    cell: ({ row }) => (
      <span className="whitespace-normal tabular-nums">
        {row.original.subjectCount}
        {row.original.subjectCount === 0 && <span className="block text-size-12 text-ink-faint">Sin materias</span>}
      </span>
    ),
  },
  {
    id: 'actions',
    header: '',
    enableSorting: false,
    meta: { headerClassName: 'w-[26%]' },
    cell: ({ row }) => <ActionsCell plan={row.original} />,
  },
];

export function PlanVersionsTable({ plans, today, actions }) {
  const context = useMemo(() => ({ today, actions }), [today, actions]);
  return (
    <PlanVersionsContext.Provider value={context}>
      <DataTable
        columns={COLUMNS}
        data={plans}
        getRowId={(plan) => String(plan.id)}
        minWidth={760}
        emptyState={<EmptyState title="Esta carrera todavía no tiene versiones" />}
      />
    </PlanVersionsContext.Provider>
  );
}
