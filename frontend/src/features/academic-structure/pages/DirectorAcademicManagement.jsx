import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { CheckCircle2, ClipboardList, GraduationCap, Layers, Plus, School, Users, XCircle } from 'lucide-react';
import { toast } from '@/components/ui/toast-store';
import { PageContainer } from '@/components/PageContainer';
import { StatCard } from '@/components/StatCard';
import { cn } from '@/lib/utils';
import { StatusPill } from '@/components/StatusPill';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { ModalMotivo } from '@/components/ModalMotivo';
import { Button } from '@/components/ui/button';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { countActiveFilters } from '@/components/table/filterState';
import { matchesSearch } from '@/lib/catalog';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { useSubjectBank } from '@/features/academic-structure/hooks/useSubjectBank';
import { useApproveSubject, useRejectSubject } from '@/features/academic-structure/hooks/useSubjects';
import { SUBJECT_STATUS_CONFIG } from '@/features/academic-structure/lib/subjectBank';

const SUBJECT_BANK_PATH = '/director/gestion-academica';
const NEW_SUBJECT_PATH = `${SUBJECT_BANK_PATH}/nueva`;
const APPROVALS_PATH = '/director/aprobaciones';
const OFFER_PATH = '/director/oferta-academica';
const CAREERS_PATH = `${OFFER_PATH}?tab=carreras`;
const OFFER_PERMISSION = 'academicstructure.manage_offering_cycle';
const PROGRAMS_PATH = `${SUBJECT_BANK_PATH}/carreras`;
const STATUS_PARAM = 'estado';
const ACTIVE_STATUS_VALUE = 'activas';
const ACTIVE_SUBJECTS_PATH = `${SUBJECT_BANK_PATH}?${STATUS_PARAM}=${ACTIVE_STATUS_VALUE}`;
const ACTIVE_STATUS_FILTERS = [{ id: 'status', value: [SUBJECT_STATUS_CONFIG.ACTIVE.label] }];

function singleProgramId(subject) {
  return subject.programLinks.length === 1 ? subject.programLinks[0].id : null;
}

function ProgramCell({ subject }) {
  const tone = subject.hasProgram ? 'text-ink-soft' : 'text-ink-faint';
  const className = cn('block min-w-40 max-w-72 whitespace-normal', tone);
  if (subject.programLinks.length < 2) return <span className={className}>{subject.programLabel}</span>;
  return (
    <span className={className}>
      {subject.programLinks.map((program, index) => (
        <span key={program.name}>
          {index > 0 && ', '}
          {program.id === null ? (
            program.name
          ) : (
            <Link to={`${PROGRAMS_PATH}/${program.id}`} className="inline-block font-semibold text-primary hover:underline pointer-coarse:min-h-11">
              {program.name}
            </Link>
          )}
        </span>
      ))}
    </span>
  );
}

function SummaryValue({ value, legend }) {
  return (
    <>
      <div className="font-heading text-size-26 font-bold leading-tight text-ink">{value}</div>
      <div className="text-size-12 text-ink-soft">{legend}</div>
    </>
  );
}

function SummaryCards({ bank }) {
  const activeSubjects = bank.rows.filter((row) => row.status === 'ACTIVE').length;
  const { cohorts } = bank;
  const { permissionCodes } = useMyPermissions();
  const canSeeOffer = Boolean(permissionCodes?.has(OFFER_PERMISSION));
  return (
    <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-5">
      <StatCard label="Carreras" icon={GraduationCap} to={canSeeOffer ? CAREERS_PATH : undefined} className="max-md:p-3">
        <SummaryValue value={bank.activeProgramsCount} legend="En la oferta" />
      </StatCard>
      <StatCard label="Materias" icon={Layers} to={ACTIVE_SUBJECTS_PATH} className="max-md:p-3">
        <SummaryValue value={activeSubjects} legend="En el banco" />
      </StatCard>
      <StatCard label="Para aprobar" icon={ClipboardList} to={APPROVALS_PATH} className="max-md:p-3">
        <SummaryValue value={bank.pendingCount} legend="Pendientes de decisión" />
      </StatCard>
      <StatCard label="Comisiones activas" icon={Users} to={canSeeOffer ? OFFER_PATH : undefined} className="max-md:p-3">
        <SummaryValue value={bank.activeSectionsCount ?? '—'} legend={`Ciclo ${new Date().getFullYear()}`} />
      </StatCard>
      <StatCard label="Cohortes" icon={School} className="max-md:p-3">
        <SummaryValue value={cohorts.count} legend={cohorts.sinceYear ? `Desde ${cohorts.sinceYear}` : 'Sin cohortes'} />
      </StatCard>
    </div>
  );
}

function buildColumns({ onApprove, onReject }) {
  return [
    {
      id: 'name',
      header: 'Materia',
      accessorFn: (row) => row.name,
      meta: { cardTitle: true, filterable: true, filterType: 'text', filterTitle: 'Materia' },
      cell: ({ row }) => (
        <div className="min-w-0">
          <span className="block truncate text-size-14 font-semibold text-ink">{row.original.name}</span>
          <span className="block font-mono text-size-12 text-ink-faint">{row.original.code}</span>
          {row.original.status === 'REJECTED' && row.original.rejectionReason && (
            <span className="block truncate text-size-12 text-danger">Motivo: {row.original.rejectionReason}</span>
          )}
        </div>
      ),
    },
    {
      id: 'status',
      header: 'Estado',
      accessorFn: (row) => row.statusLabel,
      meta: { filterable: true, filterTitle: 'Estado', cardBlock: true },
      cell: ({ row }) => {
        const config = SUBJECT_STATUS_CONFIG[row.original.status] ?? { label: row.original.statusLabel, tone: 'neutral' };
        return <StatusPill tone={config.tone}>{config.label}</StatusPill>;
      },
    },
    {
      id: 'program',
      header: 'Carrera',
      accessorFn: (row) => row.programLabel,
      meta: { filterable: true, filterTitle: 'Carrera', cardBlock: true },
      cell: ({ row }) => <ProgramCell subject={row.original} />,
    },
    {
      id: 'regime',
      header: 'Régimen',
      accessorFn: (row) => row.regimeLabel,
      meta: { filterable: true, filterTitle: 'Régimen', cardBlock: true },
      cell: ({ row }) => <span className="text-ink-soft">{row.original.regimeLabel}</span>,
    },
    {
      id: 'hours',
      header: 'Carga horaria',
      accessorFn: (row) => row.hours,
      meta: { align: 'right', cardBlock: true },
      cell: ({ row }) => <span className="tabular-nums text-ink-soft">{row.original.hours} h</span>,
    },
    {
      id: 'sections',
      header: 'Comisiones',
      accessorFn: (row) => row.sectionCount ?? 0,
      meta: { align: 'right', cardBlock: true },
      cell: ({ row }) => (
        <span className="tabular-nums text-ink-soft">{row.original.sectionCount ?? '—'}</span>
      ),
    },
    {
      id: 'actions',
      header: '',
      enableSorting: false,
      meta: { cardAction: true },
      cell: ({ row }) => (
        <div className="flex items-center justify-end gap-2">
          <Button variant="outline" size="sm" asChild>
            <Link to={`${SUBJECT_BANK_PATH}/${row.original.id}/programa`}>Programa</Link>
          </Button>
          {row.original.status === 'PENDING_APPROVAL' && (
            <>
              <Button
                variant="outline"
                size="sm"
                onClick={() => onReject(row.original.id)}
                className="text-danger hover:border-danger/50 hover:text-danger"
              >
                <XCircle className="mr-1.5 h-3.5 w-3.5" />
                Rechazar
              </Button>
              <Button variant="primary" size="sm" onClick={() => onApprove(row.original.id)}>
                <CheckCircle2 className="mr-1.5 h-3.5 w-3.5" />
                Aprobar
              </Button>
            </>
          )}
        </div>
      ),
    },
  ];
}

export function DirectorAcademicManagement() {
  const navigate = useNavigate();
  const bank = useSubjectBank();
  const approveSubject = useApproveSubject();
  const rejectSubject = useRejectSubject();
  const [search, setSearch] = useState('');
  const [searchParams, setSearchParams] = useSearchParams();
  const activeOnly = searchParams.get(STATUS_PARAM) === ACTIVE_STATUS_VALUE;
  const [columnFilters, setColumnFilters] = useState(() => (activeOnly ? ACTIVE_STATUS_FILTERS : []));
  const [appliedActiveOnly, setAppliedActiveOnly] = useState(activeOnly);
  const bankHeading = useRef(null);
  if (activeOnly !== appliedActiveOnly) {
    setAppliedActiveOnly(activeOnly);
    if (activeOnly) setColumnFilters(ACTIVE_STATUS_FILTERS);
  }
  useEffect(() => {
    if (activeOnly) bankHeading.current?.scrollIntoView?.({ block: 'start' });
  }, [activeOnly]);

  function clearFilters() {
    setColumnFilters([]);
    if (activeOnly) setSearchParams({}, { replace: true });
  }
  const [subjectToReject, setSubjectToReject] = useState(null);

  const { mutateAsync: approve } = approveSubject;
  const handleApprove = useCallback(
    async (id) => {
      try {
        await approve(id);
        toast.success('Materia aprobada');
      } catch {
        toast.error('No se pudo aprobar la materia. Intentá de nuevo.');
      }
    },
    [approve],
  );

  async function handleReject(reason) {
    try {
      await rejectSubject.mutateAsync({ id: subjectToReject, reason });
      setSubjectToReject(null);
      toast.success('Materia rechazada');
    } catch {
      toast.error('No se pudo rechazar la materia. Intentá de nuevo.');
    }
  }

  const columns = useMemo(() => buildColumns({ onApprove: handleApprove, onReject: setSubjectToReject }), [handleApprove]);
  const rows = bank.rows.filter((row) => !search || matchesSearch(row.name, search) || matchesSearch(row.code, search));

  return (
    <PageContainer
      title="Gestión académica"
      description="Banco de materias de todas las carreras."
      action={
        <Button variant="primary" className="max-sm:w-full" onClick={() => navigate(NEW_SUBJECT_PATH)}>
          <Plus className="mr-1.5 h-4 w-4" />
          Nueva materia
        </Button>
      }
    >
      <SummaryCards bank={bank} />
      <section className="flex flex-col gap-3" aria-labelledby="subject-bank-heading">
        <h2 ref={bankHeading} id="subject-bank-heading" className="font-heading text-size-15 font-semibold text-ink">
          Banco de materias
        </h2>
        <TableToolbar
          search={search}
          onSearchChange={setSearch}
          searchLabel="Buscar materia"
          searchPlaceholder="Buscar materia o código"
          activeFilters={countActiveFilters(columnFilters)}
          onClearFilters={clearFilters}
        />
        {bank.isError ? (
          <LoadErrorState onRetry={bank.refetch} resource="las materias" bare />
        ) : (
          <DataTable
            columns={columns}
            data={rows}
            getRowId={(row) => String(row.id)}
            isRowClickable={(subject) => singleProgramId(subject) !== null}
            onRowClick={(subject) => navigate(`${PROGRAMS_PATH}/${singleProgramId(subject)}`)}
            isLoading={bank.isLoading}
            caption="Materias"
            minWidth={880}
            initialSorting={[{ id: 'name', desc: false }]}
            columnFilters={columnFilters}
            onColumnFiltersChange={setColumnFilters}
            emptyState={
              <EmptyState
                variant={search || columnFilters.length ? 'filtered' : 'initial'}
                title={search || columnFilters.length ? 'Ninguna materia coincide' : 'Todavía no hay materias'}
                description={search || columnFilters.length ? undefined : 'Creá la primera con «Nueva materia».'}
                className="py-8"
              />
            }
          />
        )}
      </section>
      <ModalMotivo
        open={subjectToReject !== null}
        onClose={() => setSubjectToReject(null)}
        onConfirmar={handleReject}
        confirmando={rejectSubject.isPending}
        requerido
      />
    </PageContainer>
  );
}
