import { Button } from '@/components/ui/button';
import { formatDecimal } from '@/lib/formatNumber';
import { pageRange } from '@/lib/pagination';
import { cn } from '@/lib/utils';

export function RangeSummary({ page, pageSize, total, busy, noun }) {
  const { from, to } = pageRange(page, pageSize, total);
  return (
    <p role="status" className="text-size-12-5 text-ink-faint tabular-nums">
      {busy ? 'Actualizando…' : `Mostrando ${noun ? `${noun} ` : ''}${formatDecimal(from)}–${formatDecimal(to)} de ${formatDecimal(total)}`}
    </p>
  );
}

export function Paginador({ page, totalPages, onChange, total, pageSize, busy = false, alwaysShowRange = false, rangeNoun, className }) {
  const showRange = total != null && pageSize > 0;
  if (totalPages <= 1 && !(alwaysShowRange && showRange && total > 0)) return null;

  const controls =
    totalPages <= 1 ? null : (
    <>
      <Button
        variant="outline"
        size="sm"
        type="button"
        disabled={page <= 1}
        onClick={() => onChange(page - 1)}
        className="min-h-11 px-3 text-size-12-5 font-semibold text-ink disabled:text-(--disabled-fg) md:min-h-0">
        ← Anterior
      </Button>
      <span className="text-size-12-5 text-ink-faint">
        Página {page} de {totalPages}
      </span>
      <Button
        variant="outline"
        size="sm"
        type="button"
        disabled={page >= totalPages}
        onClick={() => onChange(page + 1)}
        className="min-h-11 px-3 text-size-12-5 font-semibold text-ink disabled:text-(--disabled-fg) md:min-h-0">
        Siguiente →
      </Button>
    </>
  );

  if (!showRange) {
    return <div className={cn('flex items-center justify-center gap-3 pt-2', className)}>{controls}</div>;
  }

  return (
    <div className={cn('flex flex-col items-center gap-2 border-t border-border px-4 py-3 sm:flex-row sm:justify-between', className)}>
      <RangeSummary page={page} pageSize={pageSize} total={total} busy={busy} noun={rangeNoun} />
      {controls && <div className="flex items-center justify-center gap-3">{controls}</div>}
    </div>
  );
}
