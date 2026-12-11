import { useId } from 'react';
import { EmptyState } from '@/components/EmptyState';
import { FeeChargeCard } from './FeeChargeCard';
import { planningReasonLabels, simulationTitle } from './feeSimulatorLabels';

function NoChargesReasons({ codes }) {
  const reasons = planningReasonLabels(codes);
  if (reasons.length === 0) {
    return <EmptyState title="No hay cargos para este período" description="No hay nada para emitir en el mes elegido." />;
  }
  return (
    <EmptyState
      title="No se emite ningún cargo en este período"
      description={
        <ul className="flex list-none flex-col gap-1">
          {reasons.map((reason) => (
            <li key={reason}>{reason}</li>
          ))}
        </ul>
      }
    />
  );
}

export function FeeSimulationResult({ simulation, studentName, stale, invoicesPath }) {
  const titleId = useId();
  return (
    <section aria-labelledby={titleId} aria-live="polite" className="flex flex-col gap-4">
      <h2 id={titleId} className="font-heading text-size-16 font-semibold text-ink">
        {simulationTitle(simulation.period, studentName)}
      </h2>
      {stale && (
        <p role="status" className="rounded-control bg-neutral-bg p-3 text-sm text-ink">
          La consulta cambió. Tocá «Simular» para actualizar el resultado.
        </p>
      )}
      {simulation.charges.length === 0 ? (
        <NoChargesReasons codes={simulation.planningDecisionCodes} />
      ) : (
        simulation.charges.map((charge, index) => (
          <FeeChargeCard key={`${charge.feeType}-${charge.dueDate}-${index}`} charge={charge} invoicesPath={invoicesPath} />
        ))
      )}
      <details className="rounded-control border border-border p-3 text-sm text-ink-soft">
        <summary className="flex min-h-11 cursor-pointer items-center font-medium text-accent-ink">¿Cómo se elige el ganador?</summary>
        <p className="pt-2">Gana el que más ahorra; si empatan, beca, cohorte, pago anual; después prioridad y el otorgado primero.</p>
      </details>
    </section>
  );
}
