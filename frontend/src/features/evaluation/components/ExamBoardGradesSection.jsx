import { useMemo, useState } from 'react';
import { ReadOnlyNotice } from '@/components/ReadOnlyNotice';
import { toast } from '@/components/ui/toast-store';
import { ChangesTable } from '@/components/ChangesTable';
import { EmptyState } from '@/components/EmptyState';
import { Notice } from '@/components/Notice';
import { StickyActionBar } from '@/components/StickyActionBar';
import { Button } from '@/components/ui/button';
import { Sheet, SheetContent, SheetDescription, SheetFooter, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import { ERROR_MESSAGES, describeError } from '@/api/describeError';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { formatearFecha } from '@/lib/comisiones';
import { useUnsavedChangesGuard } from '@/features/evaluation/hooks/useUnsavedChangesGuard';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { useCorrectClosedFinalGrade, useExamBoardGradeChanges } from '../hooks/useExamBoardGradeChanges';
import { useSaveFinalGrades } from '../hooks/useMesasDeExamen';
import {
  boardAccess,
  boardChangeRows,
  boardChanges,
  buildClosedCorrectionPayload,
  buildCorrectionPayload,
  buildFinalGradesPayload,
  correctionAccess,
  hasInvalidBoardDraft,
  patchBoardDraft,
  removeBoardDraft,
  summarizeBoard,
  summarizeBoardSave,
} from '../lib/examBoardGrades';
import { RECORD_FINAL_GRADES_PERMISSION, correctionOutcomeMessage, registrationChanges } from '../lib/examBoardGradeChanges';
import { formatScore } from '../lib/gradeGrid';
import { ExamBoardCorrectionSheet } from './ExamBoardCorrectionSheet';
import { GradeGridTable } from './GradeGridTable';

const ROW_REJECTED = 'EXAM_BOARD_FINAL_GRADE_ROW_REJECTED';
const UNSAVED_MESSAGE = 'Tenés notas del final sin guardar. Si salís las perdés.';

function approvalRule(rows) {
  const grades = [...new Set(rows.map((row) => row.minApprovalGrade))];
  return grades.length === 1 ? `Aprueba con ${formatScore(grades[0])} o más` : null;
}

function batchFailure(error, rows) {
  const details = error?.details;
  if (error?.code === ROW_REJECTED && details?.registrationId != null) {
    const row = rows.find((candidate) => candidate.id === details.registrationId);
    const cause = ERROR_MESSAGES[details.causeCode] ?? 'La fila fue rechazada.';
    return { registrationId: details.registrationId, student: row?.studentName ?? null, message: `No se guardó ninguna nota: ${cause}` };
  }
  return { registrationId: null, student: null, message: `No se guardó ninguna nota: ${describeError(error).message}` };
}

function ReviewSheet({ open, changes, failure, saving, onClose, onConfirm, onDropFailed }) {
  return (
    <Sheet open={open} onOpenChange={(next) => !next && !saving && onClose()}>
      <SheetContent className="flex flex-col gap-4 overflow-y-auto p-4">
        <SheetHeader className="p-0">
          <SheetTitle>Revisá antes de guardar</SheetTitle>
          <SheetDescription>Se guardan todas las notas juntas. Si alguna falla, no se guarda ninguna.</SheetDescription>
        </SheetHeader>
        {failure && (
          <Notice tone="danger" role="alert" className="flex flex-col items-start gap-2 text-size-13">
            <span className="font-semibold">{failure.message}</span>
            <span>Tus cambios siguen acá.</span>
            {failure.registrationId != null && failure.student && (
              <Button type="button" variant="outline" size="sm" onClick={onDropFailed} className="min-h-11 md:min-h-7">
                Quitar a {failure.student} y revisar el resto
              </Button>
            )}
          </Notice>
        )}
        <ChangesTable rows={changes} />
        <SheetFooter className="mt-auto flex-row justify-end gap-2 p-0">
          <Button type="button" variant="outline" disabled={saving} onClick={onClose} className="min-h-11 md:min-h-8">
            Volver
          </Button>
          <Button type="button" variant="primary" loading={saving} disabled={!changes.length} onClick={onConfirm} className="min-h-11 md:min-h-8">
            Guardar las notas
          </Button>
        </SheetFooter>
      </SheetContent>
    </Sheet>
  );
}

export function ExamBoardGradesSection({ mesa, rows, role, canWithdraw, onWithdraw, withdrawing }) {
  const saveFinalGrades = useSaveFinalGrades(mesa.id);
  const correctClosedFinal = useCorrectClosedFinalGrade(mesa.id);
  const gradeChanges = useExamBoardGradeChanges(mesa.id);
  const { permissionCodes } = useMyPermissions();
  const closedBoard = mesa.status === 'CLOSED';
  const canCorrectClosed = permissionCodes?.has(RECORD_FINAL_GRADES_PERMISSION) ?? false;
  const [drafts, setDrafts] = useState({});
  const [reviewing, setReviewing] = useState(false);
  const [failure, setFailure] = useState(null);
  const [discarding, setDiscarding] = useState(false);
  const [correcting, setCorrecting] = useState(null);
  const [correctionFailure, setCorrectionFailure] = useState(null);

  const gradeRows = useMemo(() => rows.filter((row) => row.status !== 'WITHDRAWN'), [rows]);
  const mode = boardAccess({ role, mesa });
  const changes = useMemo(() => boardChanges(gradeRows, drafts), [gradeRows, drafts]);
  const changeRows = useMemo(() => boardChangeRows(gradeRows, drafts), [gradeRows, drafts]);
  const summary = summarizeBoard(gradeRows, drafts);
  const invalid = hasInvalidBoardDraft(drafts);
  const dirty = Object.keys(drafts).length > 0;
  const rule = approvalRule(gradeRows);
  const lockedReason = `La carga de notas se habilita después del examen, el ${formatearFecha(mesa.examDate)}.`;

  useUnsavedChangesGuard(dirty, UNSAVED_MESSAGE);

  function changeDraft(row, patch) {
    setFailure(null);
    setDrafts((current) => patchBoardDraft(current, row, patch));
  }

  function closeReview() {
    setReviewing(false);
    setFailure(null);
  }

  function confirmSave() {
    const saved = changes;
    saveFinalGrades.mutate(buildFinalGradesPayload(gradeRows, drafts), {
      onSuccess: (response) => {
        const awaiting = (response?.registrations ?? []).some((registration) => registration.pendingFinalChangeId != null);
        setDrafts({});
        closeReview();
        toast.success(awaiting ? `${summarizeBoardSave(saved)} Las notas finales quedaron pendientes de autorizar.` : summarizeBoardSave(saved));
      },
      onError: (error) => setFailure(batchFailure(error, gradeRows)),
    });
  }

  function closeCorrection() {
    setCorrecting(null);
    setCorrectionFailure(null);
  }

  function confirmClosedCorrection(form) {
    const target = correcting;
    correctClosedFinal.mutate(
      { registrationId: target.id, ...buildClosedCorrectionPayload(form) },
      {
        onSuccess: (change) => {
          closeCorrection();
          toast.success(correctionOutcomeMessage(change, target.studentName));
        },
        onError: (error) => setCorrectionFailure(describeError(error).message),
      },
    );
  }

  function confirmCorrection(form) {
    if (closedBoard) {
      confirmClosedCorrection(form);
      return;
    }
    const target = correcting;
    saveFinalGrades.mutate(buildCorrectionPayload(target, form), {
      onSuccess: () => {
        closeCorrection();
        toast.success(form.absent ? `${target.studentName} quedó Ausente. El cambio quedó en el historial.` : `Se corrigió la nota de ${target.studentName}. El cambio quedó en el historial.`);
      },
      onError: (error) => setCorrectionFailure(batchFailure(error, gradeRows).message),
    });
  }

  function dropFailed() {
    const failedId = failure?.registrationId;
    const remaining = removeBoardDraft(drafts, failedId);
    setDrafts(remaining);
    setFailure(null);
    if (!boardChanges(gradeRows, remaining).length) setReviewing(false);
  }

  if (!gradeRows.length) {
    return <EmptyState title="Todavía no hay alumnos anotados" className="py-8" />;
  }

  const rowErrors = failure?.registrationId != null ? { [failure.registrationId]: failure.message } : {};

  return (
    <div className="flex min-w-0 flex-col gap-3">
      <div className="flex flex-wrap items-center gap-x-4 gap-y-1 text-size-12-5 text-ink-soft">
        {rule && <b className="rounded-full border border-border px-2.5 py-0.5 text-ink">{rule}</b>}
        <span>Nota de 1 a 10, admite coma (7,5)</span>
        {mode === 'edit' && <span className="hidden md:inline">Enter baja a la fila · A marca Ausente</span>}
      </div>
      <p className="flex flex-wrap items-center gap-x-4 gap-y-1 text-size-12-5 text-ink-soft" aria-live="polite">
        <span><b className="text-ink">{summary.total}</b> anotados</span>
        <span><b className="text-ink">{summary.graded}</b> con nota</span>
        <span><b className="text-ink">{summary.absent}</b> ausentes</span>
        <span><b className="text-ink">{summary.pending}</b> pendientes</span>
        {summary.awaiting > 0 && <span><b className="text-ink">{summary.awaiting}</b> por autorizar</span>}
      </p>
      {mode === 'locked' && (
        <Notice tone="warning" title={lockedReason}>
          Mientras tanto podés ver quiénes están anotados.
        </Notice>
      )}
      {mode === 'read' && mesa.status === 'SCHEDULED' && role !== 'docente' && (
        <ReadOnlyNotice>Las notas las carga el tribunal de la mesa.</ReadOnlyNotice>
      )}
      {summary.awaiting > 0 && (
        <Notice tone="warning" title="Hay notas pendientes de autorizar" role="status">
          Dirección tiene que autorizarlas antes de que se publiquen.
        </Notice>
      )}
      {closedBoard && (
        <Notice title="Acta cerrada.">
          {role === 'docente' ? 'Las notas están firmes. Si hay un error, el tribunal puede corregirlas con un motivo.' : 'Las notas están firmes. Las correcciones las envía el tribunal de la mesa.'}
        </Notice>
      )}
      <GradeGridTable
        mode="board"
        students={gradeRows}
        board={{
          drafts,
          rowErrors,
          mode,
          lockedReason,
          onChange: changeDraft,
          canWithdraw,
          onWithdraw,
          withdrawing,
          correctionAccess: (row) => {
            const access = correctionAccess({ role, mesa, row });
            return access === 'enabled' && closedBoard && !canCorrectClosed ? 'no-permission' : access;
          },
          onCorrect: (row) => setCorrecting(row),
        }}
      />
      {mode === 'edit' && dirty && (
        <StickyActionBar
          summary={`${Object.keys(drafts).length} ${Object.keys(drafts).length === 1 ? 'cambio' : 'cambios'} sin guardar`}
          hint={invalid ? 'Hay notas fuera de 1 a 10' : undefined}
        >
          <Button type="button" variant="outline" onClick={() => setDiscarding(true)} className="min-h-11 md:min-h-8">
            Descartar
          </Button>
          <Button type="button" variant="primary" disabled={invalid || !changes.length} onClick={() => setReviewing(true)} className="min-h-11 md:min-h-8">
            Revisar y guardar
          </Button>
        </StickyActionBar>
      )}
      <ConfirmActionDialog
        open={discarding}
        onOpenChange={setDiscarding}
        title="Descartar los cambios"
        description={`Se pierden los ${Object.keys(drafts).length} cambios sin guardar.`}
        confirmLabel="Descartar"
        onConfirm={() => {
          setDrafts({});
          setDiscarding(false);
        }}
      />
      <ExamBoardCorrectionSheet
        row={correcting}
        closedBoard={closedBoard}
        history={correcting ? registrationChanges(gradeChanges.data ?? [], correcting.id) : []}
        saving={saveFinalGrades.isPending || correctClosedFinal.isPending}
        failure={correctionFailure}
        onClose={closeCorrection}
        onConfirm={confirmCorrection}
      />
      <ReviewSheet
        open={reviewing}
        changes={changeRows}
        failure={failure}
        saving={saveFinalGrades.isPending}
        onClose={closeReview}
        onConfirm={confirmSave}
        onDropFailed={dropFailed}
      />
    </div>
  );
}
