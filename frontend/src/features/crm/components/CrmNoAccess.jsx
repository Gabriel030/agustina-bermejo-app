import { Lock } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';

export function CrmNoAccess() {
  return (
    <EmptyState
      icon={Lock}
      title="No tenés acceso al CRM"
      description="Este módulo es para Preceptores, Administrativos y Directivos. Si lo necesitás, pedíselo a un Director."
    />
  );
}
