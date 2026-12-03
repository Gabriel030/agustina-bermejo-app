import { RefreshCw } from 'lucide-react';
import { Notice } from '@/components/Notice';
import { Button } from '@/components/ui/button';

export function PlanFailureNotice({ failure, onRefresh }) {
  if (!failure) return null;
  return (
    <Notice tone="danger" role="alert">
      {failure.message}
      {failure.kind === 'stale' && (
        <div className="mt-2">
          <Button type="button" variant="outline" size="sm" className="min-h-11 md:min-h-8" onClick={onRefresh}>
            <RefreshCw className="mr-1.5 size-3.5" aria-hidden="true" />
            Actualizar
          </Button>
        </div>
      )}
    </Notice>
  );
}
