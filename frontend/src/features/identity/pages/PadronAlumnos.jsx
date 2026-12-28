import { useEffect, useMemo, useState } from 'react';
import { useActiveRole } from '@/hooks/useActiveRole';
import { useCan } from '@/hooks/useCan';
import { useLocation, useNavigate, useSearchParams } from 'react-router-dom';
import { CalendarX, FileWarning, MailWarning, MessageSquareText, UserPlus } from 'lucide-react';
import { PageContainer } from '@/components/PageContainer';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { EmptyState } from '@/components/EmptyState';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { formatDate } from '@/lib/billing';
import { STANDARD_PAGE_SIZE } from '@/lib/pagination';
import { useAlumnos, useStudentCareerNames, useStudentCohortCodes } from '@/features/identity/hooks/useAlumnos';
import { useResendStudentInvitation, useResendStudentVerification } from '@/features/identity/hooks/useAccionesLegajo';
import { ACCOUNT_STATUS, awaitsInvitation } from '@/features/identity/lib/accountStatus';
import { ResetPasswordModal } from '@/features/identity/components/ResetPasswordModal';
import { useStaffProspects } from '@/features/identity/hooks/useProspectos';
import { missingDocumentsSummary } from '@/features/identity/lib/studentRegistration';

const TABS = [
  { id: 'activos', label: 'Activos', params: { status: 'ACTIVE', onboardingStatus: 'CONFIRMADO' } },
  { id: 'prospectos', label: 'Prospectos', params: { onboardingStatus: 'PROSPECTO' } },
  { id: 'bajas', label: 'Bajas', params: { status: 'DELETED' } },
];

const WITHOUT_COHORT = 'sin-cohorte';
const MISSING_DOCUMENTS = 'documentacion-pendiente';
const MAX_VISIBLE_ALERTS = 2;
const SORT_KEYS = { name: 'lastname', legajo: 'legajo' };


function fullName(person) {
  return `${person.apellido}, ${person.nombre}`;
}

function activeStudentAlerts(student) {
  const alerts = [];
  if (student.attendanceRisk === 'FREE') {
    alerts.push({ key: 'attendance', tone: 'danger', label: 'Libre por inasistencias' });
  } else if (student.attendanceRisk === 'NEAR_LIMIT') {
    alerts.push({ key: 'attendance', tone: 'warning', label: 'Asistencia en riesgo' });
  }
  if ((student.missingRequiredDocuments ?? []).length > 0) {
    alerts.push({
      key: 'documents',
      tone: 'warning',
      icon: FileWarning,
      label: 'Documentación pendiente',
      detail: missingDocumentsSummary(student.missingRequiredDocuments),
    });
  }
  if (awaitsInvitation(student)) {
    const account = ACCOUNT_STATUS[student.accountStatus];
    alerts.push({ key: 'account', tone: account.tone, label: account.label, detail: account.detail });
  } else if (student.emailVerified === false) {
    alerts.push({ key: 'email', tone: 'neutral', icon: MailWarning, label: 'Email sin verificar' });
  }
  return alerts;
}

function AlertPills({ alerts }) {
  if (alerts.length === 0) return <span className="text-size-13 text-ink-faint">Sin alertas</span>;
  const visible = alerts.slice(0, MAX_VISIBLE_ALERTS);
  const hidden = alerts.slice(MAX_VISIBLE_ALERTS);
  return (
    <div className="flex flex-wrap items-center gap-1.5">
      {visible.map((alert) => (
        <StatusPill key={alert.key} tone={alert.tone} icon={alert.icon}>
          <span title={alert.detail}>{alert.label}</span>
          {alert.detail && <span className="sr-only">. {alert.detail}</span>}
        </StatusPill>
      ))}
      {hidden.length > 0 && (
        <StatusPill tone="neutral">
          <span aria-hidden="true">+{hidden.length}</span>
          <span className="sr-only">{hidden.length === 1 ? ' alerta más: ' : ' alertas más: '}{hidden.map((alert) => alert.label).join(', ')}</span>
        </StatusPill>
      )}
    </div>
  );
}

function WithdrawnPills({ student }) {
  if (!student.withdrawnAt && !student.withdrawalReason) return <span className="text-size-13 text-ink-faint">—</span>;
  return (
    <div className="flex flex-wrap items-center gap-1.5">
      {student.withdrawnAt && (
        <StatusPill tone="neutral" icon={CalendarX}>Baja el {formatDate(student.withdrawnAt)}</StatusPill>
      )}
      {student.withdrawalReason && (
        <StatusPill tone="neutral" icon={MessageSquareText}>Motivo: {student.withdrawalReason}</StatusPill>
      )}
    </div>
  );
}

function NameCell({ person }) {
  return (
    <div className="flex min-w-0 flex-col whitespace-normal">
      <span className="font-heading text-size-14 font-semibold leading-tight text-ink">{fullName(person)}</span>
      <span className="break-all text-size-12 text-ink-faint">{person.email}</span>
    </div>
  );
}

function cohortText(student, missingCohortLabel) {
  const codes = student.cohortCodes ?? [];
  if (codes.length > 0) return codes.join(', ');
  return missingCohortLabel ?? '—';
}

function careerText(student) {
  const names = student.careerNames ?? [];
  return names.length > 0 ? names.join(', ') : '—';
}

function sortParamOf(sorting) {
  const [current] = sorting;
  const key = current ? SORT_KEYS[current.id] : undefined;
  return key ? `${key},${current.desc ? 'desc' : 'asc'}` : undefined;
}

function AlertsCell({ student, canResend, onResendInvitation, onResendVerification, pending }) {
  const invitation = awaitsInvitation(student);
  const unverified = !invitation && student.emailVerified === false;
  const actionable = canResend && student.email;
  return (
    <div className="flex flex-col items-start gap-1">
      <AlertPills alerts={activeStudentAlerts(student)} />
      {actionable && invitation && (
        <Button variant="link" size="sm" className="h-auto p-0 max-md:h-11" aria-label={`Reenviar invitación a ${fullName(student)}`} onClick={() => onResendInvitation(student)}>
          Reenviar invitación
        </Button>
      )}
      {actionable && unverified && (
        <Button variant="link" size="sm" className="h-auto p-0 max-md:h-11" disabled={pending} aria-label={`Reenviar verificación a ${fullName(student)}`} onClick={() => onResendVerification(student.id)}>
          Reenviar verificación
        </Button>
      )}
    </div>
  );
}

function buildStudentColumns({ withdrawn, missingCohortLabel, accountActions }) {
  return [
    {
      id: 'name',
      header: 'Alumno',
      accessorFn: fullName,
      meta: { cardTitle: true, headerClassName: 'min-w-[220px]' },
      cell: ({ row }) => <NameCell person={row.original} />,
    },
    {
      id: 'legajo',
      header: 'Legajo',
      accessorFn: (student) => student.legajo,
      cell: ({ row }) => <span className="font-mono text-size-13 text-ink-soft">{row.original.legajo ? `#${row.original.legajo}` : '—'}</span>,
    },
    {
      id: 'career',
      header: 'Carrera',
      enableSorting: false,
      meta: { filterable: true, filterSingle: true, filterTitle: 'carrera', keepOrder: true },
      cell: ({ row }) => <span className="text-size-13 text-ink">{careerText(row.original)}</span>,
    },
    {
      id: 'cohort',
      header: 'Cohorte',
      enableSorting: false,
      meta: { filterable: true, filterSingle: true, filterTitle: 'cohorte', keepOrder: true },
      cell: ({ row }) => <span className="text-size-13 text-ink">{cohortText(row.original, missingCohortLabel)}</span>,
    },
    withdrawn
      ? {
          id: 'alerts',
          header: 'Baja',
          enableSorting: false,
          meta: { cardBlock: true },
          cell: ({ row }) => <WithdrawnPills student={row.original} />,
        }
      : {
          id: 'alerts',
          header: 'Alertas',
          enableSorting: false,
          meta: { filterable: true, filterAlways: true, filterSingle: true, filterTitle: 'alertas', cardBlock: true },
          cell: ({ row }) => <AlertsCell student={row.original} {...accountActions} />,
        },
  ];
}

function buildProspectColumns() {
  return [
    {
      id: 'name',
      header: 'Alumno',
      enableSorting: false,
      meta: { cardTitle: true, headerClassName: 'min-w-[220px]' },
      cell: ({ row }) => <NameCell person={row.original} />,
    },
    {
      id: 'documents',
      header: 'Documentación',
      enableSorting: false,
      cell: ({ row }) => (
        <StatusPill tone={row.original.missingDocuments.length === 0 ? 'success' : 'warning'}>
          {missingDocumentsSummary(row.original.missingDocuments)}
        </StatusPill>
      ),
    },
  ];
}

function totalPagesOf(data) {
  return data ? Math.max(1, Math.ceil(data.totalElements / (data.size || STANDARD_PAGE_SIZE))) : 1;
}

function emptyStateFor({ isFiltered, tabId, onClear }) {
  if (isFiltered) {
    return (
      <EmptyState
        variant="filtered"
        title="Ningún alumno coincide con la búsqueda"
        description="Probá con otro nombre, DNI o legajo, o quitá los filtros."
        action={<Button type="button" variant="outline" className="max-md:h-11" onClick={onClear}>Limpiar filtros</Button>}
      />
    );
  }
  const title = { activos: 'Todavía no hay alumnos activos', prospectos: 'No hay prospectos', bajas: 'No hay alumnos dados de baja' }[tabId];
  const description = tabId === 'prospectos' ? 'Los alumnos dados de alta sin confirmar aparecen acá.' : undefined;
  return <EmptyState title={title} description={description} />;
}

export function PadronAlumnos() {
  const navigate = useNavigate();
  const location = useLocation();
  const [searchParams, setSearchParams] = useSearchParams();
  const { roleBase: rolBase } = useActiveRole();
  const canResetPassword = useCan('identity.reset_student_password');
  const canResend = canResetPassword && rolBase !== 'director';
  const canRegisterStudent = useCan('enrollment.manage_prospects');

  const tabFromUrl = searchParams.get('tab');
  const tabId = TABS.find((tab) => tab.id === tabFromUrl) ? tabFromUrl : 'activos';
  const isProspects = tabId === 'prospectos';
  const isWithdrawn = tabId === 'bajas';
  const [search, setSearch] = useState(() => location.state?.search ?? '');
  const [page, setPage] = useState(0);
  const [sorting, setSorting] = useState([]);
  const cohortFilter = searchParams.get('cohorte') ?? '';
  const careerFilter = searchParams.get('carrera') ?? '';
  const missingDocuments = searchParams.get('documentacion') === 'pendiente';

  useEffect(() => {
    if (location.state?.search !== undefined) {
      navigate(`${location.pathname}${location.search}`, { replace: true, state: null });
    }
  }, [location, navigate]);

  function changeTab(nextTab) {
    setPage(0);
    setSearchParams((prev) => { prev.set('tab', nextTab); return prev; }, { replace: true });
  }

  function changeSearch(value) {
    setSearch(value);
    setPage(0);
  }

  function changeSorting(nextSorting) {
    setSorting(nextSorting);
    setPage(0);
  }

  function clearFilters() {
    setSearch('');
    setPage(0);
    setSearchParams((prev) => { prev.delete('cohorte'); prev.delete('carrera'); prev.delete('documentacion'); return prev; }, { replace: true });
  }

  const tabParams = TABS.find((tab) => tab.id === tabId).params;
  const searchTerm = search.trim() || undefined;
  const cohortCodes = useStudentCohortCodes(!isProspects);
  const careerNames = useStudentCareerNames(!isProspects);
  const students = useAlumnos({
    ...tabParams,
    search: searchTerm,
    cohort: cohortFilter && cohortFilter !== WITHOUT_COHORT ? cohortFilter : undefined,
    withoutCohort: cohortFilter === WITHOUT_COHORT,
    missingDocuments,
    career: careerFilter || undefined,
    sort: sortParamOf(sorting),
    page,
    size: STANDARD_PAGE_SIZE,
    enabled: !isProspects,
  });
  const prospects = useStaffProspects({ search: searchTerm, page, size: STANDARD_PAGE_SIZE, enabled: isProspects });

  const activeCount = useAlumnos({ ...TABS[0].params, size: 1 });
  const withdrawnCount = useAlumnos({ ...TABS[2].params, size: 1 });
  const prospectsCount = useStaffProspects({ size: 1 });
  const counts = {
    activos: activeCount.data?.totalElements,
    prospectos: prospectsCount.data?.totalElements,
    bajas: withdrawnCount.data?.totalElements,
  };

  const missingCohortLabel = rolBase === 'administrativo' ? 'Sin cohorte' : null;
  const [invitationTarget, setInvitationTarget] = useState(null);
  const invitationMutation = useResendStudentInvitation();
  const verificationMutation = useResendStudentVerification();
  const accountActions = {
    canResend,
    onResendInvitation: setInvitationTarget,
    onResendVerification: verificationMutation.mutate,
    pending: verificationMutation.isPending,
  };
  const columns = isProspects
    ? buildProspectColumns()
    : buildStudentColumns({ withdrawn: isWithdrawn, missingCohortLabel, accountActions });

  const columnFilters = useMemo(() => {
    const filters = [];
    if (cohortFilter) filters.push({ id: 'cohort', value: [cohortFilter] });
    if (careerFilter) filters.push({ id: 'career', value: [careerFilter] });
    if (missingDocuments) filters.push({ id: 'alerts', value: [MISSING_DOCUMENTS] });
    return filters;
  }, [cohortFilter, careerFilter, missingDocuments]);

  const facets = useMemo(
    () => ({
      cohort: [
        ...(cohortCodes.data ?? []).map((code) => ({ value: code, label: code })),
        { value: WITHOUT_COHORT, label: 'Sin cohorte' },
      ],
      career: (careerNames.data ?? []).map((name) => ({ value: name, label: name })),
      alerts: [{ value: MISSING_DOCUMENTS, label: 'Documentación pendiente' }],
    }),
    [cohortCodes.data, careerNames.data],
  );

  function changeColumnFilters(nextFilters) {
    setPage(0);
    const nextCohort = nextFilters.find((filter) => filter.id === 'cohort')?.value?.[0];
    const nextCareer = nextFilters.find((filter) => filter.id === 'career')?.value?.[0];
    const nextMissing = (nextFilters.find((filter) => filter.id === 'alerts')?.value ?? []).includes(MISSING_DOCUMENTS);
    setSearchParams((prev) => {
      if (nextCohort) prev.set('cohorte', nextCohort);
      else prev.delete('cohorte');
      if (nextCareer) prev.set('carrera', nextCareer);
      else prev.delete('carrera');
      if (nextMissing) prev.set('documentacion', 'pendiente');
      else prev.delete('documentacion');
      return prev;
    }, { replace: true });
  }

  const query = isProspects ? prospects : students;
  const isFiltered = Boolean(searchTerm || cohortFilter || careerFilter || missingDocuments);
  const emptyState = emptyStateFor({ isFiltered, tabId, onClear: clearFilters });

  return (
    <PageContainer
      title="Alumnos"
      description="Padrón de alumnos del instituto."
      action={
        canRegisterStudent ? (
          <Button variant="primary" className="max-md:h-11 max-md:w-full" onClick={() => navigate(`/${rolBase}/alumnos/nuevo`)}>
            <UserPlus className="size-4" aria-hidden="true" />
            Nuevo alumno
          </Button>
        ) : null
      }
    >
      <KpiSegmentedGroup label="Filtrar por estado">
        {TABS.map((tab) => (
          <KpiFilterChip
            key={tab.id}
            variant="segmented"
            label={tab.label}
            count={counts[tab.id] ?? '–'}
            pressed={tabId === tab.id}
            onClick={() => changeTab(tab.id)}
          />
        ))}
      </KpiSegmentedGroup>

      <div className="flex flex-col gap-3">
        <TableToolbar
          search={search}
          onSearchChange={changeSearch}
          searchLabel="Buscar alumnos"
          searchPlaceholder="Buscar por nombre, DNI o legajo"
        />
        <DataTable
          key={tabId}
          manual
          columns={columns}
          data={isProspects ? prospects.data?.items : students.data?.items}
          getRowId={(row) => String(row.id)}
          isLoading={query.isLoading}
          isFetching={query.isFetching && !query.isLoading}
          isError={query.isError}
          onRetry={query.refetch}
          errorMessage="No pudimos cargar los alumnos"
          minWidth={820}
          caption="Alumnos del instituto"
          columnFilters={isProspects ? [] : columnFilters}
          onColumnFiltersChange={changeColumnFilters}
          sorting={isProspects ? [] : sorting}
          onSortingChange={changeSorting}
          facets={facets}
          pagination={{
            page: page + 1,
            totalPages: totalPagesOf(query.data),
            totalCount: query.data?.totalElements,
          }}
          onPageChange={(next) => setPage(next - 1)}
          onRowClick={(row) => navigate(`/${rolBase}/alumnos/${row.id}?tab=${tabId}`)}
          emptyState={emptyState}
          filteredEmptyState={emptyState}
        />
      </div>

      <ResetPasswordModal
        open={!!invitationTarget}
        onClose={() => setInvitationTarget(null)}
        email={invitationTarget?.email}
        invitation
        onConfirmar={() => invitationMutation.mutateAsync(invitationTarget?.id)}
        isPending={invitationMutation.isPending}
      />
    </PageContainer>
  );
}
