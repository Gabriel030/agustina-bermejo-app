import { useRef, useState } from 'react';
import { useNavigate, useParams, Link } from 'react-router-dom';
import { ChevronRight, Users, Calendar, ClipboardList, Pencil, Plus } from 'lucide-react';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { StatusPill } from '@/components/StatusPill';
import { ChoiceChip } from '@/components/ChoiceChip';
import { Skeleton } from '@/components/Skeleton';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Button } from '@/components/ui/button';
import { usePrograma } from '@/hooks/useCatalogo';
import { useCiclos, useCicloSecciones } from '@/features/academic-structure/hooks/useCiclos';
import { categoryLabel } from '@/features/academic-structure/lib/categoryOptions';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { canEditOffer, offerPaths } from '@/features/academic-structure/lib/offerPaths';
import { useRoleBasePath } from '@/features/academic-structure/hooks/useRoleBasePath';
import { ResumeCycleButton } from '@/features/academic-structure/components/ResumeCycleButton';
import { RejectionReasonNotice } from '@/features/academic-structure/components/RejectionReasonNotice';
import { SectionScheduleRequestAction } from '@/features/academic-structure/components/SectionScheduleRequestAction';
import { SectionPreceptorsEditor } from '@/features/academic-structure/components/SectionPreceptorsEditor';
import { SectionPendingScheduleNotice } from '@/features/academic-structure/components/SectionPendingScheduleNotice';
import { ProgramAttendanceRegimeCard } from '@/features/academic-structure/components/ProgramAttendanceRegimeCard';

const CICLO_STATUS_CONFIG = {
  DRAFT: { label: 'En construcción', tone: 'neutral' },
  PENDING_APPROVAL: { label: 'En revisión', tone: 'warning' },
  APPROVED: { label: 'Aprobado', tone: 'success' },
  REJECTED: { label: 'Rechazado', tone: 'danger' },
  CLOSED: { label: 'Cerrado', tone: 'neutral' },
};

const SECCION_STATUS_CONFIG = {
  ACTIVE: { label: 'Activa', tone: 'success' },
  INACTIVE: { label: 'Inactiva', tone: 'neutral' },
};

const DIA_LABELS = {
  MONDAY: 'Lun', TUESDAY: 'Mar', WEDNESDAY: 'Mié',
  THURSDAY: 'Jue', FRIDAY: 'Vie', SATURDAY: 'Sáb', SUNDAY: 'Dom',
};

function formatHora(t) {
  return t?.slice(0, 5) ?? '—';
}

const PRECEPTOR_MANAGER_BASE_PATHS = ['/director', '/administrativo', '/subdirector'];

function FilaSeccion({ seccion, ciclo, editingId, onEdit, onCloseEdit }) {
  const cicloId = ciclo.id;
  const basePath = useRoleBasePath();
  const cfg = SECCION_STATUS_CONFIG[seccion.status] ?? { label: seccion.status, tone: 'neutral' };
  const titular = seccion.instructors?.find((i) => i.role === 'LEAD');
  const slotsPrimero = seccion.slots?.[0];
  const canManagePreceptors = PRECEPTOR_MANAGER_BASE_PATHS.includes(basePath);
  const editing = canManagePreceptors && editingId === seccion.id;
  const locked = editingId !== null && !editing;
  const preceptors = seccion.preceptors ?? [];
  const editButton = useRef(null);

  function handleClose() {
    onCloseEdit();
    requestAnimationFrame(() => editButton.current?.focus());
  }

  return (
    <div className="rounded-control border border-surface-border px-4 py-3">
      <div className="flex items-start justify-between gap-4">
        <div className="min-w-0">
          <div className="flex items-center gap-2">
            <span className="font-heading text-size-13-5 font-semibold text-ink">{seccion.subjectName}</span>
            <span className="text-size-12 text-ink-faint">· {[seccion.name, seccion.code].filter(Boolean).join(' · ')}</span>
            {seccion.pendingApproval && (
              <StatusPill tone="accent" className="text-size-12">Modificación pendiente</StatusPill>
            )}
          </div>
          {titular && (
            <div className="mt-0.5 text-size-12 text-ink-faint">Titular: {titular.name}</div>
          )}
          {slotsPrimero && (
            <div className="mt-0.5 text-size-12 text-ink-soft">
              {DIA_LABELS[slotsPrimero.dayOfWeek]} {formatHora(slotsPrimero.startTime)}–{formatHora(slotsPrimero.endTime)} · {slotsPrimero.classroomName}
            </div>
          )}
        </div>
        <div className="flex shrink-0 items-center gap-2">
          <div className="flex items-center gap-1 text-size-12 text-ink-faint">
            <Users className="h-3.5 w-3.5" />
            {seccion.capacity}
          </div>
          <StatusPill tone={cfg.tone}>{cfg.label}</StatusPill>
        </div>
      </div>
      {editing ? (
        <SectionPreceptorsEditor section={seccion} cycleId={cicloId} onClose={handleClose} />
      ) : (
        <div className="mt-2 flex flex-wrap items-center gap-2 text-size-13">
          <span className="text-ink-faint">Preceptores</span>
          {preceptors.length === 0 ? (
            <StatusPill tone="warning">Sin preceptor</StatusPill>
          ) : (
            <span className="text-ink">{preceptors.map((p) => p.personName).join(', ')}</span>
          )}
        </div>
      )}
      <div className="mt-2 flex flex-wrap gap-2">
        <Button variant="outline" size="sm" asChild>
          <Link to={`${basePath}/oferta-academica/ciclos/${cicloId}/comisiones/${seccion.id}/inscriptos`}>
            <ClipboardList className="mr-1.5 h-3.5 w-3.5" />
            Inscriptos
          </Link>
        </Button>
        {canManagePreceptors && !editing && (
          <Button
            ref={editButton}
            variant="outline"
            size="sm"
            disabled={locked}
            title={locked ? 'Guardá o cancelá la edición abierta' : undefined}
            onClick={() => onEdit(seccion.id)}
          >
            {preceptors.length === 0 ? (
              <Plus className="mr-1.5 h-3.5 w-3.5" />
            ) : (
              <Pencil className="mr-1.5 h-3.5 w-3.5" />
            )}
            {preceptors.length === 0 ? 'Asignar preceptor' : 'Preceptores'}
          </Button>
        )}
        {basePath !== '/director' && <SectionScheduleRequestAction section={seccion} cycle={ciclo} />}
      </div>
      <SectionPendingScheduleNotice section={seccion} />
    </div>
  );
}

function PanelCiclo({ ciclo }) {
  const basePath = useRoleBasePath();
  const navigate = useNavigate();
  const cfg = CICLO_STATUS_CONFIG[ciclo.status] ?? { label: ciclo.status, tone: 'neutral' };
  const { data: secciones, isLoading, isError, error, refetch } = useCicloSecciones(ciclo.id);
  const [editingId, setEditingId] = useState(null);

  return (
    <Card className="flex flex-col gap-4 p-4">
      <div className="flex items-center justify-between">
        <div>
          <div className="flex items-center gap-2">
            <span className="font-heading text-size-15 font-semibold text-ink">{ciclo.termName}</span>
            <StatusPill tone={cfg.tone}>{cfg.label}</StatusPill>
          </div>
          <div className="mt-0.5 text-size-12 text-ink-faint">Creado por {ciclo.createdByName}</div>
        </div>
        <div className="flex flex-wrap justify-end gap-2">
          <ResumeCycleButton cycle={ciclo} />
          <Button
            variant="ghost"
            size="sm"
            onClick={() => navigate(`${basePath}/oferta-academica/calendario?termId=${ciclo.termId}`)}
          >
            <Calendar className="mr-1.5 h-3.5 w-3.5" />
            Calendario
          </Button>
        </div>
      </div>

      <RejectionReasonNotice cycle={ciclo} />

      {isLoading ? (
        <div className="flex flex-col gap-2">
          {Array.from({ length: 3 }).map((_, i) => <Skeleton key={i} className="h-[72px] w-full rounded-control" />)}
        </div>
      ) : isError ? (
        <LoadErrorState error={error} onRetry={refetch} resource="las comisiones" bare />
      ) : !secciones?.length ? (
        <EmptyState title="Este ciclo aún no tiene comisiones." className="py-6" />
      ) : (
        <div className="flex flex-col gap-2">
          {secciones.map((s) => (
            <FilaSeccion
              key={s.id}
              seccion={s}
              ciclo={ciclo}
              editingId={editingId}
              onEdit={setEditingId}
              onCloseEdit={() => setEditingId(null)}
            />
          ))}
        </div>
      )}
    </Card>
  );
}

export function PreceptorDetalleCarrera() {
  const basePath = useRoleBasePath();
  const { permissionCodes } = useMyPermissions();
  const canEdit = canEditOffer(permissionCodes, basePath, 'academicstructure.manage_programs');
  const { programaId } = useParams();
  const navigate = useNavigate();
  const {
    data: programa,
    isLoading: loadingPrograma,
    isError: programaFailed,
    error: programaError,
    refetch: refetchPrograma,
  } = usePrograma(programaId);
  const {
    data: ciclos,
    isLoading: loadingCiclos,
    isError: ciclosFailed,
    error: ciclosError,
    refetch: refetchCiclos,
  } = useCiclos({ programId: programaId });
  const [verAnteriores, setVerAnteriores] = useState(false);

  const ciclosActivos = (ciclos ?? []).filter(
    (c) => c.status === 'DRAFT' || c.status === 'PENDING_APPROVAL' || c.status === 'APPROVED'
  );
  const ciclosAnteriores = (ciclos ?? []).filter(
    (c) => c.status === 'REJECTED' || c.status === 'CLOSED'
  );
  const ciclosMostrados = verAnteriores ? ciclosAnteriores : ciclosActivos;

  if (loadingPrograma) {
    return (
      <PageContainer>
        <Skeleton className="h-8 w-48 rounded-card" />
      </PageContainer>
    );
  }

  if (programaFailed) {
    return (
      <PageContainer>
        <LoadErrorState
          error={programaError}
          onRetry={refetchPrograma}
          resource="la carrera"
          backTo={`${basePath}/oferta-academica?tab=carreras`}
          backLabel="la oferta académica"
        />
      </PageContainer>
    );
  }

  return (
    <PageContainer
      title={programa?.name}
      description={`${programa?.totalYears} ${programa?.totalYears === 1 ? 'año' : 'años'} · ${categoryLabel(programa?.area)}`}
      back={{ to: `${basePath}/oferta-academica?tab=carreras`, label: 'Oferta académica' }}
      action={
        (canEdit || basePath !== '/director') && (
          <div className="flex flex-wrap gap-2 max-sm:w-full">
            {canEdit && (
              <Button variant="outline" onClick={() => navigate(offerPaths(basePath).programEdit(programaId))}>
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
        <ProgramAttendanceRegimeCard programId={programaId} canEdit={basePath === '/director'} />
        <div className="flex gap-2 border-b border-surface-border pb-2">
          <ChoiceChip tone="text" selected={!verAnteriores} onClick={() => setVerAnteriores(false)}>
            Actuales
          </ChoiceChip>
          <ChoiceChip tone="text" selected={verAnteriores} onClick={() => setVerAnteriores(true)}>
            Anteriores
          </ChoiceChip>
        </div>

        {loadingCiclos ? (
          <div className="flex flex-col gap-3">
            <Skeleton className="h-[200px] w-full rounded-control" />
          </div>
        ) : ciclosFailed ? (
          <LoadErrorState error={ciclosError} onRetry={refetchCiclos} resource="los ciclos" />
        ) : !ciclosMostrados.length ? (
          <Card className="p-6">
            <EmptyState
              title={verAnteriores ? 'No hay ciclos anteriores.' : 'No hay ciclos activos para esta carrera.'}
            />
          </Card>
        ) : (
          <div className="flex flex-col gap-4">
            {ciclosMostrados.map((ciclo) => (
              <PanelCiclo key={ciclo.id} ciclo={ciclo} />
            ))}
          </div>
        )}
      </div>
    </PageContainer>
  );
}
