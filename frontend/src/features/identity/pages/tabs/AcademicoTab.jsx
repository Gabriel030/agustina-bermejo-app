import { TriangleAlert, BookOpen, GraduationCap } from 'lucide-react';
import { useMemo, useState } from 'react';
import { Card } from '@/components/Card';
import { StatCard } from '@/components/StatCard';
import { CohortCode } from '@/components/CohortCode';
import { StatusPill } from '@/components/StatusPill';
import { ProgressBar } from '@/components/ProgressBar';
import { Skeleton } from '@/components/Skeleton';
import { EmptyState } from '@/components/EmptyState';
import { Button } from '@/components/ui/button';
import { DataTable } from '@/components/table/DataTable';
import { useCan } from '@/hooks/useCan';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { FaltasDeMateria } from '@/features/attendance';
import { EnrollmentPicker } from '@/features/identity/components/EnrollmentPicker';
import { EnrollmentActionsMenu } from '@/features/identity/components/EnrollmentActionsMenu';
import { CompleteCohortDialog } from '@/features/identity/components/CompleteCohortDialog';
import { WithdrawEnrollmentDialog } from '@/features/identity/components/WithdrawEnrollmentDialog';
import { ChangeSectionSheet } from '@/components/ChangeSectionSheet';
import { useEnrollmentChangeFlow } from '@/features/identity/hooks/useEnrollmentChangeFlow';
import { hasAnyAction, isEnrollmentActionable, isSectionActionable, permissionsFor, sectionActionsOf } from '@/lib/enrollmentChanges';
import { useStudentRegularity } from '@/features/identity/hooks/useStudentRegularity';
import { describeRegularity } from '@/features/identity/lib/regularity';
import {
  useCourseProgress,
  useEnrollmentOptions,
  useProgramAttendanceSummary,
  useProgramProgress,
  useProgramSectionEnrollments,
} from '@/features/identity/hooks/useStudentAcademicRecord';
import {
  buildSubjectRows,
  describeCurricularPeriod,
  describeSectionStatus,
  formatAttendancePercent,
  formatDecimal,
  parseEnrollmentKey,
} from '@/features/identity/lib/academicRecord';
import { formatSeatHoldDeadline, isCourseSeatHeld } from '@/lib/courseSeatHold';
import { Notice } from '@/components/Notice';

const BIG_NUMBER = 'font-heading text-size-22 font-bold text-ink';

function LoadError({ onRetry }) {
  return (
    <EmptyState
      icon={TriangleAlert}
      title="No se pudo cargar el avance académico"
      description="Revisá tu conexión e intentá de nuevo."
      action={
        <Button type="button" variant="outline" onClick={onRetry}>
          Reintentar
        </Button>
      }
    />
  );
}

function SubjectDetail({ row, onViewGrades, absences }) {
  return (
    <div className="sticky left-0 flex w-fit max-w-[calc(100vw-4rem)] flex-col gap-1 p-3 text-size-13 text-ink-soft">
      {row.schedule && <span>{row.schedule}</span>}
      <span>
        {row.instructorTitular ? `Titular ${row.instructorTitular}` : 'Sin docente titular'}
        {row.instructorAdjunto ? ` · Adjunto ${row.instructorAdjunto}` : ''}
      </span>
      <Button type="button" variant="outline" className="mt-1 h-10 w-fit" onClick={() => onViewGrades(row.id)}>
        Ver notas →
      </Button>
      <FaltasDeMateria
        sectionEnrollmentId={row.id}
        studentName={absences.studentName}
        subjectLabel={`${row.subjectName} · Com. ${row.sectionName}`}
        canJustify={absences.canJustify}
        authorName={absences.authorName}
      />
    </div>
  );
}

function buildSubjectColumns(permissions, onAction) {
  const columns = [
    {
      id: 'subject',
      header: 'Materia',
      accessorFn: (row) => row.subjectName,
      enableSorting: false,
      meta: { sticky: true, cardTitle: true },
      cell: ({ row }) => (
        <div className="flex min-w-[8.5rem] max-w-[10rem] flex-col whitespace-normal">
          <span className="text-size-13 font-semibold leading-tight text-ink">{row.original.subjectName}</span>
          <span className="text-size-12 text-ink-faint">Com. {row.original.sectionName}</span>
        </div>
      ),
    },
    {
      id: 'year',
      header: 'Año',
      accessorFn: (row) => row.curricularYear ?? 0,
      enableSorting: false,
      meta: { filterable: true, filterTitle: 'Año', filterLabel: (value) => (value ? `${value}.º año` : 'Sin año') },
      cell: ({ row }) => (
        <span className="text-ink-faint">{describeCurricularPeriod(row.original.curricularYear, row.original.curricularTerm)}</span>
      ),
    },
    {
      id: 'status',
      header: 'Estado',
      accessorFn: (row) => row.status,
      enableSorting: false,
      meta: { filterable: true, filterTitle: 'Estado', filterLabel: (value) => describeSectionStatus(value).label },
      cell: ({ row }) => {
        const status = describeSectionStatus(row.original.status);
        return <StatusPill tone={status.tone}>{status.label}</StatusPill>;
      },
    },
    {
      id: 'attempt',
      header: 'Intento',
      enableSorting: false,
      meta: { align: 'right' },
      cell: ({ row }) => row.original.attemptNumber,
    },
    {
      id: 'finalScore',
      header: 'Nota final',
      enableSorting: false,
      meta: { align: 'right' },
      cell: ({ row }) => <b>{formatDecimal(row.original.finalScore)}</b>,
    },
    {
      id: 'attendance',
      header: 'Asist.',
      enableSorting: false,
      meta: { align: 'right' },
      cell: ({ row }) => formatAttendancePercent(row.original.attendancePercent),
    },
  ];
  if (!permissions) return columns;
  return [
    ...columns,
    {
      id: 'actions',
      header: () => <span className="sr-only">Acciones</span>,
      enableSorting: false,
      meta: { align: 'right', cardAction: true },
      cell: ({ row }) => (
        <EnrollmentActionsMenu
          actions={sectionActionsOf(row.original, permissions)}
          label={`Acciones de ${row.original.subjectName}, comisión ${row.original.sectionName}`}
          onSelect={(kind) => onAction(kind, row.original)}
        />
      ),
    },
  ];
}

function PendingList({ title, items }) {
  const [expanded, setExpanded] = useState(false);
  return (
    <div className="flex flex-col gap-2">
      <div className="flex items-center justify-between gap-2">
        <h2 className="font-heading text-size-15 font-semibold text-ink">
          {title} · {items.length}
        </h2>
        {items.length > 0 && (
          <Button type="button" variant="ghost" onClick={() => setExpanded((current) => !current)}>
            {expanded ? 'Ocultar' : 'Ver lista'}
          </Button>
        )}
      </div>
      {expanded && (
        <div className="flex flex-wrap gap-2">
          {items.map((name) => (
            <StatusPill key={name}>{name}</StatusPill>
          ))}
        </div>
      )}
    </div>
  );
}

function RegularityLine({ programEnrollmentId }) {
  const canView = useCan('certificate.regular_view');
  const { data } = useStudentRegularity('PROGRAM', programEnrollmentId, canView);
  if (!canView || !data) return null;
  const { label, tone, details } = describeRegularity(data);
  return (
    <div className="mt-2 flex flex-col items-start gap-1">
      <StatusPill tone={tone}>{label}</StatusPill>
      {details.length > 0 && <span className="text-size-12 text-ink-faint">{details.join(' · ')}</span>}
    </div>
  );
}

function ProgramRecord({ studentId, option, programEnrollmentId, onViewGrades, absences, permissions, flow }) {
  const [completingCohort, setCompletingCohort] = useState(false);
  const progress = useProgramProgress(programEnrollmentId);
  const sections = useProgramSectionEnrollments(programEnrollmentId);
  const attendance = useProgramAttendanceSummary(programEnrollmentId);
  const rows = useMemo(() => buildSubjectRows(sections.data, attendance.data), [sections.data, attendance.data]);
  const showActions = hasAnyAction(rows, permissions);
  const { startChange, startWithdraw } = flow;
  const columns = useMemo(
    () =>
      buildSubjectColumns(
        showActions ? permissions : null,
        (kind, row) => {
          if (kind === 'change-section') startChange(row);
          else
            startWithdraw({
              kind: 'withdraw-subject',
              id: row.id,
              name: `${row.subjectName} · Com. ${row.sectionName}`,
              waitlisted: row.status === 'WAITLISTED',
            });
        },
      ),
    [showActions, permissions, startChange, startWithdraw],
  );

  if (progress.isError || sections.isError) {
    return (
      <LoadError
        onRetry={() => {
          progress.refetch();
          sections.refetch();
        }}
      />
    );
  }

  const data = progress.data;
  const creditsPercent = data && data.creditosRequeridos > 0 ? (data.creditosAcumulados / data.creditosRequeridos) * 100 : 0;
  const usesCredits = data?.usesCredits !== false;

  const canWithdrawProgram = permissions.canWithdrawProgram && isEnrollmentActionable(option.status);

  return (
    <div className="flex flex-col gap-4">
      {canWithdrawProgram && (
        <div className="flex items-center justify-end">
          <EnrollmentActionsMenu
            actions={[{ kind: 'withdraw-program', label: 'Dar de baja de la carrera', destructive: true, disabledReason: null }]}
            label={`Acciones de la carrera ${option.name}`}
            onSelect={() =>
              flow.startWithdraw({ kind: 'withdraw-program', id: programEnrollmentId, name: option.name })
            }
          />
        </div>
      )}
      <div className="flex flex-wrap items-center gap-2 text-size-13 text-ink-faint">
        <span>Cohorte</span>
        <CohortCode code={option.cohortCode} missingLabel="Sin cohorte" />
        {!option.cohortCode &&
          (permissions.canCompleteCohort ? (
            <Button type="button" variant="outline" onClick={() => setCompletingCohort(true)}>
              Completar
            </Button>
          ) : (
            <span>Lo completa Administrativo</span>
          ))}
      </div>
      {!option.cohortCode && permissions.canCompleteCohort && (
        <CompleteCohortDialog
          open={completingCohort}
          onOpenChange={setCompletingCohort}
          studentId={studentId}
          programEnrollmentId={programEnrollmentId}
        />
      )}
      <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
        {progress.isLoading ? (
          [1, 2, 3, 4].map((item) => <Skeleton key={item} className="h-24 w-full rounded-card" />)
        ) : (
          <>
            {usesCredits ? (
              <StatCard label="Créditos">
                <span className={BIG_NUMBER}>{data.creditosAcumulados}</span>
                <span className="text-size-13 text-ink-faint"> / {data.creditosRequeridos}</span>
                <ProgressBar value={creditsPercent} showValue={false} className="mt-2" label="Avance de créditos" />
              </StatCard>
            ) : (
              <StatCard label="Obligatorias pendientes">
                <span className={BIG_NUMBER}>{data.obligatoriasPendientes.length}</span>
              </StatCard>
            )}
            <StatCard label="Promedio general">
              <span className={BIG_NUMBER}>{formatDecimal(data.promedioGeneral)}</span>
            </StatCard>
            <StatCard label="Condición">
              <StatusPill tone={data.hasActiveCoursework ? 'success' : 'neutral'}>
                {data.hasActiveCoursework ? 'Con cursada activa' : 'Sin cursada activa'}
              </StatusPill>
              <RegularityLine programEnrollmentId={programEnrollmentId} />
            </StatCard>
            <StatCard label="Elegible para egresar">
              <StatusPill tone={data.elegibleParaCompletar ? 'success' : 'neutral'}>
                {data.elegibleParaCompletar ? 'Sí' : 'Todavía no'}
              </StatusPill>
            </StatCard>
          </>
        )}
      </div>

      <Card className="flex min-w-0 flex-col gap-2 p-3 sm:p-5">
        <h2 className="font-heading text-size-15 font-semibold text-ink">Cursadas</h2>
        <DataTable
          columns={columns}
          data={rows}
          getRowId={(row) => String(row.id)}
          isLoading={sections.isLoading}
          minWidth={0}
          expandLabel="Ver detalle de la cursada"
          emptyState={<EmptyState icon={BookOpen} title="Sin cursadas" description="Todavía no se inscribió a ninguna materia." />}
          renderExpanded={(row) => <SubjectDetail row={row.original} onViewGrades={onViewGrades} absences={absences} />}
        />
      </Card>

      {data && (
        <Card className="flex flex-col gap-4 p-5">
          <PendingList title="Obligatorias pendientes" items={data.obligatoriasPendientes ?? []} />
          {(data.gruposElectivos ?? []).length > 0 && (
            <div className="flex flex-col gap-2">
              <h2 className="font-heading text-size-15 font-semibold text-ink">Grupos de electivas</h2>
              {data.gruposElectivos.map((group) => (
                <div key={group.electiveGroupId} className="flex items-center gap-2 text-size-13">
                  <span className="min-w-0 flex-1 text-ink">{group.electiveGroupName}</span>
                  <span className="text-ink-faint">
                    {group.cantidadAprobada} de {group.minRequired}
                  </span>
                  <StatusPill tone={group.cumplido ? 'success' : 'warning'}>{group.cumplido ? 'Cumplido' : 'Falta'}</StatusPill>
                </div>
              ))}
            </div>
          )}
        </Card>
      )}
    </div>
  );
}

function CourseRecord({ option, courseEnrollmentId, permissions, flow, onViewPayments }) {
  const progress = useCourseProgress(courseEnrollmentId);

  if (progress.isError) return <LoadError onRetry={() => progress.refetch()} />;
  if (progress.isLoading) {
    return (
      <div className="grid grid-cols-2 gap-3">
        <Skeleton className="h-24 w-full rounded-card" />
        <Skeleton className="h-24 w-full rounded-card" />
      </div>
    );
  }
  const data = progress.data;
  const modules = data.moduleEnrollments ?? [];
  const held = isCourseSeatHeld(option);
  const canWithdrawCourse = permissions.canWithdrawCourse && (isEnrollmentActionable(option.status) || held);
  const withdrawLabel = held ? 'Cancelar reserva' : 'Dar de baja del curso';
  return (
    <div className="flex flex-col gap-4">
      {held && (
        <Notice tone="warning" title="Pendiente de pago.">
          El lugar está reservado hasta el {formatSeatHoldDeadline(option.paymentDueAt)}. Se confirma al registrar el pago de los
          meses ya cursados y el mes en curso.
          {onViewPayments && (
            <Button variant="outline" className="mt-2 flex" onClick={onViewPayments}>
              Ver lo que falta pagar
            </Button>
          )}
        </Notice>
      )}
      {canWithdrawCourse && (
        <div className="flex items-center justify-end">
          <EnrollmentActionsMenu
            actions={[{ kind: 'withdraw-course', label: withdrawLabel, destructive: true, disabledReason: null }]}
            label={`Acciones del curso ${option.name}`}
            onSelect={() =>
              flow.startWithdraw({ kind: 'withdraw-course', id: courseEnrollmentId, name: option.name })
            }
          />
        </div>
      )}
      <div className="grid grid-cols-2 gap-3">
        <StatCard label="Módulos pendientes">
          <span className={BIG_NUMBER}>{data.modulosPendientes.length}</span>
        </StatCard>
        <StatCard label="Elegible para completar">
          <StatusPill tone={data.elegibleParaCompletar ? 'success' : 'neutral'}>
            {data.elegibleParaCompletar ? 'Sí' : 'Todavía no'}
          </StatusPill>
        </StatCard>
      </div>
      <Card className="flex flex-col gap-4 p-5">
        <PendingList title="Módulos pendientes" items={data.modulosPendientes} />
      </Card>
      {modules.length > 0 && (
        <Card className="flex flex-col gap-2 p-5">
          <h2 className="font-heading text-size-15 font-semibold text-ink">Módulos</h2>
          {modules.map((module) => {
            const status = describeSectionStatus(module.status);
            const actions =
              permissions.canWithdrawModule && isSectionActionable(module.status)
                ? [{ kind: 'withdraw-module', label: 'Dar de baja del módulo', destructive: true, disabledReason: null }]
                : [];
            return (
              <div key={module.sectionEnrollmentId} className="flex items-center gap-2 text-size-13">
                <span className="min-w-0 flex-1 text-ink">
                  {module.moduleName}
                  <span className="ml-2 text-size-12 text-ink-faint">Com. {module.sectionName}</span>
                </span>
                <StatusPill tone={status.tone}>{status.label}</StatusPill>
                <EnrollmentActionsMenu
                  actions={actions}
                  label={`Acciones del módulo ${module.moduleName}`}
                  onSelect={() =>
                    flow.startWithdraw({
                      kind: 'withdraw-module',
                      id: module.sectionEnrollmentId,
                      name: `${module.moduleName} · Com. ${module.sectionName}`,
                      waitlisted: module.status === 'WAITLISTED',
                    })
                  }
                />
              </div>
            );
          })}
        </Card>
      )}
    </div>
  );
}

export function AcademicoTab({ studentId, enrollmentKey, onEnrollmentChange, onViewGrades, onViewPayments, absences }) {
  const { options, isLoading, isError, refetch } = useEnrollmentOptions(studentId);
  const { permissionCodes } = useMyPermissions();
  const permissions = useMemo(() => permissionsFor(permissionCodes), [permissionCodes]);
  const flow = useEnrollmentChangeFlow(studentId);

  if (isLoading) {
    return (
      <div className="flex flex-col gap-3" aria-busy="true" aria-label="Cargando">
        <Skeleton className="h-10 w-full max-w-md" />
        <Skeleton className="h-24 w-full" />
      </div>
    );
  }
  if (isError) return <LoadError onRetry={() => refetch()} />;
  if (!options.length) {
    return (
      <EmptyState icon={GraduationCap} title="Sin inscripciones" description="Este alumno todavía no se inscribió a una carrera ni a un curso." />
    );
  }

  const selected = options.find((option) => option.key === enrollmentKey) ?? options[0];
  const { kind, id } = parseEnrollmentKey(selected.key);

  return (
    <div className="flex flex-col gap-4">
      <EnrollmentPicker id="academic-enrollment" label="Inscripción" options={options} value={selected.key} onChange={onEnrollmentChange} />
      {kind === 'program' ? (
        <ProgramRecord
          key={selected.key}
          studentId={studentId}
          option={selected}
          permissions={permissions}
          flow={flow}
          programEnrollmentId={id}
          absences={absences}
          onViewGrades={(sectionEnrollmentId) => onViewGrades(selected.key, sectionEnrollmentId)}
        />
      ) : (
        <CourseRecord
          key={selected.key}
          option={selected}
          permissions={permissions}
          flow={flow}
          courseEnrollmentId={id}
          onViewPayments={onViewPayments}
        />
      )}
      <span className="sr-only" role="status" aria-live="polite">
        {flow.announcement}
      </span>
      <WithdrawEnrollmentDialog
        key={flow.withdrawTarget ? `${flow.withdrawTarget.kind}-${flow.withdrawTarget.id}` : 'withdraw-none'}
        target={flow.withdrawTarget}
        onClose={flow.closeWithdraw}
        onConfirm={flow.confirmWithdraw}
        pending={flow.withdrawPending}
        serverError={flow.serverError}
      />
      <ChangeSectionSheet
        key={flow.changeRow ? flow.changeRow.id : 'change-none'}
        row={flow.changeRow}
        onClose={flow.closeChange}
        onSubmit={flow.confirmChange}
        pending={flow.changePending}
        serverError={flow.serverError}
        onChooseAnother={flow.clearServerError}
      />
    </div>
  );
}
