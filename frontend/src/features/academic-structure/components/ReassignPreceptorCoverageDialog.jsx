import { useState } from 'react';
import { describeMutationFailure } from '@/api/mutationErrorPolicy';
import { ChangesTable } from '@/components/ChangesTable';
import { Notice } from '@/components/Notice';
import { Stepper } from '@/components/Stepper';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { NativeSelect } from '@/components/ui/native-select';
import { Sheet, SheetContent, SheetDescription, SheetFooter, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import { useReassignPreceptorCoverage } from '@/features/academic-structure/hooks/usePreceptorCoverage';
import {
  buildCoverageChangeRows,
  preceptorFullName,
  reassignedSummary,
  targetsLabel,
} from '@/features/academic-structure/lib/preceptorCoverage';
import { usePreceptors } from '@/hooks/usePreceptors';
import { useMediaQuery } from '@/hooks/useMediaQuery';
import { cn } from '@/lib/utils';

const REASSIGN_STEPS = [
  { key: 'changes', label: 'Cambios' },
  { key: 'confirm', label: 'Confirmar' },
];

const ACTION_BUTTON = 'min-h-11 md:min-h-8';
const PRECEPTOR_SELECT_ID = 'coverage-preceptor';
const PRECEPTOR_HELP_ID = 'coverage-preceptor-help';
const CONFIRM_DESCRIPTION = 'Revisá la comparación antes de confirmar';
const REJECTED_TITLE = 'No se reasignó ninguna comisión';

function PreceptorChoiceStep({ preceptors, isLoading, isError, selectedId, onSelect }) {
  return (
    <div className="flex flex-col gap-2">
      <label htmlFor={PRECEPTOR_SELECT_ID} className="text-size-13 font-bold text-ink">
        Preceptor nuevo
      </label>
      <NativeSelect id={PRECEPTOR_SELECT_ID} value={selectedId} disabled={isLoading || isError} onChange={(event) => onSelect(event.target.value)}>
        <option value="">{isLoading ? 'Cargando preceptores…' : 'Elegí un preceptor'}</option>
        {preceptors.map((preceptor) => (
          <option key={preceptor.id} value={preceptor.id}>
            {preceptorFullName(preceptor)}
          </option>
        ))}
      </NativeSelect>
      {isError && (
        <Notice tone="danger" role="alert">
          No pudimos cargar los preceptores.
        </Notice>
      )}
      <p className="text-size-12 text-ink-soft">Solo preceptores activos. Si una comisión falla, no se cambia ninguna.</p>
    </div>
  );
}

function ConfirmStep({ targets, preceptorName, serverError, onRefreshList }) {
  return (
    <div className="flex flex-col gap-4">
      <ChangesTable rows={buildCoverageChangeRows(targets, preceptorName)} />
      {serverError && (
        <Notice tone="danger" role="alert" title={REJECTED_TITLE} className="flex flex-col items-start gap-2">
          <p>{serverError}</p>
          <Button type="button" variant="outline" size="sm" className="min-h-11 md:min-h-8" onClick={onRefreshList}>
            Actualizar la lista
          </Button>
        </Notice>
      )}
    </div>
  );
}

export function ReassignPreceptorCoverageDialog({ targets, onClose, onDone, onRefreshList }) {
  const compact = useMediaQuery('(max-width: 767px)');
  const [step, setStep] = useState('changes');
  const [preceptorId, setPreceptorId] = useState('');
  const [serverError, setServerError] = useState(null);
  const preceptorsQuery = usePreceptors();
  const reassign = useReassignPreceptorCoverage();
  const preceptors = preceptorsQuery.data ?? [];
  const chosen = preceptors.find((preceptor) => String(preceptor.id) === preceptorId);
  const preceptorName = chosen ? preceptorFullName(chosen) : '';
  const title = 'Reasignar preceptor';
  const description = step === 'changes' ? `${targetsLabel(targets.length)} seleccionadas` : CONFIRM_DESCRIPTION;
  const stepLabel = REASSIGN_STEPS.find((item) => item.key === step).label;
  const fullWidth = compact ? 'w-full' : undefined;

  function changeStep(nextStep) {
    setServerError(null);
    setStep(nextStep);
  }

  async function confirm() {
    setServerError(null);
    try {
      const result = await reassign.mutateAsync({
        preceptorId: Number(preceptorId),
        targets: targets.map((target) => ({ kind: target.kind, targetId: target.targetId })),
      });
      onDone(reassignedSummary(result, preceptorName));
    } catch (failure) {
      setServerError(describeMutationFailure(failure));
    }
  }

  const body = (
    <div className="flex min-h-0 flex-col gap-4 overflow-y-auto">
      <div className="flex flex-col gap-1.5">
        <p className="text-size-12 font-semibold text-ink-soft">
          Paso {step === 'changes' ? 1 : 2} de 2 · {stepLabel}
        </p>
        <Stepper pasos={REASSIGN_STEPS} pasoActual={step} />
      </div>
      {step === 'changes' ? (
        <PreceptorChoiceStep
          preceptors={preceptors}
          isLoading={preceptorsQuery.isLoading}
          isError={preceptorsQuery.isError}
          selectedId={preceptorId}
          onSelect={setPreceptorId}
        />
      ) : (
        <ConfirmStep targets={targets} preceptorName={preceptorName} serverError={serverError} onRefreshList={onRefreshList} />
      )}
    </div>
  );

  const helpText =
    step === 'changes' && !chosen ? (
      <p id={PRECEPTOR_HELP_ID} className={cn('w-full text-right text-size-12 font-semibold text-danger-ink', compact && 'text-left')}>
        Elegí un preceptor para continuar.
      </p>
    ) : null;

  const actions =
    step === 'changes' ? (
      <>
        <Button type="button" variant="outline" className={cn(ACTION_BUTTON, fullWidth)} onClick={onClose}>
          Cancelar
        </Button>
        <Button
          type="button"
          variant="primary"
          className={cn(ACTION_BUTTON, fullWidth)}
          disabled={!chosen}
          aria-describedby={chosen ? undefined : PRECEPTOR_HELP_ID}
          onClick={() => changeStep('confirm')}
        >
          Revisar cambios
        </Button>
      </>
    ) : (
      <>
        <Button type="button" variant="outline" className={cn(ACTION_BUTTON, fullWidth)} disabled={reassign.isPending} onClick={() => changeStep('changes')}>
          Volver
        </Button>
        <Button type="button" variant="primary" className={cn(ACTION_BUTTON, fullWidth)} loading={reassign.isPending} onClick={confirm}>
          {`Reasignar ${targets.length}`}
        </Button>
      </>
    );

  const handleOpenChange = (open) => {
    if (!open && !reassign.isPending) onClose();
  };

  if (compact) {
    return (
      <Sheet open onOpenChange={handleOpenChange}>
        <SheetContent side="bottom" className="max-h-[88vh] overflow-y-auto rounded-t-control p-4">
          <SheetHeader>
            <SheetTitle>{title}</SheetTitle>
            <SheetDescription>{description}</SheetDescription>
          </SheetHeader>
          {body}
          <SheetFooter className="flex-col gap-2">
            {helpText}
            {actions}
          </SheetFooter>
        </SheetContent>
      </Sheet>
    );
  }

  return (
    <Dialog open onOpenChange={handleOpenChange}>
      <DialogContent className="flex max-h-[calc(100dvh-2rem)] flex-col sm:max-w-170">
        <DialogHeader>
          <DialogTitle>{title}</DialogTitle>
          <DialogDescription>{description}</DialogDescription>
        </DialogHeader>
        {body}
        <DialogFooter>
          {helpText}
          {actions}
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
