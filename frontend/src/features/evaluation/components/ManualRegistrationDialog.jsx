import { useState } from 'react';
import { AlertCircle, Lock } from 'lucide-react';
import { describeError } from '@/api/describeError';
import { FieldError } from '@/components/FieldError';
import { Notice } from '@/components/Notice';
import { Button } from '@/components/ui/button';
import { Checkbox } from '@/components/ui/checkbox';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { Textarea } from '@/components/ui/textarea';
import { MANUAL_CHECK_LABEL, manualRegistrationPayload } from '../lib/examBoardTribunal';

const REASON_MAX = 500;
const REASON_REQUIRED_MESSAGE = 'Escribí el motivo para poder inscribir.';
const ENROLLMENT_REQUIRED_MESSAGE = 'Indicá el número de la inscripción a la cursada.';
const INITIAL_FORM = { enrollmentKind: 'PROGRAM', enrollmentId: '', reason: '', skipPrerequisites: false, skipRegistrationWindow: false };

function CheckRow({ id, label, hint, checked, onChange }) {
  return (
    <label htmlFor={id} className="flex min-h-11 cursor-pointer items-center gap-3 rounded-control border border-border px-3 py-1">
      <Checkbox id={id} checked={checked} onCheckedChange={(value) => onChange(value === true)} />
      <span className="flex-1 text-size-14 text-ink">
        {label}
        <small className="block text-size-12-5 text-ink-soft">{hint}</small>
      </span>
    </label>
  );
}

function LockedRow({ label }) {
  return (
    <div className="flex min-h-11 items-start gap-3 rounded-control border border-border bg-neutral-bg px-3 py-2">
      <Lock aria-hidden="true" className="mt-0.5 size-4 shrink-0 text-ink-soft" />
      <span className="flex-1 text-size-14 text-ink">
        {label}
        <small className="block text-size-12-5 text-ink-soft">Siempre se controla.</small>
      </span>
    </div>
  );
}

export function ManualRegistrationDialog({ open, onClose, onSubmit, submitting, error }) {
  const [form, setForm] = useState(INITIAL_FORM);
  const [showErrors, setShowErrors] = useState(false);
  const reasonMissing = form.reason.trim() === '';
  const enrollmentMissing = !/^[1-9]\d*$/.test(form.enrollmentId.trim());
  const skipped = [form.skipPrerequisites && MANUAL_CHECK_LABEL.PREREQUISITES, form.skipRegistrationWindow && MANUAL_CHECK_LABEL.REGISTRATION_WINDOW].filter(Boolean);

  function change(changes) {
    setForm((current) => ({ ...current, ...changes }));
  }

  async function submit() {
    setShowErrors(true);
    if (reasonMissing || enrollmentMissing) return;
    const saved = await onSubmit(manualRegistrationPayload(form));
    if (saved) {
      setForm(INITIAL_FORM);
      setShowErrors(false);
    }
  }

  return (
    <Dialog open={open} onOpenChange={(isOpen) => !isOpen && !submitting && onClose()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>Inscribir a mano</DialogTitle>
          <DialogDescription>Para anotar a un alumno que el sistema no deja inscribir solo.</DialogDescription>
        </DialogHeader>
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="manual-enrollment-kind">Tipo de cursada</Label>
          <NativeSelect className="[&_select]:h-11 md:[&_select]:h-8" id="manual-enrollment-kind" value={form.enrollmentKind} onChange={(event) => change({ enrollmentKind: event.target.value })}>
            <NativeSelectOption value="PROGRAM">De carrera</NativeSelectOption>
            <NativeSelectOption value="COURSE">De curso</NativeSelectOption>
          </NativeSelect>
        </div>
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="manual-enrollment-id">
            N.º de inscripción a la cursada <span aria-hidden="true" className="text-danger">*</span>
          </Label>
          <Input
            id="manual-enrollment-id"
            inputMode="numeric"
            className="min-h-11 md:min-h-8"
            value={form.enrollmentId}
            aria-invalid={showErrors && enrollmentMissing ? 'true' : undefined}
            aria-describedby={showErrors && enrollmentMissing ? 'manual-enrollment-id-error' : undefined}
            onChange={(event) => change({ enrollmentId: event.target.value })}
          />
          <FieldError id="manual-enrollment-id-error">{showErrors && enrollmentMissing ? ENROLLMENT_REQUIRED_MESSAGE : null}</FieldError>
        </div>
        <fieldset className="flex flex-col gap-2">
          <legend className="mb-1 text-size-14 font-medium text-ink">Controles que se omiten</legend>
          <CheckRow id="manual-skip-prerequisites" label={MANUAL_CHECK_LABEL.PREREQUISITES} hint="Se registra que se omitió." checked={form.skipPrerequisites} onChange={(value) => change({ skipPrerequisites: value })} />
          <CheckRow id="manual-skip-window" label={MANUAL_CHECK_LABEL.REGISTRATION_WINDOW} hint="Permite inscribir con la inscripción cerrada." checked={form.skipRegistrationWindow} onChange={(value) => change({ skipRegistrationWindow: value })} />
          <LockedRow label="Deuda" />
          <LockedRow label="Máximo de intentos" />
        </fieldset>
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="manual-reason">
            Motivo <span aria-hidden="true" className="text-danger">*</span>
          </Label>
          <Textarea
            id="manual-reason"
            rows={3}
            maxLength={REASON_MAX}
            placeholder="Ej. Presentó la constancia fuera de término"
            value={form.reason}
            aria-invalid={showErrors && reasonMissing ? 'true' : undefined}
            aria-describedby="manual-reason-hint manual-reason-error"
            onChange={(event) => change({ reason: event.target.value })}
          />
          <FieldError id="manual-reason-error">{showErrors && reasonMissing ? REASON_REQUIRED_MESSAGE : null}</FieldError>
          <p id="manual-reason-hint" className="text-size-12 text-ink-faint">Queda registrado con tu nombre, la fecha y los controles omitidos.</p>
        </div>
        <p className="text-size-12-5 text-ink-soft">{skipped.length > 0 ? `Se omitirán: ${skipped.join(', ')}.` : 'No se omite ningún control.'}</p>
        {error && (
          <Notice tone="danger" role="alert" icon={AlertCircle}>
            {describeError(error).message}
          </Notice>
        )}
        <DialogFooter>
          <Button variant="outline" disabled={submitting} onClick={onClose} className="min-h-11 md:min-h-8">
            Cancelar
          </Button>
          <Button variant="primary" loading={submitting} onClick={submit} className="min-h-11 md:min-h-8">
            Inscribir
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
