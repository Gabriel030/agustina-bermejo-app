import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { MoreHorizontal } from 'lucide-react';
import { describeError } from '@/api/describeError';
import { ChangesTable } from '@/components/ChangesTable';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { Notice } from '@/components/Notice';
import { Button } from '@/components/ui/button';
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuTrigger } from '@/components/ui/dropdown-menu';
import { Textarea } from '@/components/ui/textarea';
import { toast } from '@/components/ui/toast-store';
import { SuspendCourseDialog } from '@/features/academic-structure/components/SuspendCourseDialog';
import { useCloseCourseRegistration } from '@/features/academic-structure/hooks/useEditionEditing';
import { useMyPermissions } from '@/hooks/useMyPermissions';

const CLOSE_PERMISSION = 'billing.apply_pricing_and_configuration_without_approval';

function closingBlockReason(cycle, canClose) {
  if (cycle.status !== 'APPROVED') return 'La comisión tiene que estar aprobada.';
  if (cycle.registrationEnd && new Date(cycle.registrationEnd) < new Date()) return 'Ya está cerrada. Se reabre desde «Editar comisión».';
  if (!canClose) return 'La cierra Dirección o Subdirección.';
  return null;
}

function suspensionBlockReason(cycle, canSuspend) {
  if (cycle.status === 'SUSPENDED') return 'Ya está suspendida.';
  if (cycle.status !== 'APPROVED') return 'La comisión tiene que estar aprobada.';
  if (!canSuspend) return 'La suspende Dirección o Subdirección.';
  return null;
}

export function CourseEditionMoreActions({ courseId, cycle }) {
  const navigate = useNavigate();
  const { permissionCodes } = useMyPermissions();
  const close = useCloseCourseRegistration();
  const [step, setStep] = useState(null);
  const [reason, setReason] = useState('');
  const blockReason = closingBlockReason(cycle, !!permissionCodes?.has(CLOSE_PERMISSION));

  const [suspending, setSuspending] = useState(false);
  const suspendBlockReason = suspensionBlockReason(cycle, !!permissionCodes?.has(CLOSE_PERMISSION));

  function dismiss() {
    setStep(null);
    setReason('');
    close.reset();
  }

  async function confirm() {
    if (step === 'reason') {
      setStep('review');
      return;
    }
    try {
      await close.mutateAsync({ cycleId: cycle.id, reason: reason.trim() });
      toast.success('Inscripción cerrada');
      dismiss();
    } catch {
      setStep('review');
    }
  }

  return (
    <>
      <DropdownMenu>
        <DropdownMenuTrigger asChild>
          <Button variant="outline" size="sm" className="min-h-11">
            <MoreHorizontal className="mr-1.5 h-3.5 w-3.5" />
            Más
          </Button>
        </DropdownMenuTrigger>
        <DropdownMenuContent align="end">
          <DropdownMenuItem onSelect={() => navigate(`/oferta-academica/nuevo-ciclo?courseId=${courseId}&copiarDe=${cycle.id}`)}>
            Duplicar comisión
          </DropdownMenuItem>
          <DropdownMenuItem disabled={!!blockReason} onSelect={() => setStep('reason')}>
            <span className="flex flex-col">
              Cerrar inscripción
              {blockReason && <span className="text-size-12 text-ink-faint">{blockReason}</span>}
            </span>
          </DropdownMenuItem>
          <DropdownMenuItem disabled={!!suspendBlockReason} onSelect={() => setSuspending(true)}>
            <span className="flex flex-col">
              Suspender comisión
              {suspendBlockReason && <span className="text-size-12 text-ink-faint">{suspendBlockReason}</span>}
            </span>
          </DropdownMenuItem>
        </DropdownMenuContent>
      </DropdownMenu>
      <SuspendCourseDialog cycleId={cycle.id} open={suspending} onClose={() => setSuspending(false)} />
      <ConfirmActionDialog
        open={!!step}
        onOpenChange={(open) => !open && dismiss()}
        title="Cerrar inscripción"
        description={step === 'review' ? 'Paso 2 de 2: revisá el cambio.' : 'Paso 1 de 2: contá por qué. Nadie más va a poder inscribirse.'}
        confirmLabel={step === 'review' ? 'Cerrar inscripción' : 'Revisar'}
        confirmVariant={step === 'review' ? 'destructive' : 'primary'}
        confirmDisabled={!reason.trim()}
        pending={close.isPending}
        onConfirm={(event) => {
          event.preventDefault();
          confirm();
        }}
      >
        {step === 'review' ? (
          <ChangesTable rows={[{ key: 'registration', label: 'Inscripción', today: 'Abierta', next: 'Cerrada' }]} />
        ) : (
          <label className="flex flex-col gap-1.5 text-size-13 text-ink">
            Motivo
            <Textarea maxLength={500} value={reason} onChange={(event) => setReason(event.target.value)} />
          </label>
        )}
        {close.isError && <Notice tone="danger" role="alert">{describeError(close.error).message}</Notice>}
      </ConfirmActionDialog>
    </>
  );
}
