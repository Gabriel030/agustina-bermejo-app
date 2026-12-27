import { useState } from 'react';
import { FieldError } from '@/components/FieldError';
import { TriangleAlert } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { toast } from '@/components/ui/toast-store';
import { describeError } from '@/api/describeError';
import { CrmNotice } from '@/features/crm/components/CrmNotice';
import { useChangeBudgetLimit, useCreateDiscountBudget, useReloadBudgets } from '@/features/crm/hooks/useDiscountBudgets';
import {
  BUDGET_LINES,
  BUDGET_LINE_LABEL,
  moneyOf,
  parseAmount,
  periodLabel,
  toLimitInput,
} from '@/features/crm/lib/budget';

const SELECT_CLASS = 'max-md:[&_select]:h-11';
const STALE_CODE = 'DISCOUNT_BUDGET_STALE';

function restoreFocus(event, trigger) {
  if (!trigger?.isConnected) return;
  event.preventDefault();
  trigger.focus();
}

function LimitField({ id, value, onChange }) {
  return (
    <div className="flex flex-col gap-1.5">
      <Label htmlFor={id}>Tope en pesos</Label>
      <div className="relative">
        <span aria-hidden="true" className="pointer-events-none absolute top-1/2 left-3 -translate-y-1/2 text-size-14 text-ink-soft">$</span>
        <Input id={id} inputMode="decimal" autoComplete="off" className="pl-7 max-md:h-11" value={value} onChange={(event) => onChange(event.target.value)} />
      </div>
      <p className="text-size-12 text-ink-soft">Escribí el monto con coma para los centavos. Por ejemplo, 1.200.000,50.</p>
    </div>
  );
}

export function CreateBudgetDialog({ open, onOpenChange, defaultPeriod, years, returnFocusTo }) {
  const [line, setLine] = useState('');
  const [year, setYear] = useState(String(defaultPeriod.year));
  const [limit, setLimit] = useState('');
  const [error, setError] = useState(null);
  const create = useCreateDiscountBudget();
  const amount = parseAmount(limit);
  const ready = Boolean(line && amount);

  function close(next) {
    if (!next) {
      setLine('');
      setLimit('');
      setError(null);
    }
    onOpenChange(next);
  }

  async function submit(event) {
    event.preventDefault();
    setError(null);
    try {
      await create.mutateAsync({
        line,
        year: Number(year),
        limit: { amount, currency: 'ARS' },
      });
      toast.success('Presupuesto cargado');
      close(false);
    } catch (e) {
      setError(describeError(e).message);
    }
  }

  return (
    <Dialog open={open} onOpenChange={close}>
      <DialogContent onCloseAutoFocus={(event) => restoreFocus(event, returnFocusTo)}>
        <form onSubmit={submit} className="flex flex-col gap-4">
          <DialogHeader>
            <DialogTitle>Cargar presupuesto</DialogTitle>
            <DialogDescription>Fijá el tope anual de una partida. El saldo que sobra no se arrastra al año siguiente.</DialogDescription>
          </DialogHeader>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="budget-line">Partida</Label>
            <NativeSelect id="budget-line" className={SELECT_CLASS} value={line} onChange={(event) => setLine(event.target.value)}>
              <NativeSelectOption value="">Elegí una partida</NativeSelectOption>
              {BUDGET_LINES.map((code) => (
                <NativeSelectOption key={code} value={code}>{BUDGET_LINE_LABEL[code]}</NativeSelectOption>
              ))}
            </NativeSelect>
          </div>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="budget-year">Año</Label>
            <NativeSelect id="budget-year" className={SELECT_CLASS} value={year} onChange={(event) => setYear(event.target.value)}>
              {years.map((value) => (
                <NativeSelectOption key={value} value={value}>{value}</NativeSelectOption>
              ))}
            </NativeSelect>
          </div>
          <LimitField id="budget-limit" value={limit} onChange={setLimit} />
          {error && <FieldError className="text-size-13">{error}</FieldError>}
          <DialogFooter>
            <Button type="button" variant="outline" className="max-md:h-11" onClick={() => close(false)}>Cancelar</Button>
            <Button type="submit" className="max-md:h-11" disabled={create.isPending || !ready}>Guardar</Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}

export function EditLimitDialog({ budget, open, onOpenChange, returnFocusTo }) {
  const [limit, setLimit] = useState(() => toLimitInput(budget.limit));
  const [error, setError] = useState(null);
  const [conflict, setConflict] = useState(false);
  const change = useChangeBudgetLimit(budget.id);
  const reload = useReloadBudgets();
  const amount = parseAmount(limit);

  function close(next) {
    if (!next) {
      setError(null);
      setConflict(false);
    }
    onOpenChange(next);
  }

  function reloadData() {
    reload();
    setLimit(toLimitInput(budget.limit));
    close(false);
  }

  async function submit(event) {
    event.preventDefault();
    setError(null);
    try {
      await change.mutateAsync({ limit: moneyOf(Number(amount)), version: budget.version });
      toast.success('Tope actualizado');
      close(false);
    } catch (e) {
      if (e?.code === STALE_CODE) {
        setConflict(true);
        return;
      }
      setError(describeError(e).message);
    }
  }

  return (
    <Dialog open={open} onOpenChange={close}>
      <DialogContent onCloseAutoFocus={(event) => restoreFocus(event, returnFocusTo)}>
        <form onSubmit={submit} className="flex flex-col gap-4">
          <DialogHeader>
            <DialogTitle>Editar tope</DialogTitle>
            <DialogDescription>{BUDGET_LINE_LABEL[budget.line]} · {periodLabel(budget)}</DialogDescription>
          </DialogHeader>
          {conflict && (
            <div role="alert">
              <CrmNotice icon={TriangleAlert} tone="warning">
                <b>Otra persona modificó este presupuesto.</b>
                <span>Recargá para ver los cambios antes de guardar los tuyos.</span>
                <Button type="button" variant="outline" size="sm" className="self-start max-md:h-11" onClick={reloadData}>
                  Recargar datos
                </Button>
              </CrmNotice>
            </div>
          )}
          <LimitField id="budget-new-limit" value={limit} onChange={setLimit} />
          {error && <FieldError className="text-size-13">{error}</FieldError>}
          <DialogFooter>
            <Button type="button" variant="outline" className="max-md:h-11" onClick={() => close(false)}>Cancelar</Button>
            <Button type="submit" className="max-md:h-11" disabled={change.isPending || !amount || conflict}>Guardar</Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
