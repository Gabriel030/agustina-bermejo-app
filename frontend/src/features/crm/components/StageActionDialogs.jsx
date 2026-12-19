import { useState } from 'react';
import { FieldError } from '@/components/FieldError';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Label } from '@/components/ui/label';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { toast } from '@/components/ui/toast-store';
import { describeError } from '@/api/describeError';
import { useChangeFollowUp } from '@/features/crm/hooks/useProspectCrm';
import { LOSS_REASON_LABEL, SELECTABLE_STAGES, STAGE_LABEL } from '@/features/crm/lib/prospectCrm';

const STALE_CODES = ['PROSPECT_FOLLOW_UP_STALE', 'PROSPECT_ALREADY_ASSIGNED'];
const SELECT_CLASS = 'max-md:[&_select]:h-11';

function useStageChange({ prospectId, followUp, onSaved, onStale, onOpenChange, successMessage }) {
  const [error, setError] = useState(null);
  const change = useChangeFollowUp(prospectId);

  async function submit(patch) {
    setError(null);
    try {
      const saved = await change.mutateAsync({
        source: followUp.source,
        assignedPersonId: followUp.assignedPersonId,
        version: followUp.version,
        ...patch,
      });
      toast.success(successMessage);
      onOpenChange(false);
      onSaved?.(saved);
    } catch (e) {
      if (STALE_CODES.includes(e?.code)) {
        onOpenChange(false);
        onStale();
        return;
      }
      setError(describeError(e).message);
    }
  }

  return { submit, error, pending: change.isPending };
}

export function LossDialog({ prospectId, prospectName, followUp, open, onOpenChange, onSaved, onStale }) {
  const [reason, setReason] = useState('');
  const { submit, error, pending } = useStageChange({
    prospectId,
    followUp,
    onSaved,
    onStale,
    onOpenChange,
    successMessage: 'Interesado marcado como perdido',
  });

  function handleOpenChange(next) {
    if (!next) setReason('');
    onOpenChange(next);
  }

  function handleSubmit(event) {
    event.preventDefault();
    submit({ stage: 'LOST', lossReason: reason });
  }

  return (
    <Dialog open={open} onOpenChange={handleOpenChange}>
      <DialogContent>
        <form onSubmit={handleSubmit} className="flex flex-col gap-4">
          <DialogHeader>
            <DialogTitle>Marcar como perdido</DialogTitle>
            <DialogDescription>{prospectName}. Después lo podés reabrir.</DialogDescription>
          </DialogHeader>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="loss-reason">Motivo</Label>
            <NativeSelect id="loss-reason" className={SELECT_CLASS} value={reason} required onChange={(e) => setReason(e.target.value)}>
              <NativeSelectOption value="">Elegí un motivo</NativeSelectOption>
              {Object.entries(LOSS_REASON_LABEL).map(([value, label]) => (
                <NativeSelectOption key={value} value={value}>{label}</NativeSelectOption>
              ))}
            </NativeSelect>
          </div>
          {error && <FieldError className="text-size-13">{error}</FieldError>}
          <DialogFooter>
            <Button type="button" variant="outline" className="max-md:h-11" onClick={() => handleOpenChange(false)}>Cancelar</Button>
            <Button type="submit" className="max-md:h-11" disabled={pending || !reason}>Marcar como perdido</Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}

export function ReopenDialog({ prospectId, prospectName, followUp, open, onOpenChange, onSaved, onStale }) {
  const [stage, setStage] = useState('CONTACTED');
  const { submit, error, pending } = useStageChange({
    prospectId,
    followUp,
    onSaved,
    onStale,
    onOpenChange,
    successMessage: 'Interesado reabierto',
  });

  function handleSubmit(event) {
    event.preventDefault();
    submit({ stage, lossReason: null });
  }

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent>
        <form onSubmit={handleSubmit} className="flex flex-col gap-4">
          <DialogHeader>
            <DialogTitle>Reabrir interesado</DialogTitle>
            <DialogDescription>{prospectName}. Elegí en qué etapa vuelve.</DialogDescription>
          </DialogHeader>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="reopen-stage">Etapa</Label>
            <NativeSelect id="reopen-stage" className={SELECT_CLASS} value={stage} onChange={(e) => setStage(e.target.value)}>
              {SELECTABLE_STAGES.map((value) => (
                <NativeSelectOption key={value} value={value}>{STAGE_LABEL[value]}</NativeSelectOption>
              ))}
            </NativeSelect>
          </div>
          {error && <FieldError className="text-size-13">{error}</FieldError>}
          <DialogFooter>
            <Button type="button" variant="outline" className="max-md:h-11" onClick={() => onOpenChange(false)}>Cancelar</Button>
            <Button type="submit" className="max-md:h-11" disabled={pending}>Reabrir interesado</Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
