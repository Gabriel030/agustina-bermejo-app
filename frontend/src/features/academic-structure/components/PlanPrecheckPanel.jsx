import { CircleCheck, TriangleAlert } from 'lucide-react';
import { Notice } from '@/components/Notice';
import { StatusPill } from '@/components/StatusPill';
import { creditsBlockMessage } from '@/features/academic-structure/lib/resolutionPlan';

export function PlanPrecheckPanel({ precheck }) {
  const blockMessage = creditsBlockMessage(precheck);
  const warnings = precheck.warnings ?? [];

  return (
    <section className="flex flex-col gap-3" aria-labelledby="plan-precheck-title">
      <h3 id="plan-precheck-title" className="text-size-15 font-bold text-ink">
        Chequeo previo
      </h3>
      {blockMessage ? (
        <Notice tone="danger" role="alert" title="No se puede activar el plan todavía" icon={TriangleAlert}>
          {blockMessage}
        </Notice>
      ) : (
        precheck.usesCredits !== false && (
          <Notice tone="success" title="Los créditos alcanzan" icon={CircleCheck}>
            {precheck.totalsDefined
              ? `Las materias suman ${precheck.availableCredits} de ${precheck.requiredCredits} créditos.`
              : 'El plan no define créditos requeridos: no se bloquea por créditos.'}
          </Notice>
        )
      )}
      {warnings.length === 0 ? (
        <p className="text-size-13 text-ink-soft">Sin advertencias.</p>
      ) : (
        <ul className="flex flex-col gap-2" aria-label="Advertencias del chequeo previo">
          {warnings.map((warning, index) => (
            <li key={`${warning.code}-${warning.subjectId}-${index}`} className="flex flex-wrap items-center gap-2">
              <StatusPill tone="warning">Advertencia</StatusPill>
              <span className="text-size-13 text-ink">{warning.message}</span>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
