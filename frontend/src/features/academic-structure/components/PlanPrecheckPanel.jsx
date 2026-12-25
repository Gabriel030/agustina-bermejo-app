import { Link } from 'react-router-dom';
import { CircleCheck, TriangleAlert } from 'lucide-react';
import { Notice } from '@/components/Notice';
import { StatusPill } from '@/components/StatusPill';
import { creditsBlockMessage } from '@/features/academic-structure/lib/resolutionPlan';

const SUBJECT_ACTION_LINK_CLASS = 'text-size-13 font-medium text-primary underline underline-offset-2';

export function PlanPrecheckPanel({ precheck, subjectsBasePath = null, canOpenSubjects = false }) {
  const blockMessage = creditsBlockMessage(precheck);
  const warnings = precheck.warnings ?? [];

  return (
    <section className="flex flex-col gap-3" aria-labelledby="plan-precheck-title">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h3 id="plan-precheck-title" className="text-size-15 font-bold text-ink">
          Chequeo previo
        </h3>
        {subjectsBasePath && (
          <Link to={`${subjectsBasePath}/gestion-academica/nueva`} target="_blank" rel="noopener noreferrer" className={SUBJECT_ACTION_LINK_CLASS}>
            Crear materia nueva (se abre en otra pestaña)
          </Link>
        )}
      </div>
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
              {subjectsBasePath && canOpenSubjects && warning.code === 'SUBJECT_NOT_ACTIVE' && (
                <Link
                  to={`${subjectsBasePath}/gestion-academica/${warning.subjectId}`}
                  target="_blank"
                  rel="noopener noreferrer"
                  className={SUBJECT_ACTION_LINK_CLASS}
                >
                  Abrir la materia (otra pestaña)
                </Link>
              )}
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
