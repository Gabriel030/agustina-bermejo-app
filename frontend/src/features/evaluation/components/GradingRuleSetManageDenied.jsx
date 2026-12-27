import { Lock } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';

export function GradingRuleSetManageDenied({ action }) {
  return (
    <EmptyState
      icon={Lock}
      title="No tenés permiso para editar reglas"
      description="Pedile al Director o al Subdirector que haga el cambio."
      action={action}
    />
  );
}
