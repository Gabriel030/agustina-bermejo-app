import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Check } from 'lucide-react';
import { cn } from '@/lib/utils';
import { Button } from '@/components/ui/button';
import { Checkbox } from '@/components/ui/checkbox';
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { LoadErrorState } from '@/components/LoadErrorState';
import { ProgressBar } from '@/components/ProgressBar';
import { StatusPill } from '@/components/StatusPill';
import { useActiveRole } from '@/hooks/useActiveRole';
import { useSetupStatus } from '@/features/onboarding/hooks/useSetupStatus';
import { usePrimerosPasosState, useSavePrimerosPasosState } from '@/features/onboarding/hooks/usePrimerosPasosState';
import { pendingPrerequisites, progressOf, stepRoute, stepsFor } from '@/features/onboarding/lib/setupSteps';
import { useMyPermissions } from '@/hooks/useMyPermissions';

function StepRow({ step, index, done, current, onSelect }) {
  return (
    <li>
      <Button
        type="button"
        variant="ghost"
        onClick={onSelect}
        aria-current={current ? 'step' : undefined}
        className={cn('h-auto min-h-11 w-full justify-start gap-2 px-2 text-left text-size-13', current && 'bg-accent-soft')}
      >
        <span
          aria-hidden="true"
          className={cn('grid size-6 shrink-0 place-items-center rounded-full border border-border text-size-12 font-semibold', done && 'border-transparent bg-success-bg text-success-ink')}
        >
          {done ? <Check className="size-3.5" /> : index + 1}
        </span>
        <span className="flex-1 font-semibold text-ink">{step.title}</span>
        <span className="text-size-12 text-ink-faint">{step.stage}</span>
      </Button>
    </li>
  );
}

function StepCard({ step, position, total, done, role, permissionCodes, doneIds, onGo }) {
  const route = stepRoute(step, role, permissionCodes);
  const missing = done ? [] : pendingPrerequisites(step, doneIds);
  return (
    <section aria-labelledby="primeros-pasos-step-title" className="flex flex-col gap-3">
      <p className="text-size-12 text-ink-faint">
        Paso {position} de {total} · {step.stage}
      </p>
      <h3 id="primeros-pasos-step-title" className="flex flex-wrap items-center gap-2 font-heading text-size-16 font-semibold text-ink">
        {step.title}
        {done ? <StatusPill tone="success">Hecho</StatusPill> : <StatusPill tone="warning">Pendiente</StatusPill>}
        {step.optional && <StatusPill tone="neutral">Opcional</StatusPill>}
      </h3>
      <p className="text-size-14 text-ink">{step.summary}</p>
      <p className="text-size-13 text-ink-soft">{step.reason}</p>
      {step.note && <p className="text-size-13 text-ink-soft">{step.note}.</p>}
      <div className="flex flex-wrap items-center gap-2">
        {route ? (
          <Button type="button" onClick={() => onGo(route)}>
            Ir a esta pantalla · {step.goLabel}
          </Button>
        ) : (
          <>
            <Button type="button" disabled>
              {step.goLabel}
            </Button>
            <span className="text-size-13 text-ink-soft">Lo hace {step.owners}. Pedíselo a esa persona.</span>
          </>
        )}
        {route && missing.length > 0 && <span className="text-size-13 text-ink-soft">Antes conviene terminar: {missing.join(', ')}</span>}
      </div>
    </section>
  );
}

function firstPendingIndex(steps, doneIds) {
  const index = steps.findIndex((step) => !step.optional && !doneIds.has(step.id));
  return Math.max(0, index);
}

function DialogBody({ role, onClose }) {
  const navigate = useNavigate();
  const status = useSetupStatus();
  const { permissionCodes } = useMyPermissions();
  const saved = usePrimerosPasosState();
  const save = useSavePrimerosPasosState();
  const [onlyMine, setOnlyMine] = useState(true);
  const [picked, setPicked] = useState(null);

  if (status.isError) return <LoadErrorState bare error={status.error} onRetry={status.refetch} resource="los primeros pasos" />;
  if (status.isPending) return <p className="text-size-14 text-ink-soft">Cargando los primeros pasos…</p>;

  const doneIds = new Set(status.data.steps.filter((step) => step.done).map((step) => step.id));
  const steps = stepsFor(permissionCodes, { onlyMine });
  const index = Math.min(picked ?? firstPendingIndex(steps, doneIds), steps.length - 1);
  const step = steps[index];
  const progress = progressOf(status.data.steps);
  const dismissed = saved.data?.dismissed === true;

  const go = (route) => {
    onClose();
    navigate(route);
  };
  const toggleDismissed = (checked) => save.mutate({ seenAt: saved.data?.seenAt ?? new Date().toISOString(), dismissed: checked === true });
  const changeScope = (checked) => {
    setOnlyMine(checked === true);
    setPicked(null);
  };

  return (
    <div className="flex flex-col gap-4">
      <div className="flex flex-col gap-1">
        <p className="text-size-13 text-ink-soft">
          {progress.percent}% listo · {progress.done} de {progress.total} pasos hechos
        </p>
        <ProgressBar value={progress.percent} ariaLabel="Avance de la configuración inicial" showValue={false} />
      </div>
      <div className="grid gap-4 md:grid-cols-[16rem_1fr]">
        <div className="hidden flex-col gap-2 md:flex">
          <label className="flex items-center gap-2 px-2 text-size-13 text-ink">
            <Checkbox checked={onlyMine} onCheckedChange={changeScope} />
            Solo mis pasos
          </label>
          <ol className="flex max-h-80 flex-col gap-0.5 overflow-y-auto">
            {steps.map((item, itemIndex) => (
              <StepRow key={item.id} step={item} index={itemIndex} done={doneIds.has(item.id)} current={itemIndex === index} onSelect={() => setPicked(itemIndex)} />
            ))}
          </ol>
        </div>
        <StepCard step={step} position={index + 1} total={steps.length} done={doneIds.has(step.id)} role={role} permissionCodes={permissionCodes} doneIds={doneIds} onGo={go} />
      </div>
      <div aria-hidden="true" className="flex justify-center gap-1 md:hidden">
        {steps.map((item, itemIndex) => (
          <i key={item.id} className={cn('size-1.5 rounded-full bg-border', itemIndex === index && 'bg-primary')} />
        ))}
      </div>
      <div className="flex items-center justify-between gap-2 border-t border-border pt-3">
        <Button type="button" variant="outline" disabled={index === 0} onClick={() => setPicked(index - 1)}>
          Anterior
        </Button>
        <Button type="button" variant="outline" disabled={index === steps.length - 1} onClick={() => setPicked(index + 1)}>
          Siguiente
        </Button>
      </div>
      <div className="flex flex-wrap items-center justify-between gap-2">
        <label className="flex items-center gap-2 text-size-13 text-ink">
          <Checkbox checked={dismissed} onCheckedChange={toggleDismissed} disabled={saved.isPending || save.isPending} />
          No mostrar al iniciar sesión
        </label>
        <span className="text-size-12 text-ink-faint">Lo volvés a abrir desde Ayuda › Primeros pasos</span>
      </div>
    </div>
  );
}

export function PrimerosPasosDialog({ open, onOpenChange }) {
  const { roleBase } = useActiveRole();
  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="max-h-[90vh] overflow-y-auto sm:max-w-3xl">
        <DialogHeader>
          <DialogTitle>Primeros pasos</DialogTitle>
          <DialogDescription className="sr-only">Pasos para configurar el instituto, en el orden que exige el sistema.</DialogDescription>
        </DialogHeader>
        {open && <DialogBody role={roleBase} onClose={() => onOpenChange(false)} />}
      </DialogContent>
    </Dialog>
  );
}
