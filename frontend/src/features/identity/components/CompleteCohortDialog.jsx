import { useState } from 'react';
import { FieldError } from '@/components/FieldError';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { toast } from '@/components/ui/toast-store';
import { describeError } from '@/api/describeError';
import { useCohortSuggestion, useCompleteCohort } from '@/features/identity/hooks/useCohortCompletion';
import { formatDate } from '@/lib/billing';

const TITLE = 'Completar la cohorte';
const ALREADY_SET = 'PROGRAM_ENROLLMENT_COHORT_ALREADY_SET';

export function CompleteCohortDialog({ open, onOpenChange, studentId, programEnrollmentId, onTriggerFocus }) {
  const suggestion = useCohortSuggestion(programEnrollmentId, open);
  const complete = useCompleteCohort(studentId);
  const [errorMessage, setErrorMessage] = useState(null);

  const data = suggestion.data;
  const code = data?.cohortCode ?? null;
  const loading = suggestion.isLoading;
  const alreadySet = suggestion.isError && suggestion.error?.code === ALREADY_SET;
  const loadFailed = suggestion.isError && !alreadySet;

  function handleOpenChange(next) {
    if (!next) setErrorMessage(null);
    onOpenChange(next);
  }

  function handleConfirm() {
    setErrorMessage(null);
    complete.mutate(programEnrollmentId, {
      onSuccess: (enrollment) => {
        toast.success(`Cohorte ${enrollment.cohortCode} registrada.`);
        handleOpenChange(false);
      },
      onError: (error) => {
        if (error?.code === ALREADY_SET) {
          toast.error(describeError(error).message);
          handleOpenChange(false);
          return;
        }
        setErrorMessage(describeError(error).message);
      },
    });
  }

  let description;
  if (loading) description = 'Buscando la cohorte que corresponde…';
  else if (alreadySet) description = describeError(suggestion.error).message;
  else if (loadFailed) description = 'No se pudo buscar la cohorte sugerida.';
  else if (!code) description = 'No hay una cohorte de la carrera para sugerir a esta inscripción, así que por ahora no se puede completar.';
  else
    description = `Cohorte ${code}, según su inscripción del ${formatDate(data.enrollmentDate)} en la carrera. Al confirmar queda registrada y no se puede editar.`;

  return (
    <ConfirmActionDialog
      open={open}
      onOpenChange={handleOpenChange}
      title={TITLE}
      description={description}
      confirmLabel={code ? `Confirmar ${code}` : 'Confirmar'}
      confirmVariant="default"
      confirmDisabled={loading || loadFailed || !code}
      hideConfirm={loadFailed}
      pending={complete.isPending}
      onConfirm={handleConfirm}
      onCloseAutoFocus={onTriggerFocus}
    >
      {loading && <Skeleton className="h-6 w-40" />}
      {loadFailed && (
        <Button type="button" variant="outline" onClick={() => suggestion.refetch()}>
          Reintentar
        </Button>
      )}
      {errorMessage && (
        <FieldError className="text-size-13">
          {errorMessage}
        </FieldError>
      )}
    </ConfirmActionDialog>
  );
}
