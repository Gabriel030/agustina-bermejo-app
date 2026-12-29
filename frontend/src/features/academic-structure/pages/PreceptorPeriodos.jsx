import { useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { CircleCheck, Lock, Plus } from 'lucide-react';
import { PageContainer } from '@/components/PageContainer';
import { EmptyState } from '@/components/EmptyState';
import { StatusPill } from '@/components/StatusPill';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { countActiveFilters } from '@/components/table/filterState';
import { Button } from '@/components/ui/button';
import { TermActionDialog } from '@/features/academic-structure/components/TermActionDialog';
import { TermRowActions } from '@/features/academic-structure/components/TermRowActions';
import { useRoleBasePath } from '@/features/academic-structure/hooks/useRoleBasePath';
import { useAllTerms } from '@/features/academic-structure/hooks/useTerms';
import {
  TERM_PHASE_LABELS,
  dateOnly,
  enrollmentModeOf,
  enrollmentWindowLabel,
  formatTermDate,
  termPhaseOf,
  termTypeLabel,
} from '@/features/academic-structure/lib/terms';
import { useCan } from '@/hooks/useCan';

const PHASE_PILLS = {
  current: { tone: 'success', icon: CircleCheck },
  upcoming: { tone: 'accent', icon: null },
  closed: { tone: 'neutral', icon: Lock },
};

const ENROLLMENT_PILLS = {
  manualOpen: { tone: 'success', label: 'Abierta (manual)', icon: CircleCheck },
  manualClosed: { tone: 'neutral', label: 'Cerrada', icon: null },
  window: { tone: 'accent', label: 'Según ventana', icon: null },
};

function CreateTermButton({ onClick, variant = 'primary' }) {
  return (
    <Button type="button" variant={variant} onClick={onClick}>
      <Plus />
      Nuevo período
    </Button>
  );
}

function buildColumns(onEdit, onAction) {
  return [
    {
      id: 'description',
      header: 'Período',
      accessorFn: (term) => `${term.description ?? ''} ${term.year}`,
      meta: { cardTitle: true, filterable: true, filterType: 'text', filterTitle: 'Período' },
      cell: ({ row }) => (
        <div className="flex flex-col">
          <span className="font-semibold text-ink">{row.original.description}</span>
          <span className="text-size-12 text-ink-faint">{row.original.year}</span>
        </div>
      ),
    },
    {
      id: 'type',
      header: 'Tipo',
      accessorKey: 'type',
      meta: { filterable: true, filterTitle: 'Tipo', filterLabel: termTypeLabel },
      cell: ({ row }) => <StatusPill tone="neutral">{termTypeLabel(row.original.type)}</StatusPill>,
    },
    {
      id: 'dates',
      header: 'Fechas',
      accessorFn: (term) => dateOnly(term.startDate),
      meta: { filterable: true, filterType: 'range', rangeKind: 'date', filterTitle: 'Fechas' },
      cell: ({ row }) => `${formatTermDate(row.original.startDate)} → ${formatTermDate(row.original.endDate)}`,
    },
    {
      id: 'status',
      header: 'Estado',
      accessorFn: (term) => TERM_PHASE_LABELS[termPhaseOf(term)],
      meta: { filterable: true, filterTitle: 'Estado' },
      cell: ({ row }) => {
        const phase = termPhaseOf(row.original);
        const pill = PHASE_PILLS[phase];
        return (
          <StatusPill tone={pill.tone} icon={pill.icon}>
            {TERM_PHASE_LABELS[phase]}
          </StatusPill>
        );
      },
    },
    {
      id: 'enrollment',
      header: 'Inscripción',
      accessorFn: (term) => ENROLLMENT_PILLS[enrollmentModeOf(term)].label,
      meta: { filterable: true, filterTitle: 'Inscripción' },
      cell: ({ row }) => {
        const pill = ENROLLMENT_PILLS[enrollmentModeOf(row.original)];
        const window = enrollmentWindowLabel(row.original);
        return (
          <div className="flex flex-col items-start gap-1">
            <StatusPill tone={pill.tone} icon={pill.icon}>
              {pill.label}
            </StatusPill>
            {window && <span className="text-size-12 text-ink-faint">{window}</span>}
          </div>
        );
      },
    },
    {
      id: 'actions',
      header: '',
      enableSorting: false,
      meta: { align: 'right' },
      cell: ({ row }) => <TermRowActions term={row.original} onEdit={onEdit} onAction={onAction} />,
    },
  ];
}

export function PreceptorPeriodos() {
  const navigate = useNavigate();
  const basePath = useRoleBasePath();
  const canManageTerms = useCan('academicstructure.manage_terms');
  const { data: terms, isLoading, isError, refetch } = useAllTerms();
  const [pending, setPending] = useState(null);
  const [query, setQuery] = useState('');
  const [columnFilters, setColumnFilters] = useState([]);

  const sortedTerms = useMemo(
    () => terms && [...terms].sort((a, b) => b.year - a.year || b.startDate.localeCompare(a.startDate)),
    [terms],
  );
  const needle = query.trim().toLowerCase();
  const rows = useMemo(
    () => sortedTerms?.filter((term) => `${term.description ?? ''} ${term.year}`.toLowerCase().includes(needle)),
    [sortedTerms, needle],
  );
  const activeFilters = countActiveFilters(columnFilters) + (needle ? 1 : 0);

  const columns = useMemo(
    () =>
      buildColumns(
        (term) => navigate(`${basePath}/periodos/${term.id}/editar`),
        (term, action) => setPending({ term, action }),
      ),
    [navigate, basePath],
  );

  function clearFilters() {
    setQuery('');
    setColumnFilters([]);
  }

  return (
    <PageContainer
      title="Períodos"
      description="Calendario de cursada e inscripción."
      action={<CreateTermButton onClick={() => navigate(`${basePath}/periodos/nuevo`)} />}
    >
      <div className="flex flex-col gap-3">
        <TableToolbar
          search={query}
          onSearchChange={setQuery}
          searchLabel="Buscar por período"
          searchPlaceholder="Buscar por período"
          activeFilters={activeFilters}
          onClearFilters={clearFilters}
        />
        <DataTable
          compact
          columns={columns}
          data={rows}
          onRowClick={canManageTerms ? (term) => navigate(`${basePath}/periodos/${term.id}/editar`) : undefined}
          getRowId={(term) => String(term.id)}
          isLoading={isLoading}
          isError={isError}
          onRetry={refetch}
          errorMessage="No pudimos cargar los períodos."
          caption="Períodos"
          minWidth={900}
          columnFilters={columnFilters}
          onColumnFiltersChange={setColumnFilters}
          emptyState={
            activeFilters > 0 ? (
              <EmptyState variant="filtered" title="Ningún período coincide" description="Probá con otra búsqueda o quitá los filtros." onClearFilters={clearFilters} />
            ) : (
              <EmptyState
                title="Todavía no hay períodos lectivos"
                description="Creá el primero para poder abrir la inscripción y armar las comisiones."
                action={<CreateTermButton variant="outline" onClick={() => navigate(`${basePath}/periodos/nuevo`)} />}
              />
            )
          }
        />
      </div>
      {pending && <TermActionDialog term={pending.term} action={pending.action} onClose={() => setPending(null)} />}
    </PageContainer>
  );
}
