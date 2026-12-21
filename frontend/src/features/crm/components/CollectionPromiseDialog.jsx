import { useState } from 'react';
import { FieldError } from '@/components/FieldError';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { ContactDialog } from '@/features/crm/components/ContactDialog';
import { parseAmount } from '@/features/crm/lib/budget';
import { promiseMoneyOf, todayIso } from '@/features/crm/lib/collectionCase';

export function CollectionPromiseDialog({ studentName, open, onOpenChange, onSubmit, pending = false }) {
  const [promisedDate, setPromisedDate] = useState('');
  const [amount, setAmount] = useState('');
  const today = todayIso();
  const promisedAmount = parseAmount(amount);
  const dateInvalid = promisedDate !== '' && promisedDate < today;
  const amountInvalid = amount.trim() !== '' && !promisedAmount;
  const ready = Boolean(promisedDate) && !dateInvalid && !amountInvalid;

  function close(next) {
    if (!next) {
      setPromisedDate('');
      setAmount('');
    }
    onOpenChange(next);
  }

  return (
    <ContactDialog
      title="Registrar promesa de pago"
      subjectName={studentName}
      lead={
        <p className="text-size-14 text-ink">
          {studentName} se compromete a pagar. Si la fecha pasa sin pago, la promesa figura incumplida.
        </p>
      }
      successMessage="Promesa de pago registrada"
      open={open}
      onOpenChange={close}
      pending={pending}
      submitDisabled={!ready}
      onSubmit={(contact) =>
        onSubmit({
          ...contact,
          promise: { promisedDate, promisedAmount: promisedAmount ? promiseMoneyOf(promisedAmount) : null },
        })
      }
    >
      <div className="flex flex-col gap-1.5">
        <Label htmlFor="promise-date">Fecha prometida</Label>
        <Input
          id="promise-date"
          type="date"
          min={today}
          value={promisedDate}
          required
          aria-invalid={dateInvalid || undefined}
          onChange={(event) => setPromisedDate(event.target.value)}
        />
        {dateInvalid && <FieldError className="text-size-13">La fecha prometida no puede ser anterior a hoy.</FieldError>}
      </div>
      <div className="flex flex-col gap-1.5">
        <Label htmlFor="promise-amount">Monto prometido (opcional)</Label>
        <div className="relative">
          <span aria-hidden="true" className="pointer-events-none absolute top-1/2 left-3 -translate-y-1/2 text-size-14 text-ink-soft">
            $
          </span>
          <Input
            id="promise-amount"
            inputMode="decimal"
            autoComplete="off"
            placeholder="Sin monto"
            className="pl-7 max-md:h-11"
            value={amount}
            aria-invalid={amountInvalid || undefined}
            onChange={(event) => setAmount(event.target.value)}
          />
        </div>
        {amountInvalid && <FieldError className="text-size-13">Ingresá un monto mayor a cero.</FieldError>}
      </div>
    </ContactDialog>
  );
}
