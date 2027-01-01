import { Check, X, Lock, Clock } from 'lucide-react';
import { cn } from '@/lib/utils';
import { Button } from '@/components/ui/button';

export function Stepper({
  pasos,
  pasoActual,
  pasosVisitados,
  onStepClick,
  stepValidity,
  approvalStepKey,
  approvalStepStatus,
  compact = false,
  completed = false,
}) {
  const indiceActual = pasos.findIndex((p) => p.key === pasoActual);

  function resolveState(paso, i) {
    if (completed) return 'valid';
    if (i === indiceActual) return 'active';

    if (paso.key === approvalStepKey && approvalStepStatus) {
      if (approvalStepStatus === 'pending') return 'approvalPending';
      if (approvalStepStatus === 'approved') return 'valid';
      if (approvalStepStatus === 'rejected') return 'invalid';
      return 'locked';
    }

    if (stepValidity) {
      if (pasosVisitados?.includes(paso.key)) {
        const v = stepValidity[paso.key];
        if (v === true) return 'valid';
        if (v === false) return 'invalid';
        if (v === null) return 'visitedNeutral';
      }
      return 'future';
    }

    return i < indiceActual ? 'valid' : 'future';
  }

  function connectorFilled(paso, i) {
    if (stepValidity) return stepValidity[paso.key] === true;
    return i < indiceActual;
  }

  function stateTone(state) {
    return cn(
      state === 'valid' && 'bg-success text-on-accent',
      state === 'active' && 'bg-primary text-on-accent',
      state === 'invalid' && 'bg-danger text-on-accent',
      state === 'visitedNeutral' && 'bg-neutral-bg text-ink',
      (state === 'future' || state === 'locked') && 'bg-neutral-bg text-ink-faint',
      state === 'approvalPending' && 'bg-warning text-on-accent',
    );
  }

  if (compact) {
    return (
      <div className="flex items-center gap-2">
        {pasos.map((paso, i) => {
          const state = resolveState(paso, i);
          const navegable = onStepClick && pasosVisitados?.includes(paso.key) && i !== indiceActual;
          return (
            <div key={paso.key} className="flex items-center gap-2">
              <Button
                type="button"
                variant="ghost"
                size="inline"
                disabled={!navegable}
                aria-current={i === indiceActual ? 'step' : undefined}
                onClick={() => navegable && onStepClick(paso.key)}
                className={cn('gap-2 hover:bg-transparent disabled:opacity-100', navegable ? 'cursor-pointer' : 'cursor-default')}
              >
                <span aria-hidden="true" className={cn('flex size-6 shrink-0 items-center justify-center rounded-full text-size-12 font-bold', stateTone(state))}>
                  {state === 'valid' ? <Check className="size-3.5" /> : state === 'invalid' ? <X className="size-3.5" /> : i + 1}
                </span>
                <span className={cn('text-size-13 font-semibold', state === 'future' || state === 'locked' ? 'text-ink-faint' : 'text-ink')}>{paso.label}</span>
              </Button>
              {i < pasos.length - 1 && <span aria-hidden="true" className="h-px w-8 bg-border" />}
            </div>
          );
        })}
      </div>
    );
  }

  return (
    <div className="flex items-center">
      {pasos.map((paso, i) => {
        const state = resolveState(paso, i);
        const navegable = onStepClick && pasosVisitados?.includes(paso.key) && i !== indiceActual;
        return (
          <div key={paso.key} className={cn('flex items-center', i < pasos.length - 1 && 'flex-1')}>
            <button
              type="button"
              disabled={!navegable}
              aria-current={i === indiceActual ? 'step' : undefined}
              onClick={() => navegable && onStepClick(paso.key)}
              className={cn('flex flex-col items-center gap-1.5', navegable ? 'cursor-pointer' : 'cursor-default')}
            >
              <div
                aria-hidden="true"
                className={cn(
                  'flex h-8 w-8 shrink-0 items-center justify-center rounded-full text-size-13 font-bold transition-colors duration-(--dur-base) ease-(--ease-out)',
                  state === 'valid' && 'bg-success text-on-accent',
                  state === 'active' && 'bg-primary text-on-accent ring-4 ring-accent-soft',
                  state === 'invalid' && 'bg-danger text-on-accent',
                  state === 'visitedNeutral' && 'bg-neutral-bg text-ink',
                  (state === 'future' || state === 'locked') && 'bg-neutral-bg text-ink-faint',
                  state === 'approvalPending' && 'bg-warning text-on-accent ring-4 ring-warning-bg',
                )}
              >
                {state === 'valid' && <Check className="h-4 w-4" />}
                {state === 'invalid' && <X className="h-4 w-4" />}
                {state === 'locked' && <Lock className="h-3.5 w-3.5" />}
                {state === 'approvalPending' && <Clock className="h-4 w-4" />}
                {!['valid', 'invalid', 'locked', 'approvalPending'].includes(state) && i + 1}
              </div>
              <span
                className={cn(
                  'text-center text-size-12 font-semibold sm:whitespace-nowrap',
                  state === 'future' || state === 'locked' ? 'text-ink-faint' : 'text-ink',
                )}
              >
                {paso.label}
              </span>
            </button>
            {i < pasos.length - 1 && (
              <div className="mx-2 h-[2px] flex-1 -translate-y-2.5 overflow-hidden rounded-full bg-neutral-bg">
                <div
                  className={cn(
                    'h-full bg-success transition-[width] duration-(--dur-slow) ease-(--ease-out)',
                    connectorFilled(paso, i) ? 'w-full' : 'w-0',
                  )}
                />
              </div>
            )}
          </div>
        );
      })}
    </div>
  );
}
