import { useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import { ClipboardList, Pencil, Plus } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { CourseEditionEditor } from '@/features/academic-structure/components/CourseEditionEditor';
import { CourseEditionMoreActions } from '@/features/academic-structure/components/CourseEditionMoreActions';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { FichaCard } from '@/features/academic-structure/components/OfferingFicha';
import { RejectionReasonNotice } from '@/features/academic-structure/components/RejectionReasonNotice';
import { ResumeCycleButton } from '@/features/academic-structure/components/ResumeCycleButton';
import { SectionPendingScheduleNotice } from '@/features/academic-structure/components/SectionPendingScheduleNotice';
import { SectionPreceptorsEditor } from '@/features/academic-structure/components/SectionPreceptorsEditor';
import { SectionScheduleRequestAction } from '@/features/academic-structure/components/SectionScheduleRequestAction';
import { useCicloSecciones, useCiclos } from '@/features/academic-structure/hooks/useCiclos';
import { COURSE_OPENER_ROLES } from '@/features/academic-structure/lib/courseOpening';
import { EDIT_LOCK_HINT_ID } from '@/features/academic-structure/lib/editLock';
import { useActiveRole } from '@/hooks/useActiveRole';
import { useScreenLink } from '@/hooks/useScreenLink';

const CYCLE_STATUS = {
  DRAFT: { label: 'En construcción', tone: 'neutral' },
  PENDING_APPROVAL: { label: 'En revisión', tone: 'warning' },
  APPROVED: { label: 'Aprobado', tone: 'success' },
  REJECTED: { label: 'Rechazado', tone: 'danger' },
  CLOSED: { label: 'Cerrado', tone: 'neutral' },
  SUSPENDED: { label: 'Suspendido', tone: 'danger' },
};
const DAY_LABELS = {
  MONDAY: 'Lunes', TUESDAY: 'Martes', WEDNESDAY: 'Miércoles',
  THURSDAY: 'Jueves', FRIDAY: 'Viernes', SATURDAY: 'Sábado', SUNDAY: 'Domingo',
};
const PRECEPTOR_MANAGER_ROLES = ['director', 'administrativo', 'subdirector'];
const ENROLLED_ROLES = ['director', 'preceptor'];
const TITLE = 'Comisión';
const formatTime = (time) => time?.slice(0, 5) ?? '—';
const lockPropsFor = (locked) => (locked ? { disabled: true, 'aria-describedby': EDIT_LOCK_HINT_ID } : {});

function Fact({ label, children }) {
  return (
    <div className="min-w-0">
      <dt className="text-size-12 font-semibold text-ink-faint">{label}</dt>
      <dd className="mt-0.5 text-size-13-5 text-ink">{children}</dd>
    </div>
  );
}

function CycleSection({ cycle, locked }) {
  const { roleBase } = useActiveRole();
  const screenLink = useScreenLink();
  const { data: sections, isLoading, isError, error, refetch } = useCicloSecciones(cycle.id);
  const [editingPreceptors, setEditingPreceptors] = useState(false);
  const editButton = useRef(null);

  function closePreceptorsEditor() {
    setEditingPreceptors(false);
    requestAnimationFrame(() => editButton.current?.focus());
  }

  if (isLoading) return <Skeleton className="h-[120px] w-full rounded-control" />;
  if (isError) return <LoadErrorState error={error} onRetry={refetch} resource="la comisión" />;

  const section = sections?.[0];
  if (!section) {
    const resumes = cycle.status === 'DRAFT' || cycle.status === 'REJECTED';
    const path = screenLink(
      'oferta-academica/nuevo-ciclo',
      `oferta-academica/nuevo-ciclo?${resumes ? `cicloId=${cycle.id}` : `courseId=${cycle.courseId}`}`,
    );
    return (
      <EmptyState
        title="Este ciclo aún no tiene comisión cargada."
        className="py-4"
        description={path ? undefined : 'La carga Preceptoría o Dirección.'}
        action={path && (locked ? (
          <Button variant="outline" size="sm" disabled>{resumes ? 'Cargar comisión' : 'Abrir comisión'}</Button>
        ) : (
          <Button variant="outline" size="sm" asChild>
            <Link to={path}>{resumes ? 'Cargar comisión' : 'Abrir comisión'}</Link>
          </Button>
        ))}
      />
    );
  }

  const preceptors = section.preceptors ?? [];
  const slot = section.slots?.[0];
  const canManagePreceptors = PRECEPTOR_MANAGER_ROLES.includes(roleBase);
  const showEditor = editingPreceptors && canManagePreceptors && !locked;
  const lockProps = lockPropsFor(locked);
  const enrolledLink = `/oferta-academica/ciclos/${cycle.id}/comisiones/${section.id}/inscriptos`;

  return (
    <div className="flex flex-col gap-4">
      <dl className="grid grid-cols-1 gap-x-8 gap-y-3 md:grid-cols-3">
        <Fact label="Comisión">{[section.name, section.code].filter(Boolean).join(' · ')}</Fact>
        <Fact label="Cupo de la comisión">{section.capacity} alumnos</Fact>
        {slot && (
          <>
            <Fact label="Aula">{slot.classroomName}</Fact>
            <Fact label="Horario">
              {DAY_LABELS[slot.dayOfWeek]} {formatTime(slot.startTime)}–{formatTime(slot.endTime)}
            </Fact>
          </>
        )}
        {section.instructors?.length > 0 && (
          <Fact label="Docente">{section.instructors.find((instructor) => instructor.role === 'LEAD')?.name ?? '—'}</Fact>
        )}
        {!showEditor && (
          <Fact label="Preceptores">
            {preceptors.length === 0 ? (
              <StatusPill tone="warning">Sin preceptor</StatusPill>
            ) : (
              preceptors.map((preceptor) => preceptor.personName).join(', ')
            )}
          </Fact>
        )}
      </dl>
      {showEditor && (
        <SectionPreceptorsEditor section={section} cycleId={cycle.id} sectionKind="course-sections" onClose={closePreceptorsEditor} />
      )}
      <div className="flex flex-wrap gap-2 empty:hidden">
        {ENROLLED_ROLES.includes(roleBase) && (locked ? (
          <Button variant="outline" size="sm" {...lockProps}>
            <ClipboardList className="mr-1.5 h-3.5 w-3.5" />
            Inscriptos
          </Button>
        ) : (
          <Button variant="outline" size="sm" asChild>
            <Link to={enrolledLink}>
              <ClipboardList className="mr-1.5 h-3.5 w-3.5" />
              Inscriptos
            </Link>
          </Button>
        ))}
        {canManagePreceptors && !showEditor && (
          <Button ref={editButton} variant="outline" size="sm" onClick={() => setEditingPreceptors(true)} {...lockProps}>
            {preceptors.length === 0 ? <Plus className="mr-1.5 h-3.5 w-3.5" /> : <Pencil className="mr-1.5 h-3.5 w-3.5" />}
            {preceptors.length === 0 ? 'Asignar preceptor' : 'Preceptores'}
          </Button>
        )}
        {roleBase !== 'director' && <SectionScheduleRequestAction section={section} cycle={cycle} sectionKind="COURSE" {...lockProps} />}
      </div>
      {section.pendingApproval && !section.pendingModification && (
        <StatusPill tone="accent" icon={null} className="w-fit">Modificación pendiente de aprobación</StatusPill>
      )}
      <div className="empty:hidden">
        <SectionPendingScheduleNotice section={section} />
      </div>
    </div>
  );
}

export function CourseCycleCard({ courseId, cycleId, locked }) {
  const { roleBase } = useActiveRole();
  const { data: cycles, isLoading, isError, error, refetch } = useCiclos({ courseId });
  const cycle = cycles?.find((candidate) => String(candidate.id) === String(cycleId));
  const lockProps = lockPropsFor(locked);
  const { permissionCodes } = useMyPermissions();
  const [editing, setEditing] = useState(false);
  const canEdit = !!cycle && !['CLOSED', 'SUSPENDED'].includes(cycle.status) && COURSE_OPENER_ROLES.includes(roleBase)
    && !!permissionCodes?.has('academicstructure.manage_offering_cycle');

  if (editing && cycle && !locked) {
    return <CourseEditionEditor cycle={cycle} onClose={() => setEditing(false)} />;
  }

  return (
    <FichaCard title={TITLE}>
      {isLoading ? (
        <Skeleton className="h-[120px] w-full rounded-control" />
      ) : isError ? (
        <LoadErrorState error={error} onRetry={refetch} resource="la comisión" />
      ) : !cycle ? (
        <EmptyState title="Esta comisión no existe en este curso." />
      ) : (
        <>
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <div className="flex flex-wrap items-center gap-2">
                <span className="text-size-13-5 font-semibold text-ink">{cycle.termName}</span>
                <StatusPill tone={CYCLE_STATUS[cycle.status]?.tone ?? 'neutral'}>
                  {CYCLE_STATUS[cycle.status]?.label ?? cycle.status}
                </StatusPill>
              </div>
              <div className="mt-0.5 text-size-12 text-ink-faint">Creado por {cycle.createdByName}</div>
            </div>
            <div className="flex flex-wrap gap-2">
              {COURSE_OPENER_ROLES.includes(roleBase) && <ResumeCycleButton cycle={cycle} {...lockProps} />}
              {COURSE_OPENER_ROLES.includes(roleBase) && !!permissionCodes?.has('academicstructure.manage_offering_cycle') && !locked && (
                <CourseEditionMoreActions courseId={courseId} cycle={cycle} />
              )}
              {canEdit && (
                <Button variant="primary" size="sm" className="min-h-11" onClick={() => setEditing(true)} {...lockProps}>
                  <Pencil className="mr-1.5 h-3.5 w-3.5" />
                  Editar comisión
                </Button>
              )}
            </div>
          </div>
          <RejectionReasonNotice cycle={cycle} />
          <CycleSection cycle={cycle} locked={locked} />
        </>
      )}
    </FichaCard>
  );
}
