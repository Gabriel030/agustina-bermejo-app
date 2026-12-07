import { TriangleAlert } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';
import { Button } from '@/components/ui/button';

export function CoverageLoadError({ title, onRetry }) {
  return (
    <div role="alert">
      <EmptyState
        icon={<TriangleAlert className="size-6 text-danger-ink" aria-hidden="true" />}
        title={title}
        description="Revisá tu conexión y volvé a intentar."
        action={
          <Button variant="outline" onClick={onRetry}>
            Reintentar
          </Button>
        }
      />
    </div>
  );
}
