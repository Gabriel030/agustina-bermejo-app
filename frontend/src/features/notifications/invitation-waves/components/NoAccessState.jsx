import { Lock } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';
import { Card } from '@/components/Card';

export function NoAccessState({ permission, action }) {
  return (
    <Card className="flex flex-1 flex-col p-8 sm:p-12" role="note">
      <EmptyState
        icon={Lock}
        title="No tenés acceso a esta pantalla"
        description={`Pedile al Director que te habilite el permiso correspondiente (${permission}).`}
        action={action}
      />
    </Card>
  );
}
