import { Hourglass } from 'lucide-react';
import { GlassCard } from '@/components/GlassCard';
import { ProgressBar } from '@/components/ProgressBar';
import { blockLabel } from '../importBlocks';
import { blockProgress, countOf } from '../importLabels';

export function ImportProgressPanel({ batch }) {
  const done = countOf(batch.counters, 'COMMITTED');
  return (
    <GlassCard className="flex flex-col gap-4 p-5" aria-live="polite" aria-busy="true">
      <div className="flex items-center gap-2">
        <Hourglass className="size-5 shrink-0 text-primary" aria-hidden="true" />
        <span className="font-heading text-size-26 font-bold text-ink tabular-nums" data-testid="import-progress-done">
          {done.toLocaleString('es-AR')}
        </span>
        <span className="text-size-14 text-ink-soft">filas importadas</span>
      </div>
      <p className="text-size-14 font-semibold text-primary">Procesando…</p>
      <p className="text-size-14 text-ink-faint">Se actualiza sola. Podés salir de esta pantalla: la importación sigue.</p>
      <div className="flex flex-col gap-3">
        {batch.counters.map((block) => (
          <ProgressBar key={block.entityType} label={blockLabel(block.entityType)} value={blockProgress(block)} />
        ))}
      </div>
    </GlassCard>
  );
}
