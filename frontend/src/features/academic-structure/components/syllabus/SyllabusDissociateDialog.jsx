import { useState } from 'react';
import { describeError } from '@/api/describeError';
import { ChangesTable } from '@/components/ChangesTable';
import { Stepper } from '@/components/Stepper';
import { Button } from '@/components/ui/button';
import { toast } from '@/components/ui/toast-store';
import { PlanVersionDialogShell } from '@/features/academic-structure/components/plan-versions/PlanVersionDialogShell';
import { useDissociateSyllabus } from '@/features/academic-structure/hooks/useSyllabus';

const DISSOCIATE_STEPS = [
  { key: 'change', label: 'Cambios' },
  { key: 'confirm', label: 'Confirmar' },
];

const COPY_OPTIONS = [
  { copyCurrent: false, label: 'Empezar con un programa vacío', description: 'Cargás el programa desde cero.' },
  { copyCurrent: true, label: 'Copiar la versión vigente', description: 'Queda como punto de partida, y lo editás a tu manera.' },
];

function CopyOption({ option, selected, onSelect }) {
  return (
    <Button type="button" role="radio" aria-checked={selected} variant="row" size="row" className="items-start" onClick={() => onSelect(option.copyCurrent)}>
      <span className="flex min-w-0 flex-col gap-0.5 text-left">
        <span className="font-medium text-ink">{option.label}</span>
        <span className="text-size-12 text-ink-faint">{option.description}</span>
      </span>
    </Button>
  );
}

export function SyllabusDissociateDialog({ owner, originName, onClose }) {
  const [step, setStep] = useState('change');
  const [copyCurrent, setCopyCurrent] = useState(false);
  const dissociate = useDissociateSyllabus(owner);

  async function confirmDissociation() {
    try {
      await dissociate.mutateAsync({ copyCurrent });
      toast.success('Ahora este programa es propio');
      onClose();
    } catch (error) {
      toast.error(describeError(error).message);
    }
  }

  const footer =
    step === 'change' ? (
      <>
        <Button type="button" variant="outline" onClick={onClose}>
          Cancelar
        </Button>
        <Button type="button" variant="primary" onClick={() => setStep('confirm')}>
          Siguiente
        </Button>
      </>
    ) : (
      <>
        <Button type="button" variant="outline" onClick={() => setStep('change')}>
          Volver
        </Button>
        <Button type="button" variant="primary" loading={dissociate.isPending} onClick={confirmDissociation}>
          Dejar de usar este programa
        </Button>
      </>
    );

  return (
    <PlanVersionDialogShell
      title="Dejar de usar este programa"
      description={`Hoy usa el programa de «${originName}».`}
      busy={dissociate.isPending}
      onClose={onClose}
      footer={footer}
    >
      <Stepper
        pasos={DISSOCIATE_STEPS}
        pasoActual={step}
        pasosVisitados={step === 'confirm' ? ['change', 'confirm'] : ['change']}
        compact
      />
      {step === 'change' ? (
        <div role="radiogroup" aria-label="Cómo empezar" className="flex flex-col gap-1">
          {COPY_OPTIONS.map((option) => (
            <CopyOption key={option.label} option={option} selected={copyCurrent === option.copyCurrent} onSelect={setCopyCurrent} />
          ))}
        </div>
      ) : (
        <ChangesTable
          rows={[
            { key: 'program', label: 'Programa', today: `Asociado a «${originName}»`, next: copyCurrent ? 'Propio, con copia de la versión vigente' : 'Propio, vacío' },
            { key: 'editing', label: 'Edición', today: 'Solo lectura', next: 'Editable aquí' },
          ]}
        />
      )}
    </PlanVersionDialogShell>
  );
}
