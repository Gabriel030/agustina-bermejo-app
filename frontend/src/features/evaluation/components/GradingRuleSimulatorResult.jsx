import { PenLine } from 'lucide-react';
import { Card } from '@/components/Card';
import { DescriptionList } from '@/components/DescriptionList';
import { EmptyState } from '@/components/EmptyState';
import { Notice } from '@/components/Notice';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { conditionPresentationOf, formatFinalGrade } from '@/features/evaluation/lib/gradingRuleSimulator';

export function GradingRuleSimulatorResult({ view, busy, freeByAbsences, onRetry, onFocusMissing }) {
  return (
    <Card className="flex flex-col gap-3 p-4" aria-live="polite" aria-busy={busy || view.kind === 'loading'}>
      <h2 className="text-size-16 font-semibold text-ink">Resultado</h2>
      <ResultBody view={view} freeByAbsences={freeByAbsences} onRetry={onRetry} onFocusMissing={onFocusMissing} />
    </Card>
  );
}

function ResultBody({ view, freeByAbsences, onRetry, onFocusMissing }) {
  if (view.kind === 'forbidden') {
    return (
      <EmptyState
        variant="forbidden"
        title="No tenés acceso a esta pantalla"
        description="Las reglas de aprobación las ven y prueban el Director y el Subdirector. Si necesitás consultarlas, pedíselo a Dirección."
      />
    );
  }
  if (view.kind === 'empty') {
    return <EmptyState icon={PenLine} title="Cargá las notas de ejemplo" description="Cuando completes los parciales y los trabajos prácticos vas a ver acá cómo queda el alumno." />;
  }
  if (view.kind === 'loading') {
    return (
      <div className="flex flex-col gap-2.5 py-1">
        <span className="sr-only">Calculando…</span>
        <Skeleton className="h-4 w-3/5" />
        <Skeleton className="h-4 w-full" />
        <Skeleton className="h-4 w-4/5" />
      </div>
    );
  }
  if (view.kind === 'error') {
    return (
      <div className="flex flex-col items-start gap-3">
        <Notice tone="danger" role="alert">
          No pudimos calcular el resultado. Revisá que las notas estén entre 1 y 10 e intentá de nuevo.
        </Notice>
        <Button type="button" variant="primary" className="min-h-11" onClick={onRetry}>
          Reintentar
        </Button>
      </div>
    );
  }
  if (view.kind === 'pending') {
    return <PendingBody missing={view.missing} onFocusMissing={onFocusMissing} />;
  }
  return <ResolvedBody simulation={view.simulation} freeByAbsences={freeByAbsences} />;
}

function PendingBody({ missing, onFocusMissing }) {
  return (
    <div className="flex flex-col gap-3">
      <div>
        <StatusPill tone="neutral">Pendiente</StatusPill>
      </div>
      <p className="text-size-13 text-ink-soft">Todavía no se puede decidir.</p>
      {missing.length > 0 && (
        <Notice tone="warning" title="Falta cargar">
          <ul className="flex flex-wrap gap-x-3 gap-y-1">
            {missing.map((label) => (
              <li key={label}>
                <Button type="button" variant="link" className="min-h-11 px-0 font-semibold" onClick={() => onFocusMissing(label)}>
                  {label}
                </Button>
              </li>
            ))}
          </ul>
        </Notice>
      )}
    </div>
  );
}

function ResolvedBody({ simulation, freeByAbsences }) {
  const condition = conditionPresentationOf(simulation);
  const items = [{ label: 'Regla que decidió', value: simulation.appliedRuleName ?? 'Ninguna regla' }];

  return (
    <div className="flex flex-col gap-3">
      <div>
        <StatusPill tone={condition.tone} className="text-size-16 font-bold">
          {condition.label}
        </StatusPill>
      </div>
      {simulation.finalGrade != null ? (
        <div className="flex flex-col">
          <span className="text-size-26 font-heading font-bold tabular-nums text-ink">{formatFinalGrade(simulation.finalGrade)}</span>
          <span className="text-size-13 text-ink-soft">Nota final de cursada</span>
        </div>
      ) : (
        <p className="text-size-13 text-ink-soft">Sin nota final de cursada.</p>
      )}
      <DescriptionList items={items} labelWidth="10rem" />
      {simulation.condition === 'PROMOTION_CONDITIONAL' && (
        <Notice tone="warning">Las reglas dicen «Promociona», pero la deuda o la documentación impiden promocionar: queda condicionada.</Notice>
      )}
      {freeByAbsences && <Notice tone="neutral">El máximo de inasistencias se tiene en cuenta al cerrar la comisión.</Notice>}
    </div>
  );
}
