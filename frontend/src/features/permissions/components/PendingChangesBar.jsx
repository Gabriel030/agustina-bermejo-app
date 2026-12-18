import { ChangesBar } from '@/components/ChangesBar';

export function PendingChangesBar({ changeCount, moduleCount, onDiscard, onReview }) {
  const moduleHint = `en ${moduleCount} ${moduleCount === 1 ? 'módulo' : 'módulos'}`;
  return <ChangesBar changeCount={changeCount} info={`Cambios ${moduleHint}. Cada cambio pide un motivo y queda en Auditoría.`} onDiscard={onDiscard} onReview={onReview} />;
}
