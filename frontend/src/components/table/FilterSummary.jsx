import { Button } from '@/components/ui/button';

export function FilterSummary({ count, description, onClear }) {
  if (!count) return null;
  const counter = count === 1 ? '1 filtro activo' : `${count} filtros activos`;
  const text = description ? `${counter} · ${description}` : counter;
  return (
    <div className="flex items-center gap-2 text-sm text-ink-soft">
      <span className="font-semibold tabular-nums">{text}</span>
      <Button type="button" variant="ghost" size="xs" className="pointer-coarse:min-h-11" onClick={onClear}>
        Limpiar todos
      </Button>
    </div>
  );
}
