import { Card } from '@/components/Card';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { cn } from '@/lib/utils';

function VersionRow({ row, disabled, onView }) {
  return (
    <li className={cn('flex items-center justify-between gap-2 rounded-control p-2', row.isShown && 'bg-accent-soft')}>
      <div className="min-w-0">
        <b className="block text-size-13 font-bold text-ink tabular-nums">{row.label}</b>
        <small className="block text-size-12 text-ink-faint">{row.sub}</small>
      </div>
      <div className="flex shrink-0 items-center gap-2">
        <StatusPill tone={row.tone}>{row.tag}</StatusPill>
        {row.viewNumber !== undefined && (
          <Button type="button" variant="outline" size="sm" aria-label={`Ver ${row.label}`} disabled={disabled} onClick={() => onView(row.viewNumber)}>
            Ver
          </Button>
        )}
      </div>
    </li>
  );
}

export function VersionsList({ help, rows, disabled, onView }) {
  return (
    <Card as="section" aria-label="Historial de versiones" className="flex flex-col gap-3 p-4">
      <div className="flex flex-col gap-0.5">
        <h2 className="text-size-15 font-bold text-ink">Historial de versiones</h2>
        <p className="text-size-12 text-ink-faint">{help}</p>
      </div>
      {rows.length === 0 ? (
        <p className="text-size-13 text-ink-faint">Todavía no hay versiones publicadas.</p>
      ) : (
        <ul className="flex flex-col gap-1">
          {rows.map((row) => (
            <VersionRow key={row.key} row={row} disabled={disabled} onView={onView} />
          ))}
        </ul>
      )}
    </Card>
  );
}
