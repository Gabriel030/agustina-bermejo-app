import { useMemo, useState } from 'react';
import { TriangleAlert, Wallet } from 'lucide-react';
import { Stepper } from '@/components/Stepper';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Label } from '@/components/ui/label';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { Skeleton } from '@/components/Skeleton';
import { toast } from '@/components/ui/toast-store';
import { describeError } from '@/api/describeError';
import { useCursos, useProgramas } from '@/hooks/useCatalogo';
import { BudgetChangesTable } from '@/features/crm/components/BudgetChangesTable';
import { CrmNotice } from '@/features/crm/components/CrmNotice';
import { ProspectCombobox } from '@/features/crm/components/ProspectCombobox';
import { useDiscountOfferCatalog, useDiscountOfferEstimate, useRequestDiscountOffer } from '@/features/crm/hooks/useDiscountOffers';
import { OFFER_CATEGORY, OFFER_CATEGORY_LABEL, OFFER_KINDS, OFFER_KIND_HINT, OFFER_KIND_LABEL } from '@/features/crm/lib/offer';
import { formatMoney } from '@/lib/utils';

const STEPS = [
  { key: 'data', label: 'Datos' },
  { key: 'confirm', label: 'Confirmar' },
];

const NO_COST_CODE = 'DISCOUNT_OFFER_COST_UNAVAILABLE';

function targetKey(target) {
  return target ? `${target.type}:${target.id}` : '';
}

function parseTarget(value) {
  if (!value) return null;
  const [type, id] = value.split(':');
  return { type, id: Number(id) };
}

function targetScope(target) {
  if (!target) return null;
  return target.type === 'program' ? { programId: target.id } : { courseId: target.id };
}

function matchesTarget(item, target) {
  if (item.programId == null && item.courseId == null) return true;
  return target?.type === 'program' ? item.programId === target.id : item.courseId === target.id;
}

function KindCards({ value, onChange }) {
  return (
    <div role="radiogroup" aria-labelledby="offer-kind-label" className="grid gap-2 sm:grid-cols-2">
      {OFFER_KINDS.map((kind) => (
        <Button
          key={kind}
          type="button"
          variant="outline"
          role="radio"
          aria-checked={value === kind}
          className="h-auto min-h-11 flex-col items-start justify-start gap-0.5 whitespace-normal p-3 text-left aria-checked:border-primary aria-checked:bg-accent-soft"
          onClick={() => onChange(kind)}
        >
          <b className="text-size-14 text-ink">{OFFER_KIND_LABEL[kind]}</b>
          <span className="text-size-12 text-ink-soft">{OFFER_KIND_HINT[kind]}</span>
        </Button>
      ))}
    </div>
  );
}

function EstimateCard({ selection, estimate }) {
  if (!selection) {
    return (
      <p className="flex items-center gap-2 rounded-control border border-dashed border-border p-3 text-size-13 text-ink-soft">
        <Wallet aria-hidden="true" className="size-4 shrink-0" />
        Elegí el interesado, la carrera o curso y el descuento para ver el costo y el presupuesto que queda.
      </p>
    );
  }
  if (estimate.isLoading) return <Skeleton className="h-24 w-full" />;
  if (estimate.error?.code === NO_COST_CODE) {
    return (
      <CrmNotice icon={TriangleAlert} tone="warning">
        <span><b>No pudimos calcular el costo.</b> Falta el precio vigente de esta carrera o curso. Probá con otro descuento o avisale a Facturación.</span>
      </CrmNotice>
    );
  }
  if (estimate.isError) {
    return (
      <CrmNotice icon={TriangleAlert} tone="warning">
        <span>{describeError(estimate.error).message}</span>
      </CrmNotice>
    );
  }
  const data = estimate.data;
  if (!data.budgetAvailable) {
    return (
      <CrmNotice icon={TriangleAlert} tone="warning">
        <span><b>{OFFER_CATEGORY_LABEL} no tiene presupuesto en este período.</b> Dirección tiene que cargarlo para poder pedir ofertas de esta categoría.</span>
      </CrmNotice>
    );
  }
  return (
    <div className="flex flex-col gap-2 rounded-control border border-border p-3" aria-live="polite">
      <span className="text-size-12 font-semibold uppercase tracking-wide text-ink-faint">Costo estimado</span>
      <span className="font-heading text-size-22 font-bold text-ink">{formatMoney(data.estimatedCost)}</span>
      <span className="text-size-12 text-ink-soft">Categoría según el sistema: {OFFER_CATEGORY_LABEL}</span>
      <dl className="grid grid-cols-[1fr_auto] gap-x-4 text-size-13">
        <dt className="text-ink-soft">Saldo hoy</dt>
        <dd className="text-right tabular-nums">{formatMoney(data.categoryBalance)}</dd>
      </dl>
      {data.overBudget && (
        <CrmNotice icon={TriangleAlert} tone="warning">
          <span><b>Fuera del tope.</b> Dirección solo podrá aprobarla como excepción, con un motivo.</span>
        </CrmNotice>
      )}
    </div>
  );
}

export function RequestOfferDialog({ open, onOpenChange }) {
  const [step, setStep] = useState('data');
  const [student, setStudent] = useState(null);
  const [kind, setKind] = useState('');
  const [target, setTarget] = useState(null);
  const [definitionId, setDefinitionId] = useState('');
  const [error, setError] = useState(null);
  const programs = useProgramas();
  const courses = useCursos();
  const catalog = useDiscountOfferCatalog(open);
  const request = useRequestDiscountOffer();

  const options = useMemo(
    () => (catalog.data ?? []).filter((item) => item.kind === kind && matchesTarget(item, target)),
    [catalog.data, kind, target],
  );
  const item = options.find((option) => String(option.discountDefinitionId) === definitionId) ?? null;
  const selection = student && item && target ? { discountDefinitionId: item.discountDefinitionId, ...targetScope(target) } : null;
  const estimate = useDiscountOfferEstimate(selection);
  const ready = Boolean(selection && estimate.data?.budgetAvailable);

  function close(next) {
    if (!next) {
      setStep('data');
      setStudent(null);
      setKind('');
      setTarget(null);
      setDefinitionId('');
      setError(null);
    }
    onOpenChange(next);
  }

  function changeKind(next) {
    setKind(next);
    setDefinitionId('');
  }

  function changeTarget(value) {
    setTarget(parseTarget(value));
    setDefinitionId('');
  }

  async function submit() {
    setError(null);
    try {
      await request.mutateAsync({
        studentId: student.id,
        category: OFFER_CATEGORY,
        discountDefinitionId: item.discountDefinitionId,
        ...targetScope(target),
      });
      toast.success('Oferta pedida');
      close(false);
    } catch (failure) {
      setError(describeError(failure).message);
    }
  }

  const subtitle = step === 'confirm' ? `${student.name} · ${item.name}` : 'Dirección la aprueba antes de que el interesado la reciba.';

  return (
    <Dialog open={open} onOpenChange={close}>
      <DialogContent className="max-h-[90dvh] overflow-y-auto sm:max-w-lg">
        <DialogHeader>
          <DialogTitle>Pedir oferta</DialogTitle>
          <DialogDescription>{subtitle}</DialogDescription>
        </DialogHeader>
        <Stepper compact pasos={STEPS} pasoActual={step} pasosVisitados={step === 'confirm' ? ['data'] : []} />
        {step === 'data' ? (
          <div className="flex flex-col gap-4">
            <div className="flex flex-col gap-1.5">
              <Label htmlFor="offer-student">Interesado</Label>
              <ProspectCombobox id="offer-student" value={student} onChange={setStudent} />
            </div>
            <div className="flex flex-col gap-1.5">
              <span id="offer-kind-label" className="text-size-14 font-medium text-ink">Tipo de oferta</span>
              <KindCards value={kind} onChange={changeKind} />
            </div>
            <div className="flex flex-col gap-1.5">
              <Label htmlFor="offer-target">Carrera o curso</Label>
              <NativeSelect id="offer-target" className="max-md:[&_select]:h-11" value={targetKey(target)} onChange={(event) => changeTarget(event.target.value)}>
                <NativeSelectOption value="">Elegí una opción</NativeSelectOption>
                <optgroup label="Carreras">
                  {(programs.data ?? []).map((program) => (
                    <NativeSelectOption key={`program:${program.id}`} value={`program:${program.id}`}>{program.name}</NativeSelectOption>
                  ))}
                </optgroup>
                <optgroup label="Cursos">
                  {(courses.data ?? []).map((course) => (
                    <NativeSelectOption key={`course:${course.id}`} value={`course:${course.id}`}>{course.name}</NativeSelectOption>
                  ))}
                </optgroup>
              </NativeSelect>
            </div>
            <div className="flex flex-col gap-1.5">
              <Label htmlFor="offer-definition">Descuento</Label>
              <NativeSelect id="offer-definition" className="max-md:[&_select]:h-11" value={definitionId} disabled={!kind || !target} onChange={(event) => setDefinitionId(event.target.value)}>
                <NativeSelectOption value="">Elegí un descuento</NativeSelectOption>
                {options.map((option) => (
                  <NativeSelectOption key={option.discountDefinitionId} value={String(option.discountDefinitionId)}>{option.name}</NativeSelectOption>
                ))}
              </NativeSelect>
            </div>
            <EstimateCard selection={selection} estimate={estimate} />
          </div>
        ) : (
          <div className="flex flex-col gap-3">
            {error && (
              <CrmNotice icon={TriangleAlert} tone="warning"><span>{error}</span></CrmNotice>
            )}
            <BudgetChangesTable offer={{ estimatedCost: estimate.data.estimatedCost, categoryBalance: estimate.data.categoryBalance }} exception={estimate.data.overBudget} />
            <span className="text-size-12 text-ink-soft">El presupuesto se reserva cuando Dirección aprueba.</span>
          </div>
        )}
        <DialogFooter>
          {step === 'data' ? (
            <>
              <Button type="button" variant="outline" className="max-md:h-11" onClick={() => close(false)}>Cancelar</Button>
              <Button type="button" className="max-md:h-11" disabled={!ready} onClick={() => setStep('confirm')}>Revisar cambios</Button>
            </>
          ) : (
            <>
              <Button type="button" variant="outline" className="max-md:h-11" disabled={request.isPending} onClick={() => setStep('data')}>Volver</Button>
              <Button type="button" className="max-md:h-11" loading={request.isPending} onClick={submit}>Confirmar pedido</Button>
            </>
          )}
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
