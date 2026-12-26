import { useRef, useState } from 'react';
import { useNavigate, useParams, Link } from 'react-router-dom';
import { categoryLabel } from '@/features/academic-structure/lib/categoryOptions';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { canEditOffer, offerPaths } from '@/features/academic-structure/lib/offerPaths';
import { useRoleBasePath } from '@/features/academic-structure/hooks/useRoleBasePath';
import { Users, MapPin, Clock, ClipboardList, Pencil, Plus } from 'lucide-react';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { StatusPill } from '@/components/StatusPill';
import { Skeleton } from '@/components/Skeleton';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Button } from '@/components/ui/button';
import { useCurso } from '@/hooks/useCatalogo';
import { useCiclos, useCicloSecciones } from '@/features/academic-structure/hooks/useCiclos';
import { ResumeCycleButton } from '@/features/academic-structure/components/ResumeCycleButton';
import { RejectionReasonNotice } from '@/features/academic-structure/components/RejectionReasonNotice';
import { SectionPreceptorsEditor } from '@/features/academic-structure/components/SectionPreceptorsEditor';
import { SectionPendingScheduleNotice } from '@/features/academic-structure/components/SectionPendingScheduleNotice';
import { SectionScheduleRequestAction } from '@/features/academic-structure/components/SectionScheduleRequestAction';
import { formatCourseDuration } from '@/lib/courseDuration';

const CICLO_STATUS_CONFIG = {
  DRAFT: { label: 'En construcción', tone: 'neutral' },
  PENDING_APPROVAL: { label: 'En revisión', tone: 'warning' },
  APPROVED: { label: 'Aprobado', tone: 'success' },
  REJECTED: { label: 'Rechazado', tone: 'danger' },
  CLOSED: { label: 'Cerrado', tone: 'neutral' },
};

const DIA_LABELS = {
  MONDAY: 'Lunes', TUESDAY: 'Martes', WEDNESDAY: 'Miércoles',
  THURSDAY: 'Jueves', FRIDAY: 'Viernes', SATURDAY: 'Sábado', SUNDAY: 'Domingo',
};

const PRECEPTOR_MANAGER_BASE_PATHS = ['/director', '/administrativo', '/subdirector'];

function formatHora(t) {
  return t?.slice(0, 5) ?? '—';
}

function SeccionDetalle({ ciclo }) {
  const basePath = useRoleBasePath();
  const { data: secciones, isLoading, isError, error, refetch } = useCicloSecciones(ciclo.id);
  const cfg = CICLO_STATUS_CONFIG[ciclo.status] ?? { label: ciclo.status, tone: 'neutral' };
  const [editingPreceptors, setEditingPreceptors] = useState(false);
  const editButton = useRef(null);

  function closePreceptorsEditor() {
    setEditingPreceptors(false);
    requestAnimationFrame(() => editButton.current?.focus());
  }

  if (isLoading) return <Skeleton className="h-[120px] w-full rounded-control" />;
  if (isError) return <LoadErrorState error={error} onRetry={refetch} resource="la comisión" />;

  const seccion = secciones?.[0];
  const preceptors = seccion?.preceptors ?? [];
  const canManagePreceptors = PRECEPTOR_MANAGER_BASE_PATHS.includes(basePath);

  return (
    <Card className="flex flex-col gap-4 p-5">
      <div className="flex items-center justify-between">
        <div>
          <div className="flex items-center gap-2">
            <span className="font-heading text-size-15 font-semibold text-ink">{ciclo.termName}</span>
            <StatusPill tone={cfg.tone}>{cfg.label}</StatusPill>
          </div>
          <div className="mt-0.5 text-size-12 text-ink-faint">Creado por {ciclo.createdByName}</div>
        </div>
        <ResumeCycleButton cycle={ciclo} />
      </div>

      <RejectionReasonNotice cycle={ciclo} />

      {!seccion ? (
        <EmptyState title="Este ciclo aún no tiene comisión cargada." className="py-4" />
      ) : (
        <div className="grid grid-cols-2 gap-x-8 gap-y-3">
          <Campo label="Comisión" valor={[seccion.name, seccion.code].filter(Boolean).join(' · ')} />
          <Campo
            label="Cupo"
            valor={
              <span className="flex items-center gap-1">
                <Users className="h-3.5 w-3.5" />
                {seccion.capacity} alumnos
              </span>
            }
          />
          {seccion.slots?.length > 0 && (
            <>
              <Campo
                label="Aula"
                valor={
                  <span className="flex items-center gap-1">
                    <MapPin className="h-3.5 w-3.5" />
                    {seccion.slots[0].classroomName}
                  </span>
                }
              />
              <Campo
                label="Horario"
                valor={
                  <span className="flex items-center gap-1">
                    <Clock className="h-3.5 w-3.5" />
                    {DIA_LABELS[seccion.slots[0].dayOfWeek]} {formatHora(seccion.slots[0].startTime)}–{formatHora(seccion.slots[0].endTime)}
                  </span>
                }
              />
            </>
          )}
          {seccion.instructors?.length > 0 && (
            <Campo
              label="Docente"
              valor={seccion.instructors.find((i) => i.role === 'LEAD')?.name ?? '—'}
            />
          )}
          <div className="col-span-2">
            {editingPreceptors && canManagePreceptors ? (
              <SectionPreceptorsEditor
                section={seccion}
                cycleId={ciclo.id}
                sectionKind="course-sections"
                onClose={closePreceptorsEditor}
              />
            ) : (
              <div className="flex flex-wrap items-center gap-2 text-size-13">
                <span className="text-ink-faint">Preceptores</span>
                {preceptors.length === 0 ? (
                  <StatusPill tone="warning">Sin preceptor</StatusPill>
                ) : (
                  <span className="text-ink">{preceptors.map((p) => p.personName).join(', ')}</span>
                )}
              </div>
            )}
          </div>
          <div className="col-span-2 flex flex-wrap gap-2">
            <Button variant="outline" size="sm" asChild>
              <Link to={`${basePath}/oferta-academica/ciclos/${ciclo.id}/comisiones/${seccion.id}/inscriptos`}>
                <ClipboardList className="mr-1.5 h-3.5 w-3.5" />
                Inscriptos
              </Link>
            </Button>
            {canManagePreceptors && !editingPreceptors && (
              <Button ref={editButton} variant="outline" size="sm" onClick={() => setEditingPreceptors(true)}>
                {preceptors.length === 0 ? (
                  <Plus className="mr-1.5 h-3.5 w-3.5" />
                ) : (
                  <Pencil className="mr-1.5 h-3.5 w-3.5" />
                )}
                {preceptors.length === 0 ? 'Asignar preceptor' : 'Preceptores'}
              </Button>
            )}
            {basePath !== '/director' && <SectionScheduleRequestAction section={seccion} cycle={ciclo} sectionKind="COURSE" />}
          </div>
          {seccion.pendingApproval && !seccion.pendingModification && (
            <div className="col-span-2">
              <span className="rounded-full bg-accent-soft px-3 py-1 text-size-12 font-medium text-primary">
                Modificación pendiente de aprobación
              </span>
            </div>
          )}
          <div className="col-span-2 empty:hidden">
            <SectionPendingScheduleNotice section={seccion} />
          </div>
        </div>
      )}
    </Card>
  );
}

function Campo({ label, valor }) {
  return (
    <div>
      <div className="text-size-12 font-medium uppercase tracking-wide text-ink-faint">{label}</div>
      <div className="mt-0.5 text-size-13-5 text-ink">{valor}</div>
    </div>
  );
}

export function PreceptorDetalleCurso() {
  const { cursoId } = useParams();
  const navigate = useNavigate();
  const basePath = useRoleBasePath();
  const { permissionCodes } = useMyPermissions();
  const canEdit = canEditOffer(permissionCodes, basePath, 'academicstructure.manage_courses');
  const {
    data: curso,
    isLoading: loadingCurso,
    isError: cursoFailed,
    error: cursoError,
    refetch: refetchCurso,
  } = useCurso(cursoId);
  const {
    data: ciclos,
    isLoading: loadingCiclos,
    isError: ciclosFailed,
    error: ciclosError,
    refetch: refetchCiclos,
  } = useCiclos({ courseId: cursoId });

  const cicloActivo = (ciclos ?? []).find(
    (c) => c.status === 'DRAFT' || c.status === 'PENDING_APPROVAL' || c.status === 'APPROVED'
  ) ?? (ciclos ?? []).find((c) => c.status === 'REJECTED');

  if (loadingCurso) {
    return (
      <PageContainer>
        <Skeleton className="h-8 w-48 rounded-card" />
      </PageContainer>
    );
  }

  if (cursoFailed) {
    return (
      <PageContainer>
        <LoadErrorState
          error={cursoError}
          onRetry={refetchCurso}
          resource="el curso"
          backTo={`${basePath}/oferta-academica?tab=cursos`}
          backLabel="la oferta académica"
        />
      </PageContainer>
    );
  }

  return (
    <PageContainer
      title={curso?.name}
      description={`${formatCourseDuration(curso?.durationMonths)} · ${categoryLabel(curso?.area)}`}
      back={{ to: `${basePath}/oferta-academica?tab=cursos`, label: 'Oferta académica' }}
      action={
        (canEdit || basePath !== '/director') && (
          <div className="flex flex-wrap gap-2 max-sm:w-full">
            {canEdit && (
              <Button variant="outline" onClick={() => navigate(offerPaths(basePath).courseEdit(cursoId))}>
                <Pencil className="mr-1.5 h-4 w-4" />
                Editar datos
              </Button>
            )}
            {basePath !== '/director' && (
              <Button variant="primary" onClick={() => navigate(`${basePath}/oferta-academica/nuevo-ciclo`)}>
                Iniciar alta de ciclo
              </Button>
            )}
          </div>
        )
      }
    >
      <div className="flex flex-col gap-4">
        {loadingCiclos ? (
          <Skeleton className="h-[200px] w-full rounded-control" />
        ) : ciclosFailed ? (
          <LoadErrorState error={ciclosError} onRetry={refetchCiclos} resource="los ciclos" />
        ) : !cicloActivo ? (
          <Card className="p-6">
            <EmptyState title="No hay ningún ciclo activo para este curso." />
          </Card>
        ) : (
          <SeccionDetalle ciclo={cicloActivo} />
        )}
      </div>
    </PageContainer>
  );
}
