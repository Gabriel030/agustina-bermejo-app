import { Card } from '@/components/Card';
import { Skeleton } from '@/components/Skeleton';

const ROWS = [1, 2, 3];

export function ReleaseNotesLoading() {
  return (
    <Card data-testid="release-notes-loading" aria-busy="true" className="flex flex-col gap-4 p-4">
      <span role="status" className="sr-only">
        Cargando novedades
      </span>
      <Skeleton className="h-5 w-2/5" />
      {ROWS.map((row) => (
        <div key={row} className="flex gap-3">
          <Skeleton className="size-9 shrink-0" />
          <div className="flex flex-1 flex-col gap-2">
            <Skeleton className="h-3.5 w-1/2" />
            <Skeleton className="h-3 w-11/12" />
          </div>
        </div>
      ))}
    </Card>
  );
}
