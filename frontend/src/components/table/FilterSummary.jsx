import { Button } from '@/components/ui/button';

export function FilterSummary({ count, onClear }) {
  if (!count) return null;
  return (
    <div className="flex items-center gap-2 text-sm text-ink-soft">
      <span className="font-semibold tabular-nums">{count === 1 ? '1 filtro activo' : `${count} filtros activos`}</span>
      <Button type="button" variant="ghost" size="xs" className="pointer-coarse:min-h-11" onClick={onClear}>
        Limpiar todos
      </Button>
    </div>
  );
}
