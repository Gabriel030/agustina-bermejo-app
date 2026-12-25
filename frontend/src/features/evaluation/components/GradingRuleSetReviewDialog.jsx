import { useState } from 'react';
import { ChangesTable } from '@/components/ChangesTable';
import { Stepper } from '@/components/Stepper';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from '@/components/ui/dialog';

const STEPS = [
  { key: 'changes', label: 'Cambios' },
  { key: 'confirm', label: 'Confirmar' },
];

const CHANGES_STEP = 'changes';
const CONFIRM_STEP = 'confirm';

function ChangesStep({ rows, onClose, onNext }) {
  return (
    <div className="flex flex-col gap-4">
      <Stepper pasos={STEPS} pasoActual={CHANGES_STEP} pasosVisitados={[]} />
      <ChangesTable rows={rows} todayLabel="Hoy" nextLabel="Nuevo" />
      <div className="flex flex-col gap-2 sm:flex-row sm:justify-end">
        <Button type="button" variant="outline" className="min-h-11 sm:min-h-8" onClick={onClose}>
          Volver
        </Button>
        <Button type="button" variant="primary" className="min-h-11 sm:min-h-8" onClick={onNext}>
          Siguiente
        </Button>
      </div>
    </div>
  );
}

function ConfirmStep({ name, versionNumber, publishing, onBack, onPublish }) {
  return (
    <div className="flex flex-col gap-4">
      <Stepper pasos={STEPS} pasoActual={CONFIRM_STEP} pasosVisitados={[CHANGES_STEP]} />
      <p className="text-size-14 text-ink">
        Vas a publicar la <b className="font-semibold">versión {versionNumber}</b> de «{name}».
      </p>
      <ul className="flex list-disc flex-col gap-1 pl-5 text-size-14 text-ink-soft">
        <li>Rige desde el próximo ciclo.</li>
        <li>Los cierres ya confirmados no cambian.</li>
        <li>Queda registrado quién lo publicó y qué cambió.</li>
      </ul>
      <div className="flex flex-col gap-2 sm:flex-row sm:justify-end">
        <Button type="button" variant="outline" className="min-h-11 sm:min-h-8" onClick={onBack}>
          Atrás
        </Button>
        <Button type="button" variant="primary" className="min-h-11 sm:min-h-8" loading={publishing} onClick={onPublish}>
          Publicar versión {versionNumber}
        </Button>
      </div>
    </div>
  );
}

export function GradingRuleSetReviewDialog({ open, onOpenChange, name, rows, versionNumber, publishing, onPublish }) {
  const [step, setStep] = useState(CHANGES_STEP);

  function handleOpenChange(nextOpen) {
    if (!nextOpen) setStep(CHANGES_STEP);
    onOpenChange(nextOpen);
  }

  return (
    <Dialog open={open} onOpenChange={handleOpenChange}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto sm:max-w-xl">
        <DialogHeader>
          <DialogTitle>Revisar cambios</DialogTitle>
          <DialogDescription>Las reglas nuevas rigen desde el próximo ciclo. Los cierres ya confirmados no se recalculan.</DialogDescription>
        </DialogHeader>
        {step === CHANGES_STEP ? (
          <ChangesStep rows={rows} onClose={() => handleOpenChange(false)} onNext={() => setStep(CONFIRM_STEP)} />
        ) : (
          <ConfirmStep name={name} versionNumber={versionNumber} publishing={publishing} onBack={() => setStep(CHANGES_STEP)} onPublish={onPublish} />
        )}
      </DialogContent>
    </Dialog>
  );
}
