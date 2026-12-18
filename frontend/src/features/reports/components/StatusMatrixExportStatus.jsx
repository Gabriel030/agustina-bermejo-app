import { Button } from '@/components/ui/button';
import { Notice } from '@/components/Notice';
import { EXPORT_FORMAT_LABELS } from '@/features/reports/lib/statusMatrix';

export function StatusMatrixExportStatus({ state, format, filename, onRetry }) {
  if (state === 'busy') {
    return (
      <Notice tone="neutral" role="status">
        Generando {EXPORT_FORMAT_LABELS[format].noun}. Podés seguir usando la pantalla; la descarga empieza sola.
      </Notice>
    );
  }
  if (state === 'done') {
    return (
      <Notice tone="success" role="status">
        Listo: {filename} se descargó.
      </Notice>
    );
  }
  if (state === 'error') {
    return (
      <Notice tone="danger" role="alert" className="flex flex-wrap items-center gap-3">
        <span className="min-w-0 flex-1">No pudimos generar {EXPORT_FORMAT_LABELS[format].noun}. Probá de nuevo; se repite con las mismas opciones.</span>
        <Button type="button" variant="outline" onClick={onRetry}>
          Reintentar
        </Button>
      </Notice>
    );
  }
  return null;
}
