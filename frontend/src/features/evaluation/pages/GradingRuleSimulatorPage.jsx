import { useMemo, useState } from 'react';
import { PageContainer } from '@/components/PageContainer';
import { useDebouncedValue } from '@/hooks/useDebouncedValue';
import { GradingRuleSimulatorGrades } from '@/features/evaluation/components/GradingRuleSimulatorGrades';
import { GradingRuleSimulatorResult } from '@/features/evaluation/components/GradingRuleSimulatorResult';
import { GradingRuleSimulatorRules } from '@/features/evaluation/components/GradingRuleSimulatorRules';
import { GradingRuleSimulatorSetup } from '@/features/evaluation/components/GradingRuleSimulatorSetup';
import { GradingRuleSimulatorSituation } from '@/features/evaluation/components/GradingRuleSimulatorSituation';
import { useGradingRuleSimulation } from '@/features/evaluation/hooks/useGradingRuleSimulation';
import {
  INITIAL_GRADING_RULE_FORM,
  buildSimulationRequest,
  fieldIdForMissingLabel,
  gradingRulesFor,
  hasAnyGrade,
  resultViewOf,
} from '@/features/evaluation/lib/gradingRuleSimulator';

const PAGE_DESCRIPTION = 'Cargá las notas de un alumno de ejemplo y mirá cómo quedaría en la materia. Es solo una prueba: no se guarda nada ni cambia ningún cierre.';
const REQUEST_DEBOUNCE_MS = 250;

export function GradingRuleSimulatorPage() {
  const [form, setForm] = useState(INITIAL_GRADING_RULE_FORM);
  const request = useMemo(() => buildSimulationRequest(form), [form]);
  const debouncedRequest = useDebouncedValue(request, REQUEST_DEBOUNCE_MS);
  const hasGrades = hasAnyGrade(form);
  const simulationQuery = useGradingRuleSimulation(debouncedRequest, hasGrades);
  const view = resultViewOf({
    hasGrades,
    isPending: simulationQuery.isPending,
    isError: simulationQuery.isError,
    error: simulationQuery.error,
    simulation: simulationQuery.data,
  });
  const appliedRuleName = view.kind === 'result' ? view.simulation.appliedRuleName : null;

  function updateForm(changes) {
    setForm((current) => ({ ...current, ...changes }));
  }

  function updateGrade(gradesKey, index, text) {
    setForm((current) => ({ ...current, [gradesKey]: current[gradesKey].map((value, position) => (position === index ? text : value)) }));
  }

  function focusMissingField(label) {
    const fieldId = fieldIdForMissingLabel(form, label);
    if (fieldId) document.getElementById(fieldId)?.focus();
  }

  return (
    <PageContainer title="Probar reglas de aprobación" description={PAGE_DESCRIPTION}>
      <div className="grid gap-4 lg:grid-cols-[minmax(0,1fr)_minmax(0,24rem)] lg:items-start">
        <div className="order-2 flex flex-col gap-4 lg:order-1">
          <GradingRuleSimulatorSetup form={form} onChange={updateForm} />
          <GradingRuleSimulatorGrades form={form} onGradeChange={updateGrade} />
          <GradingRuleSimulatorSituation form={form} onChange={updateForm} />
        </div>
        <div className="order-1 flex flex-col gap-4 lg:sticky lg:top-4 lg:order-2">
          <GradingRuleSimulatorResult
            view={view}
            busy={simulationQuery.isFetching}
            freeByAbsences={form.freeByAbsences}
            onRetry={() => simulationQuery.refetch()}
            onFocusMissing={focusMissingField}
          />
          <GradingRuleSimulatorRules rules={gradingRulesFor(form.hasFinal)} appliedRuleName={appliedRuleName} />
        </div>
      </div>
    </PageContainer>
  );
}
