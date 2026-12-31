import { useMemo, useState } from 'react';
import { useLocation, useNavigate, useParams } from 'react-router-dom';
import { BookOpen, ClipboardCheck, ClipboardList, FileCheck2, Megaphone, TriangleAlert, Users, SearchX } from 'lucide-react';
import { PageContainer } from '@/components/PageContainer';
import { PageTitle } from '@/components/PageTitle';
import { Card } from '@/components/Card';
import { StatCard } from '@/components/StatCard';
import { StatusPill } from '@/components/StatusPill';
import { Stagger } from '@/components/Stagger';
import { Skeleton } from '@/components/Skeleton';
import { EmptyState } from '@/components/EmptyState';
import { Breadcrumb } from '@/components/Breadcrumb';
import { Buscador } from '@/components/Buscador';
import { ProgressBar } from '@/components/ProgressBar';
import { Button } from '@/components/ui/button';
import { ReadOnlyNotice } from '@/components/ReadOnlyNotice';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { Tooltip, TooltipContent, TooltipProvider, TooltipTrigger } from '@/components/ui/tooltip';
import { DataTable } from '@/components/table/DataTable';
import { attendancePercentToPoints } from '@/lib/attendancePercent';
import { ReinstateDialog, useReporteAusencias } from '@/features/attendance';
import { useCycle, useCicloSecciones, describeSection } from '@/features/academic-structure';
import { useActiveRole } from '@/hooks/useActiveRole';

const percentFormatter = new Intl.NumberFormat('es-AR', { maximumFractionDigits: 1 });

function formatPercent(value) {
  return value == null ? '—' : `${percentFormatter.format(value)}%`;
}

function RiskPill() {
  return (
    <TooltipProvider>
      <Tooltip>
        <TooltipTrigger asChild>
          <span tabIndex={0} className="inline-flex w-fit rounded-full focus-visible:ring-0 focus-visible:outline-2 focus-visible:outline-solid focus-visible:outline-offset-2 focus-visible:outline-(--focus-ring)">
            <StatusPill tone="danger">Libre por inasistencias</StatusPill>
          </span>
        </TooltipTrigger>
        <TooltipContent>Supera el máximo de inasistencias</TooltipContent>
      </Tooltip>
    </TooltipProvider>
  );
}

function toRosterRow(entry) {
  return {
    ...entry,
    reinstated: entry.absenceStanding.reinstated,
    exceedsAbsenceLimit: entry.absenceStanding.exceedsAbsenceLimit,
    countableAbsences: entry.absenceStanding.countableAbsences,
    attendancePoints: attendancePercentToPoints(entry.attendancePercent),
  };
}

function buildColumns({ canReinstate, onReinstate }) {
  const columns = [
    {
      id: 'studentName',
      header: 'Alumno',
      accessorKey: 'studentName',
      sortingFn: (a, b) => a.original.studentName.localeCompare(b.original.studentName, 'es'),
      meta: { stickyStart: true, cardTitle: true, filterColumnId: 'exceedsAbsenceLimit', headerClassName: 'min-w-[148px] max-w-[148px]' },
      cell: ({ row }) => (
        <div className="flex min-w-0 flex-col items-start gap-0.5 whitespace-normal">
          <span className="text-size-13 font-semibold leading-tight text-ink">{row.original.studentName}</span>
          {row.original.exceedsAbsenceLimit && !row.original.reinstated && <RiskPill />}
          {row.original.reinstated && <StatusPill tone="success">Reincorporado</StatusPill>}
        </div>
      ),
    },
    {
      id: 'exceedsAbsenceLimit',
      header: 'Libre por inasistencias',
      accessorKey: 'exceedsAbsenceLimit',
      enableSorting: false,
      enableColumnFilter: true,
      meta: {
        filterable: true,
        filterTitle: 'riesgo',
        filterLabel: (value) => (value ? 'Libre por inasistencias' : 'No libre'),
      },
      cell: () => null,
    },
    {
      id: 'dni',
      header: 'DNI',
      accessorKey: 'dni',
      enableSorting: false,
      cell: ({ row }) => <span className="text-ink-faint">{row.original.dni}</span>,
    },
    {
      id: 'countableAbsences',
      header: 'Inasistencias',
      accessorKey: 'countableAbsences',
      meta: { align: 'right' },
      cell: ({ row }) => <span className="tabular-nums">{row.original.countableAbsences}</span>,
    },
    {
      id: 'attendancePercent',
      header: 'Asistencia',
      accessorFn: (entry) => entry.attendancePoints ?? -1,
      cell: ({ row }) => (
        <div className="flex w-[130px] items-center gap-2">
          <ProgressBar
            className="w-[70px] shrink-0"
            value={row.original.attendancePoints}
            tone={row.original.exceedsAbsenceLimit ? 'danger' : 'accent'}
            showValue={false}
          />
          <span className="min-w-[46px] tabular-nums">{formatPercent(row.original.attendancePoints)}</span>
        </div>
      ),
    },
  ];
  if (!canReinstate) return columns;
  return [
    ...columns,
    {
      id: 'reinstate',
      header: () => <span className="sr-only">Reincorporar</span>,
      enableSorting: false,
      meta: { align: 'right', cardAction: true },
      cell: ({ row }) =>
        row.original.exceedsAbsenceLimit && !row.original.reinstated ? (
          <Button
            type="button"
            variant="outline"
            aria-label={`Reincorporar a ${row.original.studentName}`}
            onClick={(event) => {
              event.stopPropagation();
              onReinstate(row.original);
            }}
          >
            Reincorporar
          </Button>
        ) : null,
    },
  ];
}

function matchesSearch(entry, term) {
  if (!term) return true;
  const needle = term.trim().toLowerCase();
  return `${entry.studentName} ${entry.dni}`.toLowerCase().includes(needle);
}

export function StaffSectionRoster() {
  const { roleBase } = useActiveRole();
  const { cycleId, sectionId } = useParams();
  const navigate = useNavigate();
  const location = useLocation();
  const [search, setSearch] = useState('');
  const [reinstating, setReinstating] = useState(null);
  const { permissionCodes } = useMyPermissions();
  const { data: cycle } = useCycle(cycleId);
  const { data: sections } = useCicloSecciones(cycleId);
  const sectionType = cycle?.courseId ? 'COURSE' : 'PROGRAM';
  const offeringName = cycle?.courseId ? cycle.courseName : cycle?.programName;
  const offeringPath = cycle?.courseId
    ? `/oferta-academica/cursos/${cycle.courseId}`
    : `/oferta-academica/carreras/${cycle?.programId}`;
  const { data: entries, isLoading, isError, refetch } = useReporteAusencias(cycle ? sectionType : undefined, cycle ? sectionId : undefined);

  const section = sections?.find((candidate) => String(candidate.id) === String(sectionId));
  const canReadClassBook = permissionCodes?.has('attendance.read_section') ?? false;
  const classBookPath = `/libro-de-temas/${sectionId}${sectionType === 'COURSE' ? '?type=COURSE' : ''}`;
  const canCoverAttendance = permissionCodes?.has('attendance.cover_absent_teacher') ?? false;
  const canReinstate = sectionType === 'PROGRAM' && (permissionCodes?.has('attendance.reinstate') ?? false);
  const columns = useMemo(() => buildColumns({ canReinstate, onReinstate: setReinstating }), [canReinstate]);
  const rosterRows = useMemo(() => (entries ?? []).map(toRosterRow), [entries]);
  const visibleEntries = useMemo(() => rosterRows.filter((entry) => matchesSearch(entry, search)), [rosterRows, search]);

  const total = entries?.length ?? 0;
  const atRiskCount = rosterRows.filter((entry) => entry.exceedsAbsenceLimit && !entry.reinstated).length;
  const withPercent = rosterRows.filter((entry) => entry.attendancePoints != null);
  const averagePercent = withPercent.length
    ? withPercent.reduce((sum, entry) => sum + entry.attendancePoints, 0) / withPercent.length
    : null;
  const loading = isLoading || !cycle;

  const breadcrumb = [
    { label: 'Oferta académica', to: '/oferta-academica' },
    ...(cycle ? [{ label: offeringName, to: offeringPath }, { label: cycle.termName }] : []),
  ];

  return (
    <PageContainer className="gap-3 md:gap-6">
      <div className="flex flex-col gap-1.5">
        <Breadcrumb items={breadcrumb} />
        <div className="flex flex-wrap items-center justify-between gap-2">
          <PageTitle>Inscriptos y asistencia</PageTitle>
          <div className="flex flex-wrap gap-2 max-md:w-full">
            {roleBase === 'director' && (
              <Button variant="outline" className="max-md:flex-1" onClick={() => navigate(`/oferta-academica/ciclos/${cycleId}/comisiones/${sectionId}/notas`)}>
                <ClipboardList className="mr-1.5 h-4 w-4" />
                Notas
              </Button>
            )}
            <Button variant="outline" className="max-md:flex-1" disabled={!cycle} onClick={() => navigate(`/cierre-de-comision/${sectionId}?type=${sectionType}`, { state: { from: `${location.pathname}${location.search}` } })}>
              <FileCheck2 className="mr-1.5 h-4 w-4" />
              Cierre
            </Button>
            {canReadClassBook && (
              <Button variant="outline" className="max-md:flex-1" disabled={!cycle} onClick={() => navigate(classBookPath)}>
                <BookOpen className="mr-1.5 h-4 w-4" />
                Libro de temas
              </Button>
            )}
            {canCoverAttendance && (
              <Button variant="outline" className="max-md:flex-1" disabled={!cycle} onClick={() => navigate(`/oferta-academica/ciclos/${cycleId}/comisiones/${sectionId}/asistencia`)}>
                <ClipboardCheck className="mr-1.5 h-4 w-4" />
                Tomar asistencia
              </Button>
            )}
            <Button variant="outline" className="max-md:flex-1" onClick={() => navigate(`/oferta-academica/ciclos/${cycleId}/comisiones/${sectionId}/avisos`)}>
              <Megaphone className="mr-1.5 h-4 w-4" />
              Avisos y lectura
            </Button>
          </div>
        </div>
        {section && <p className="text-size-12-5 text-ink-faint">{describeSection(section)}</p>}
      </div>

      {loading ? (
        <>
          <div className="grid grid-cols-3 gap-3" aria-busy="true" aria-label="Cargando">
            {[1, 2, 3].map((key) => (
              <Card key={key} className="flex flex-col gap-2 p-3">
                <Skeleton className="h-2.5 w-14" />
                <Skeleton className="h-6 w-10" />
              </Card>
            ))}
          </div>
          <Card className="flex flex-col gap-2 p-3">
            {Array.from({ length: 6 }, (_, index) => <Skeleton key={index} className="h-11 w-full rounded-card" />)}
          </Card>
        </>
      ) : isError ? (
        <Card className="p-6">
          <EmptyState
            icon={TriangleAlert}
            title="No se pudieron cargar los inscriptos"
            description="Revisá tu conexión e intentá de nuevo."
            action={<Button variant="outline" onClick={() => refetch()}>Reintentar</Button>}
          />
        </Card>
      ) : !total ? (
        <Card className="p-6">
          <EmptyState
            icon={Users}
            title="Esta comisión todavía no tiene inscriptos"
            description="Cuando se inscriba el primer alumno va a aparecer acá."
          />
        </Card>
      ) : (
        <>
          <div className="grid grid-cols-3 gap-3">
            <Stagger>
              <StatCard label="Inscriptos" className="p-3 md:p-5">
                <span className="font-heading text-size-22 font-bold text-ink md:text-size-26">{total}</span>
              </StatCard>
              <StatCard label="Libres por inasistencias" className="p-3 md:p-5">
                <span className="font-heading text-size-22 font-bold text-danger md:text-size-26">{atRiskCount}</span>
              </StatCard>
              <StatCard label="Asist. media" className="p-3 md:p-5">
                <span className="font-heading text-size-22 font-bold text-ink md:text-size-26">{formatPercent(averagePercent)}</span>
              </StatCard>
            </Stagger>
          </div>
          <Card className="flex flex-col gap-3 p-3 md:p-5">
            {sectionType === 'PROGRAM' && !canReinstate && atRiskCount > 0 && (
              <ReadOnlyNotice>La reincorporación de alumnos libres la deciden la Dirección y la Subdirección.</ReadOnlyNotice>
            )}
            <Buscador value={search} onChange={setSearch} placeholder="Buscar por nombre o DNI" />
            <DataTable
              compact
              columns={columns}
              data={visibleEntries}
              getRowId={(entry) => String(entry.enrollmentId)}
              initialSorting={[{ id: 'studentName', desc: false }]}
              minWidth={520}
              initialColumnVisibility={{ exceedsAbsenceLimit: false }}
              onRowClick={(entry) => navigate(`/alumnos/${entry.studentId}`)}
              emptyState={<EmptyState icon={SearchX} title="Sin resultados" description="Probá con otro filtro o búsqueda." />}
            />
          </Card>
          {reinstating && (
            <ReinstateDialog
              entry={reinstating}
              sectionId={sectionId}
              sectionLabel={section ? describeSection(section) : null}
              onClose={() => setReinstating(null)}
            />
          )}
        </>
      )}
    </PageContainer>
  );
}
