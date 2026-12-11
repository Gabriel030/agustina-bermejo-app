import { useEffect, useState } from 'react';
import { useActiveRole } from '@/hooks/useActiveRole';
import { useLocation, useNavigate, useSearchParams } from 'react-router-dom';
import { Search, ChevronRight, MailWarning, FileWarning, CalendarX, MessageSquareText } from 'lucide-react';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { Input } from '@/components/ui/input';
import { Skeleton } from '@/components/Skeleton';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Button } from '@/components/ui/button';
import { StatusPill } from '@/components/StatusPill';
import { formatDate } from '@/lib/billing';
import { Paginador } from '@/components/Paginador';
import { useAlumnos, useStudentCohortCodes } from '@/features/identity/hooks/useAlumnos';
import { CohortCodeList } from '@/components/CohortCode';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { useStaffProspects } from '@/features/identity/hooks/useProspectos';
import { missingDocumentsSummary } from '@/features/identity/lib/studentRegistration';

const TABS = [
  { id: 'activos', label: 'Activos', params: { status: 'ACTIVE', onboardingStatus: 'CONFIRMADO' } },
  { id: 'prospectos', label: 'Prospectos', params: { onboardingStatus: 'PROSPECTO' } },
  { id: 'bajas', label: 'Bajas', params: { status: 'DELETED' } },
];

const WITHOUT_COHORT = 'sin-cohorte';

const STAFF_REGISTRATION_ROLES = ['preceptor', 'administrativo', 'subdirector', 'director'];

const ESTADO_ONBOARDING = {
  CONFIRMADO: 'Confirmado',
  PROSPECTO: 'Prospecto',
};

function useDebounce(value, delay) {
  const [debounced, setDebounced] = useState(value);
  useEffect(() => {
    const timer = setTimeout(() => setDebounced(value), delay);
    return () => clearTimeout(timer);
  }, [value, delay]);
  return debounced;
}

function activeStudentSignals(alumno) {
  const signals = [];
  if (alumno.attendanceRisk === 'FREE') {
    signals.push(<StatusPill key="attendance" tone="danger">Libre por inasistencias</StatusPill>);
  } else if (alumno.attendanceRisk === 'NEAR_LIMIT') {
    signals.push(<StatusPill key="attendance" tone="warning">Asistencia en riesgo</StatusPill>);
  }
  if (alumno.emailVerified === false) {
    signals.push(<StatusPill key="email" tone="neutral" icon={MailWarning}>Email sin verificar</StatusPill>);
  }
  const missingDocuments = alumno.missingRequiredDocuments ?? [];
  if (missingDocuments.length > 0) {
    const detail = missingDocumentsSummary(missingDocuments);
    signals.push(
      <StatusPill key="documents" tone="warning" icon={FileWarning}>
        <span title={detail}>Documentación pendiente</span>
        <span className="sr-only">. {detail}</span>
      </StatusPill>,
    );
  }
  return signals.slice(0, 3);
}

function withdrawnStudentSignals(alumno) {
  const signals = [];
  if (alumno.withdrawnAt) {
    signals.push(<StatusPill key="withdrawnAt" tone="neutral" icon={CalendarX}>Baja el {formatDate(alumno.withdrawnAt)}</StatusPill>);
  }
  if (alumno.withdrawalReason) {
    signals.push(<StatusPill key="reason" tone="neutral" icon={MessageSquareText}>Motivo: {alumno.withdrawalReason}</StatusPill>);
  }
  return signals;
}

function FilaAlumno({ alumno, onClick, withdrawn, missingCohortLabel }) {
  const signals = withdrawn ? withdrawnStudentSignals(alumno) : activeStudentSignals(alumno);
  return (
    <Button
      variant="row"
      size="row"
      type="button"
      onClick={onClick}
      className="flex-wrap gap-y-1.5"
      >
      <div className="flex min-w-0 flex-1 flex-col items-start">
        <span className="max-w-full truncate text-size-14 font-medium text-ink">
          {alumno.apellido}, {alumno.nombre}
        </span>
        <span className="max-w-full truncate text-size-12 text-ink-faint">{alumno.email}</span>
        <span className="mt-1">
          <CohortCodeList codes={alumno.cohortCodes ?? []} missingLabel={missingCohortLabel} />
        </span>
      </div>
      <div className="flex shrink-0 items-center gap-3">
        <div className="flex flex-col items-end gap-0.5">
          <span className="font-mono text-size-13 text-ink-soft">{alumno.dni}</span>
          <span className="text-size-12 text-ink-faint">
            {ESTADO_ONBOARDING[alumno.onboardingStatus] ?? alumno.onboardingStatus}
          </span>
        </div>
        <ChevronRight className="h-4 w-4 shrink-0 text-ink-faint" />
      </div>
      {signals.length > 0 && <div className="flex basis-full flex-wrap gap-1.5 text-left">{signals}</div>}
    </Button>
  );
}

function FilaProspecto({ prospect, onClick }) {
  const complete = prospect.missingDocuments.length === 0;
  return (
    <Button
      variant="row"
      size="row"
      type="button"
      onClick={onClick}
      >
      <div className="flex min-w-0 flex-col">
        <span className="truncate text-size-14 font-medium text-ink">
          {prospect.apellido}, {prospect.nombre}
        </span>
        <span className="text-size-12 text-ink-faint">{prospect.email}</span>
      </div>
      <div className="flex shrink-0 items-center gap-3">
        <span className={`text-size-12 ${complete ? 'text-success' : 'text-warning-ink'}`}>
          {missingDocumentsSummary(prospect.missingDocuments)}
        </span>
        <ChevronRight className="h-4 w-4 shrink-0 text-ink-faint" />
      </div>
    </Button>
  );
}

function ListaProspectos({ search, page, onPageChange, navigate, rolBase, tabActivo }) {
  const { data, isLoading, isError, error, refetch } = useStaffProspects({ search: search || undefined, page });
  if (isLoading) {
    return (
      <div className="flex flex-col gap-1">
        {Array.from({ length: 5 }).map((_, i) => (
          <Skeleton key={i} className="h-[60px] w-full rounded-control" />
        ))}
      </div>
    );
  }
  if (isError) return <LoadErrorState bare error={error} onRetry={refetch} resource="los prospectos" />;
  const prospects = data?.items ?? [];
  const totalPages = data ? Math.max(1, Math.ceil(data.totalElements / data.size)) : 1;
  if (!prospects.length) {
    return (
      <EmptyState
        title={search ? 'Ningún prospecto coincide con la búsqueda' : 'No hay prospectos'}
        description={search ? 'Probá con otro nombre o email.' : 'Los alumnos dados de alta sin confirmar aparecen acá.'}
      />
    );
  }
  return (
    <>
      <div className="flex flex-col gap-1">
        {prospects.map((prospect) => (
          <FilaProspecto
            key={prospect.id}
            prospect={prospect}
            onClick={() => navigate(`/${rolBase}/alumnos/${prospect.id}?tab=${tabActivo}`)}
          />
        ))}
      </div>
      <Paginador page={page + 1} totalPages={totalPages} onChange={(next) => onPageChange(next - 1)} />
    </>
  );
}

function ListaAlumnos({ alumnos, isLoading, isError, error, onRetry, navigate, rolBase, tabActivo, missingCohortLabel }) {
  if (isLoading) {
    return (
      <div className="flex flex-col gap-1">
        {Array.from({ length: 5 }).map((_, i) => (
          <Skeleton key={i} className="h-[60px] w-full rounded-control" />
        ))}
      </div>
    );
  }

  if (isError) return <LoadErrorState bare error={error} onRetry={onRetry} resource="los alumnos" />;

  if (!alumnos?.length) {
    return (
      <div className="flex min-h-[160px] items-center justify-center text-size-13 text-ink-faint">
        No se encontraron alumnos que coincidan con la búsqueda.
      </div>
    );
  }

  return (
    <div className="flex flex-col gap-1">
      {alumnos.map((alumno) => (
        <FilaAlumno
          key={alumno.id}
          alumno={alumno}
          withdrawn={tabActivo === 'bajas'}
          missingCohortLabel={missingCohortLabel}
          onClick={() => navigate(`/${rolBase}/alumnos/${alumno.id}?tab=${tabActivo}`)}
        />
      ))}
    </div>
  );
}

export function PadronAlumnos() {
  const navigate = useNavigate();
  const [searchParams, setSearchParams] = useSearchParams();
  const { roleBase: rolBase } = useActiveRole();

  const tabDesdeUrl = searchParams.get('tab');
  const tabInicial = TABS.find((t) => t.id === tabDesdeUrl) ? tabDesdeUrl : 'activos';
  const [tabActivo, setTabActivo] = useState(tabInicial);
  const location = useLocation();
  const [searchInput, setSearchInput] = useState(() => location.state?.search ?? '');
  const searchDebounced = useDebounce(searchInput, 300);

  useEffect(() => {
    if (location.state?.search !== undefined) {
      navigate(`${location.pathname}${location.search}`, { replace: true, state: null });
    }
  }, [location, navigate]);

  function handleTabChange(tab) {
    setTabActivo(tab);
    setPage(0);
    setSearchParams((prev) => { prev.set('tab', tab); return prev; }, { replace: true });
  }

  const tabParams = TABS.find((t) => t.id === tabActivo)?.params ?? {};
  const [page, setPage] = useState(0);
  const cohortFilter = searchParams.get('cohorte') ?? '';
  const missingDocuments = searchParams.get('documentacion') === 'pendiente';
  const cohortCodes = useStudentCohortCodes(tabActivo !== 'prospectos');
  const { data: alumnosPage, isLoading, isError, error, refetch } = useAlumnos({
    ...tabParams,
    search: searchDebounced || undefined,
    cohort: cohortFilter && cohortFilter !== WITHOUT_COHORT ? cohortFilter : undefined,
    withoutCohort: cohortFilter === WITHOUT_COHORT,
    missingDocuments,
    page,
    enabled: tabActivo !== 'prospectos',
  });

  function handleCohortChange(value) {
    setPage(0);
    setSearchParams((prev) => {
      if (value) prev.set('cohorte', value);
      else prev.delete('cohorte');
      return prev;
    }, { replace: true });
  }
  function handleMissingDocumentsToggle() {
    setPage(0);
    setSearchParams((prev) => {
      if (missingDocuments) prev.delete('documentacion');
      else prev.set('documentacion', 'pendiente');
      return prev;
    }, { replace: true });
  }
  const alumnos = alumnosPage?.items;
  const totalPages = alumnosPage ? Math.max(1, Math.ceil(alumnosPage.totalElements / alumnosPage.size)) : 1;

  return (
    <PageContainer
      title="Padrón de alumnos"
      action={
        STAFF_REGISTRATION_ROLES.includes(rolBase) ? (
          <Button variant="primary" onClick={() => navigate(`/${rolBase}/alumnos/nuevo`)}>Nuevo alumno</Button>
        ) : null
      }
    >
      <KpiSegmentedGroup label="Filtrar por estado">
        {TABS.map((tab) => (
          <KpiFilterChip
            key={tab.id}
            variant="segmented"
            label={tab.label}
            pressed={tabActivo === tab.id}
            onClick={() => handleTabChange(tab.id)}
          />
        ))}
      </KpiSegmentedGroup>

      <Card className="flex flex-col gap-3 p-4">
        <div className="flex flex-col gap-2 sm:flex-row sm:items-center">
          <div className="relative min-w-0 flex-1">
            <Search size={15} className="absolute left-3 top-1/2 -translate-y-1/2 text-ink-faint" />
            <Input
              placeholder="Buscar por nombre, apellido, DNI o legajo…"
              value={searchInput}
              onChange={(e) => {
                setSearchInput(e.target.value);
                setPage(0);
              }}
              className="pl-9"
            />
          </div>
          {tabActivo !== 'prospectos' && (
            <label className="flex items-center gap-2 text-size-13 text-ink-faint">
              <span>Cohorte</span>
              <NativeSelect
                className="sm:w-44"
                value={cohortFilter}
                disabled={cohortCodes.isError}
                onChange={(event) => handleCohortChange(event.target.value)}
              >
                <NativeSelectOption value="">Todas</NativeSelectOption>
                {(cohortCodes.data ?? []).map((code) => (
                  <NativeSelectOption key={code} value={code}>
                    {code}
                  </NativeSelectOption>
                ))}
                <NativeSelectOption value={WITHOUT_COHORT}>Sin cohorte</NativeSelectOption>
              </NativeSelect>
            </label>
          )}
          {tabActivo !== 'prospectos' && (
            <Button type="button" variant={missingDocuments ? 'default' : 'outline'} aria-pressed={missingDocuments} onClick={handleMissingDocumentsToggle}>
              <FileWarning className="h-4 w-4" aria-hidden="true" />
              Falta documentación
            </Button>
          )}
        </div>

        {tabActivo === 'prospectos' ? (
          <ListaProspectos
            search={searchDebounced}
            page={page}
            onPageChange={setPage}
            navigate={navigate}
            rolBase={rolBase}
            tabActivo={tabActivo}
          />
        ) : (
          <>
            <ListaAlumnos
              alumnos={alumnos}
              isLoading={isLoading}
              isError={isError}
              error={error}
              onRetry={refetch}
              navigate={navigate}
              rolBase={rolBase}
              tabActivo={tabActivo}
              missingCohortLabel={rolBase === 'administrativo' ? 'Sin cohorte' : null}
            />
            <Paginador page={page + 1} totalPages={totalPages} onChange={(next) => setPage(next - 1)} />
          </>
        )}
      </Card>
    </PageContainer>
  );
}
