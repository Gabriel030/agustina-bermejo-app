import { TriangleAlert, Users, ClipboardList } from 'lucide-react';
import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { toast } from '@/components/ui/toast-store';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { Skeleton } from '@/components/Skeleton';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { describeError } from '@/api/describeError';
import { Button } from '@/components/ui/button';
import { Notice } from '@/components/Notice';
import { formatearFecha } from '@/lib/comisiones';
import { useUnsavedChangesGuard } from '@/features/evaluation/hooks/useUnsavedChangesGuard';
import { usePublishGradeItem, useSaveGradeCells, useSubmitGradeItem, useTeacherGradeGrid } from '../hooks/useTeacherGradeGrid';
import {
  collectPendingJobs,
  columnLoadSummary,
  gradeColumnLabel,
  hasInvalidDraft,
  isColumnPending,
  isColumnReturned,
  patchDraft,
  SECRETARIAT_AUTHORIZATION,
  pruneLockedDrafts,
  schemeSummary,
  settleDraft,
  summarizePublication,
  summarizeSubmission,
  summarizeSave,
} from '../lib/gradeGrid';
import { GradeGridTable } from './GradeGridTable';
import { GradeStudentSheet } from './GradeStudentSheet';

function PublishDialog({ column, students, pending, needsAuthorization, onCancel, onConfirm }) {
  const label = column ? gradeColumnLabel(column) : '';
  const { loaded, missing } = column ? columnLoadSummary(students, column) : { loaded: 0, missing: 0 };
  return (
    <ConfirmActionDialog
      open={Boolean(column)}
      onOpenChange={(open) => !open && onCancel()}
      title={needsAuthorization ? `Enviar ${label} a autorización` : `Publicar ${label}`}
      description={
        needsAuthorization
          ? `${loaded === 1 ? '1 nota' : `${loaded} notas`}. Mientras estén pendientes no podés editarlas.`
          : `Vas a publicar ${loaded === 1 ? '1 nota' : `${loaded} notas`}. Los alumnos las van a ver y la columna queda bloqueada: no se puede cargar ni editar. Esto no se puede deshacer desde acá.`
      }
      confirmLabel={needsAuthorization ? 'Enviar' : 'Publicar'}
      confirmVariant="primary"
      pending={pending}
      onConfirm={onConfirm}
    >
      {missing > 0 && (
        <p className="text-size-12-5 text-warning">
          {missing === 1 ? '1 alumno todavía no tiene nota' : `${missing} alumnos todavía no tienen nota`} en {label}{needsAuthorization ? '.' : ' y ya no podrás cargarla.'}
        </p>
      )}
    </ConfirmActionDialog>
  );
}

export function TeacherGradeGrid({ sectionId, kind, onDirtyChange }) {
  const { data: grid, isLoading, isError, refetch } = useTeacherGradeGrid(sectionId, kind);
  const saveGradeCells = useSaveGradeCells(sectionId, kind);
  const publishGradeItem = usePublishGradeItem(sectionId, kind);
  const submitGradeItem = useSubmitGradeItem(sectionId, kind);
  const [publishing, setPublishing] = useState(null);
  const [rawDrafts, setDrafts] = useState({});
  const [statuses, setStatuses] = useState({});
  const [openEnrollmentId, setOpenEnrollmentId] = useState(null);
  const clearTimer = useRef(null);

  const needsAuthorization = grid?.gradePublicationCircuit === SECRETARIAT_AUTHORIZATION;
  const students = useMemo(() => grid?.students ?? [], [grid]);
  const columns = useMemo(() => grid?.columns ?? [], [grid]);
  const drafts = useMemo(() => pruneLockedDrafts(rawDrafts, columns), [rawDrafts, columns]);
  const jobs = useMemo(
    () => collectPendingJobs({ students, columns, drafts, statuses }),
    [students, columns, drafts, statuses],
  );
  const invalid = hasInvalidDraft(drafts);
  const dirty = Object.keys(drafts).length > 0;

  useUnsavedChangesGuard(dirty);
  useEffect(() => {
    onDirtyChange?.(dirty);
  }, [dirty, onDirtyChange]);
  useEffect(() => () => clearTimeout(clearTimer.current), []);

  function confirmPublish() {
    const target = publishing;
    (needsAuthorization ? submitGradeItem : publishGradeItem).mutate(
      { gradeType: target.type, sequenceNumber: target.sequenceNumber },
      {
        onSuccess: (result) => {
          toast.success(needsAuthorization ? summarizeSubmission(result) : summarizePublication(result));
          setPublishing(null);
        },
        onError: (error) => {
          toast.error(describeError(error).message);
          setPublishing(null);
        },
      },
    );
  }

  const changeDraft = useCallback((key, saved, patch) => {
    setDrafts((current) => patchDraft(current, key, saved, patch));
    setStatuses((current) => (current[key] ? { ...current, [key]: undefined } : current));
  }, []);
  const settle = useCallback((key) => setDrafts((current) => settleDraft(current, key)), []);

  async function runJobs(toSave) {
    if (!toSave.length) return;
    setStatuses((current) => ({ ...current, ...Object.fromEntries(toSave.map((job) => [job.key, 'saving'])) }));
    const result = await saveGradeCells(toSave, (key, status) => setStatuses((current) => ({ ...current, [key]: status })));
    const failed = new Set(result.failedKeys);
    setDrafts((current) => {
      const rest = { ...current };
      toSave.forEach((job) => {
        if (!failed.has(job.key)) delete rest[job.key];
      });
      return rest;
    });
    if (result.failed) toast.error(summarizeSave(result.saved, result.failed));
    else toast.success(summarizeSave(result.saved, 0));
    clearTimeout(clearTimer.current);
    clearTimer.current = setTimeout(
      () => setStatuses((current) => Object.fromEntries(Object.entries(current).filter(([, status]) => status !== 'saved'))),
      1500,
    );
  }

  function retryCell(key) {
    const pending = collectPendingJobs({ students, columns, drafts, statuses: { ...statuses, [key]: undefined } });
    return runJobs(pending.filter((job) => job.key === key));
  }

  if (isLoading) {
    return (
      <Card className="flex flex-col gap-2 p-4" aria-busy="true" aria-label="Cargando notas">
        <Skeleton className="h-4 w-1/2" />
        {Array.from({ length: 6 }, (_, index) => (
          <Skeleton key={index} className="h-11 w-full" />
        ))}
      </Card>
    );
  }

  if (isError) {
    return (
      <Card className="p-4">
        <EmptyState
          icon={TriangleAlert}
          title="No pudimos cargar las notas"
          description="Revisá tu conexión e intentá de nuevo."
          action={
            <Button variant="outline" onClick={() => refetch()} className="min-h-11 md:min-h-8">
              Reintentar
            </Button>
          }
        />
      </Card>
    );
  }

  if (!students.length) {
    return (
      <Card className="p-4">
        <EmptyState icon={Users} title="Todavía no hay alumnos inscriptos" description="Cuando se inscriban alumnos a la comisión, vas a poder cargar sus notas acá." />
      </Card>
    );
  }

  if (!columns.length) {
    return (
      <Card className="p-4">
        <EmptyState
          icon={ClipboardList}
          title="Esta comisión todavía no tiene un esquema de evaluación"
          description="Sin esquema no hay parciales, trabajos prácticos ni final para calificar. Pedile a Dirección que lo asigne."
        />
      </Card>
    );
  }

  const openStudent = students.find((student) => student.enrollmentId === openEnrollmentId) ?? null;
  const count = jobs.length;
  const hasPublished = columns.some((column) => column.type !== 'FINAL' && column.published === true);
  const hasPending = columns.some(isColumnPending);
  const summary = schemeSummary(grid);

  return (
    <Card className="flex min-w-0 flex-col gap-3 p-3 md:p-4">
      <p className="text-size-12-5 leading-relaxed text-ink-soft">
        {grid.evaluationSchemeName ? `${grid.evaluationSchemeName}. ` : ''}
        {summary ? `${summary}. ` : ''}El final solo se carga a alumnos con cursada regular.
      </p>
      <div className="sticky top-0 z-20 flex flex-wrap items-center justify-between gap-2 rounded-card bg-dialog-bg py-2">
        <span className="text-size-12-5 text-ink-soft" aria-live="polite">
          {dirty ? (
            <>
              <b className="text-ink">{Object.keys(drafts).length}</b> sin guardar
            </>
          ) : (
            'Todo guardado'
          )}
          {invalid && <span className="text-danger"> · hay notas fuera de 1 a 10</span>}
        </span>
        <Button variant="primary" disabled={!count || invalid} onClick={() => runJobs(jobs)} className="min-h-11 md:min-h-8">
          {count ? `Guardar ${count} ${count === 1 ? 'nota' : 'notas'}` : 'Guardar notas'}
        </Button>
      </div>
      {columns.filter(isColumnReturned).map((column) => (
        <Notice key={`${column.type}-${column.sequenceNumber}`} tone="danger" role="alert" title={`${gradeColumnLabel(column)} fue devuelto:`}>
          {column.returnReason ? `«${column.returnReason}»` : 'Sin motivo indicado.'}
          {column.returnedByName && ` Devuelto por ${column.returnedByName}${column.returnedAt ? ` el ${formatearFecha(column.returnedAt)}` : ''}.`}
        </Notice>
      ))}
      {(hasPublished || hasPending) && (
        <p id="published-grade-note" className="text-size-12-5 text-ink-faint">
          {hasPublished && 'Las notas publicadas quedan bloqueadas. Si hay un error, pedíselo a Dirección. '}
          {hasPending && 'Las notas pendientes de autorización se pueden editar si Dirección las devuelve.'}
        </p>
      )}
      <GradeGridTable
        students={students}
        columns={columns}
        drafts={drafts}
        statuses={statuses}
        onChange={changeDraft}
        onSettle={settle}
        onRetry={retryCell}
        onOpenStudent={setOpenEnrollmentId}
        onPublish={setPublishing}
        finalBoardHref="/docente/mesas-de-examen"
        circuit={needsAuthorization ? SECRETARIAT_AUTHORIZATION : undefined}
      />
      <PublishDialog
        column={publishing}
        students={students}
        pending={publishGradeItem.isPending || submitGradeItem.isPending}
        needsAuthorization={needsAuthorization}
        onCancel={() => setPublishing(null)}
        onConfirm={confirmPublish}
      />
      <GradeStudentSheet student={openStudent} columns={columns} drafts={drafts} onPatch={changeDraft} onClose={() => setOpenEnrollmentId(null)} />
    </Card>
  );
}
