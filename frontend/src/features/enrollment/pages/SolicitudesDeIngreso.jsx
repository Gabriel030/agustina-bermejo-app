import { useMemo, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { Info } from 'lucide-react';
import { PageContainer } from '@/components/PageContainer';
import { StatusPill } from '@/components/StatusPill';
import { EmptyState } from '@/components/EmptyState';
import { Button } from '@/components/ui/button';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Tooltip, TooltipContent, TooltipProvider, TooltipTrigger } from '@/components/ui/tooltip';
import { useReviewBasePath } from '@/features/enrollment/hooks/useReviewBasePath';
import {
  HISTORY_PAGE_SIZE,
  useApplicationHistory,
  usePendingApplications,
} from '@/features/enrollment/hooks/useApplicationReview';
import {
  APPLICATION_REVIEW_PATH,
  APPLICATION_STATUS,
  HISTORY_STATUS_OPTIONS,
  cohortLabel,
  documentationFilterValue,
  documentationLabel,
} from '@/features/enrollment/lib/applicationReview';
import { formatearFecha } from '@/lib/comisiones';
import { ageLabel } from '@/lib/aprobaciones';

function StudentCell({ application }) {
  return (
    <div className="flex min-w-0 flex-col items-start gap-0.5 whitespace-normal">
      <span className="font-heading text-size-14 font-semibold leading-tight text-ink">{application.studentFullName ?? '—'}</span>
      {application.studentEmail && <span className="text-size-12 text-ink-faint">{application.studentEmail}</span>}
    </div>
  );
}

function ProgramCell({ application }) {
  const cohort = cohortLabel(application.programCohortName);
  return (
    <div className="flex min-w-0 flex-col items-start gap-0.5 whitespace-normal">
      <span className="text-size-13 text-ink">{application.programName}</span>
      {cohort && <span className="text-size-12 text-ink-faint">{cohort}</span>}
    </div>
  );
}

function RequestedCell({ application }) {
  const age = ageLabel(application.requestedAt);
  return (
    <div className="flex flex-col items-start gap-0.5">
      <span className="text-size-13 text-ink">{formatearFecha(application.requestedAt) ?? '—'}</span>
      {age && <span className="text-size-12 text-ink-faint">{age}</span>}
    </div>
  );
}

function ReviewCell({ application, basePath }) {
  return (
    <Button asChild variant="outline" className="min-h-11 px-4 font-bold max-md:w-full">
      <Link
        to={`${basePath}/${APPLICATION_REVIEW_PATH}/${application.id}`}
        aria-label={`Revisar la solicitud de ${application.studentFullName ?? 'la persona'}`}
      >
        Revisar
      </Link>
    </Button>
  );
}

function buildColumns({ basePath, history }) {
  const sortable = !history;
  const student = {
    id: 'student',
    header: 'Persona',
    accessorFn: (application) => application.studentFullName ?? '',
    enableSorting: sortable,
    meta: { stickyStart: true, cardTitle: true, headerClassName: 'min-w-[200px]', filterable: !history, filterType: 'text', filterTitle: 'persona' },
    cell: ({ row }) => <StudentCell application={row.original} />,
  };
  const dni = {
    id: 'dni',
    header: 'DNI',
    accessorFn: (application) => application.studentDni ?? '',
    enableSorting: sortable,
    cell: ({ row }) => <span className="font-mono text-size-13 text-ink-soft">{row.original.studentDni ?? '—'}</span>,
  };
  const program = {
    id: 'program',
    header: 'Carrera',
    accessorFn: (application) => application.programName,
    enableSorting: sortable,
    meta: { filterable: !history, filterTitle: 'carrera' },
    cell: ({ row }) => <ProgramCell application={row.original} />,
  };
  const requested = {
    id: 'requestedAt',
    header: 'Presentada',
    accessorFn: (application) => application.requestedAt,
    enableSorting: sortable,
    meta: { headerClassName: 'whitespace-nowrap' },
    cell: ({ row }) => <RequestedCell application={row.original} />,
  };
  const review = {
    id: 'review',
    header: '',
    enableSorting: false,
    meta: { cardAction: true },
    cell: ({ row }) => <ReviewCell application={row.original} basePath={basePath} />,
  };
  if (history) {
    return [
      student,
      dni,
      program,
      requested,
      {
        id: 'status',
        header: 'Estado',
        accessorFn: (application) => application.status,
        enableSorting: false,
        meta: { filterable: true, filterAlways: true, filterSingle: true, filterTitle: 'estado' },
        cell: ({ row }) => {
          const status = APPLICATION_STATUS[row.original.status] ?? { label: row.original.status, tone: 'neutral' };
          return <StatusPill tone={status.tone}>{status.label}</StatusPill>;
        },
      },
      {
        id: 'decidedBy',
        header: 'Resuelta por',
        accessorFn: (application) => application.decidedByName ?? '',
        enableSorting: false,
        cell: ({ row }) => (
          <div className="flex flex-col items-start gap-0.5">
            <span className="text-size-13 text-ink">{row.original.decidedByName ?? '—'}</span>
            {row.original.decidedAt && (
              <span className="text-size-12 text-ink-faint">{formatearFecha(row.original.decidedAt)}</span>
            )}
          </div>
        ),
      },
      review,
    ];
  }
  return [
    student,
    dni,
    program,
    requested,
    {
      id: 'documentation',
      header: 'Documentación',
      accessorFn: (application) => documentationFilterValue(application.documentation),
      enableSorting: true,
      meta: { filterable: true, filterTitle: 'documentación' },
      cell: ({ row }) => (
        <StatusPill tone={row.original.documentation?.complete ? 'success' : 'warning'}>
          {documentationLabel(row.original.documentation)}
        </StatusPill>
      ),
    },
    review,
  ];
}

const REVIEW_TABS = [
  { id: 'pendientes', label: 'Pendientes' },
  { id: 'historial', label: 'Historial' },
];

const HISTORY_STATUS_FACETS = {
  status: HISTORY_STATUS_OPTIONS.filter((option) => option.value !== 'ALL').map((option) => ({ value: option.value, label: option.label })),
};

function matchesSearch(application, term) {
  const needle = term.trim().toLowerCase();
  if (!needle) return true;
  return [application.studentFullName, application.studentDni, application.studentEmail]
    .filter(Boolean)
    .some((value) => String(value).toLowerCase().includes(needle));
}

function PendingList({ basePath }) {
  const navigate = useNavigate();
  const pending = usePendingApplications();
  const [search, setSearch] = useState('');
  const columns = useMemo(() => buildColumns({ basePath, history: false }), [basePath]);
  const [params, setParams] = useSearchParams();
  const programId = params.get('programId');
  const all = useMemo(
    () => (pending.data ?? []).filter((application) => !programId || String(application.programId) === programId),
    [pending.data, programId],
  );
  const visible = useMemo(() => all.filter((application) => matchesSearch(application, search)), [all, search]);

  if (pending.isError && pending.error?.status === 403) {
    return <LoadErrorState bare distinguishForbidden error={pending.error} resource="las solicitudes" />;
  }

  return (
    <div className="flex flex-col gap-3">
      <TableToolbar
        search={search}
        onSearchChange={setSearch}
        searchLabel="Buscar solicitudes"
        searchPlaceholder="Buscar por nombre o DNI"
      />
      {programId && (
        <p className="text-size-13 text-ink-faint">
          Mostrás solo las solicitudes de una carrera.{' '}
          <Button type="button" variant="link" className="min-h-11" onClick={() => setParams({}, { replace: true })}>
            Ver todas
          </Button>
        </p>
      )}
      <DataTable
        columns={columns}
        data={pending.isLoading || pending.isError ? pending.data : visible}
        getRowId={(application) => String(application.id)}
        initialSorting={[{ id: 'requestedAt', desc: false }]}
        minWidth={860}
        caption="Solicitudes de ingreso pendientes"
        isLoading={pending.isLoading}
        isError={pending.isError}
        onRetry={pending.refetch}
        errorMessage="No pudimos cargar las solicitudes"
        onRowClick={(application) => navigate(`${basePath}/${APPLICATION_REVIEW_PATH}/${application.id}`)}
        emptyState={
          search.trim() ? (
            <EmptyState
              variant="filtered"
              title="Ninguna solicitud coincide"
              description="Probá con otro nombre o DNI."
              action={
                <Button type="button" variant="outline" className="min-h-11" onClick={() => setSearch('')}>
                  Limpiar búsqueda
                </Button>
              }
            />
          ) : (
            <EmptyState
              title="No hay solicitudes por revisar"
              description="Cuando alguien pida inscribirse a una carrera, la vas a ver acá y en tus notificaciones."
            />
          )
        }
      />
    </div>
  );
}

function HistoryList({ basePath }) {
  const navigate = useNavigate();
  const [search, setSearch] = useState('');
  const [status, setStatus] = useState('ALL');
  const [page, setPage] = useState(1);
  const history = useApplicationHistory({ status, search: search.trim(), page: page - 1 });
  const columns = useMemo(() => buildColumns({ basePath, history: true }), [basePath]);

  function clearHistoryFilters() {
    setSearch('');
    setStatus('ALL');
    setPage(1);
  }

  const items = history.data?.items;
  const totalPages = Math.max(1, Math.ceil((history.data?.totalElements ?? 0) / HISTORY_PAGE_SIZE));
  const isFiltered = Boolean(search.trim()) || status !== 'ALL';
  const emptyState = isFiltered ? (
    <EmptyState
      variant="filtered"
      title="Ninguna solicitud coincide"
      description="Probá con otro nombre, DNI o estado."
      action={
        <Button type="button" variant="outline" className="min-h-11" onClick={clearHistoryFilters}>
          Quitar filtros
        </Button>
      }
    />
  ) : (
    <EmptyState title="Todavía no hay solicitudes resueltas" description="Las aprobadas, rechazadas y vencidas quedan acá." />
  );

  if (history.isError && history.error?.status === 403) {
    return <LoadErrorState bare distinguishForbidden error={history.error} resource="el historial" />;
  }

  return (
    <div className="flex flex-col gap-3">
      <TableToolbar
        search={search}
        onSearchChange={(value) => {
          setSearch(value);
          setPage(1);
        }}
        searchLabel="Buscar en el historial"
        searchPlaceholder="Buscar por nombre o DNI"
      />
      <DataTable
        manual
        columns={columns}
        data={items}
        getRowId={(application) => String(application.id)}
        minWidth={940}
        caption="Historial de solicitudes de ingreso"
        isLoading={history.isLoading}
        isFetching={history.isFetching && !history.isLoading}
        isError={history.isError}
        onRetry={history.refetch}
        errorMessage="No pudimos cargar el historial"
        columnFilters={status === 'ALL' ? [] : [{ id: 'status', value: [status] }]}
        onColumnFiltersChange={(filters) => setStatus(filters.find((filter) => filter.id === 'status')?.value?.[0] ?? 'ALL')}
        sorting={[]}
        onSortingChange={() => {}}
        facets={HISTORY_STATUS_FACETS}
        pagination={{ page, totalPages, totalCount: history.data?.totalElements ?? 0 }}
        onPageChange={setPage}
        onRowClick={(application) => navigate(`${basePath}/${APPLICATION_REVIEW_PATH}/${application.id}`)}
        emptyState={emptyState}
        filteredEmptyState={emptyState}
      />
    </div>
  );
}

function ReviewSubtitle() {
  return (
    <span className="inline-flex items-center gap-1">
      Personas que piden inscribirse a una carrera
      <TooltipProvider>
        <Tooltip>
          <TooltipTrigger asChild>
            <Button type="button" variant="subtle" className="size-11" aria-label="Qué pasa al aprobar una solicitud">
              <Info className="size-4" aria-hidden="true" />
            </Button>
          </TooltipTrigger>
          <TooltipContent className="max-w-60">
            Al aprobar se genera su matrícula de ingreso y obtiene acceso como alumno.
          </TooltipContent>
        </Tooltip>
      </TooltipProvider>
    </span>
  );
}

export function SolicitudesDeIngreso() {
  const basePath = useReviewBasePath();
  const [params, setParams] = useSearchParams();
  const tab = params.get('tab') === 'historial' ? 'historial' : 'pendientes';
  const pending = usePendingApplications();
  const resolved = useApplicationHistory({ status: 'ALL', search: '', page: 0 });
  const counts = { pendientes: pending.data?.length, historial: resolved.data?.totalElements };

  return (
    <PageContainer title="Solicitudes de ingreso" description={<ReviewSubtitle />}>
      <KpiSegmentedGroup label="Ver solicitudes">
        {REVIEW_TABS.map((option) => (
          <KpiFilterChip
            key={option.id}
            variant="segmented"
            label={option.label}
            count={counts[option.id] ?? '–'}
            pressed={tab === option.id}
            onClick={() => setParams(option.id === 'historial' ? { tab: 'historial' } : {}, { replace: true })}
          />
        ))}
      </KpiSegmentedGroup>
      {tab === 'pendientes' ? <PendingList basePath={basePath} /> : <HistoryList basePath={basePath} />}
    </PageContainer>
  );
}
