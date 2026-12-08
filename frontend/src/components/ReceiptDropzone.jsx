import { FileCheck2, FileX2, Plus, X } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { cn } from '@/lib/utils';

function formatFileSize(bytes) {
  if (bytes < 1024 * 1024) return `${Math.max(1, Math.round(bytes / 1024))} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(1).replace('.', ',')} MB`;
}

export function ReceiptDropzone({
  file,
  error,
  errorId,
  onSelect,
  onRemove,
  title = 'Subí tu comprobante',
  hint = 'PDF, JPG o PNG · máximo 5 MB',
  accept = '.pdf,.jpg,.jpeg,.png',
  inputLabel = 'Comprobante de transferencia',
}) {
  function handleChange(event) {
    const selected = event.target.files?.[0] ?? null;
    event.target.value = '';
    if (selected) onSelect(selected);
  }

  return (
    <div className="flex flex-col gap-2">
      {file ? (
        <div
          className={cn(
            'flex items-center gap-3 rounded-card border px-4 py-3',
            error ? 'border-danger bg-danger-bg' : 'border-border bg-neutral-bg/40',
          )}
        >
          {error ? (
            <FileX2 className="size-5 shrink-0 text-danger" aria-hidden="true" />
          ) : (
            <FileCheck2 className="size-5 shrink-0 text-success" aria-hidden="true" />
          )}
          <div className="flex min-w-0 flex-1 flex-col">
            <span className="truncate text-sm font-semibold text-ink">{file.name}</span>
            <span className="text-xs text-ink-faint">{formatFileSize(file.size)}</span>
          </div>
          <Button type="button" variant="ghost" size="sm" onClick={onRemove} aria-label={`Quitar ${file.name}`}>
            <X className="size-4" aria-hidden="true" />
            Quitar
          </Button>
        </div>
      ) : (
        <label
          className={cn(
            'flex cursor-pointer flex-col items-center gap-1.5 rounded-card border-2 border-dashed px-4 py-8 text-center transition-colors focus-within:ring-2 focus-within:ring-ring hover:border-primary/60',
            error ? 'border-danger' : 'border-border',
          )}
        >
          <Plus className="size-6 text-ink-faint" aria-hidden="true" />
          <span className="text-sm font-semibold text-ink">{title}</span>
          <span className="text-xs text-ink-faint">{hint}</span>
          <input
            type="file"
            accept={accept}
            className="sr-only"
            aria-label={inputLabel}
            aria-invalid={Boolean(error)}
            aria-describedby={error ? errorId : undefined}
            onChange={handleChange}
          />
        </label>
      )}
      {error && (
        <p id={errorId} role="alert" className="text-sm text-danger">
          {error}
        </p>
      )}
    </div>
  );
}
