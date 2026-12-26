import { TriangleAlert } from 'lucide-react';
import { Notice } from '@/components/Notice';
import { BUDGET_LINE_LABEL, budgetNeedsAttention, USAGE_LEVEL_TONE } from '@/features/crm/lib/budget';

const ALERT_MESSAGE = {
  WARNING: (line) => `${line} está cerca del tope: llegó al 80 % o más.`,
  CEILING_REACHED: (line) => `${line} alcanzó su tope: lo que se sume ahora queda fuera del tope, por excepción aprobada por Dirección.`,
};

export function BudgetUsageAlerts({ budgets }) {
  const alerts = budgets.filter(budgetNeedsAttention);
  if (alerts.length === 0) return null;
  return (
    <div className="flex flex-col gap-2">
      {alerts.map((budget) => (
        <Notice key={budget.id} tone={USAGE_LEVEL_TONE[budget.usageLevel]} icon={TriangleAlert}>
          {ALERT_MESSAGE[budget.usageLevel](BUDGET_LINE_LABEL[budget.line] ?? budget.line)}
        </Notice>
      ))}
    </div>
  );
}
