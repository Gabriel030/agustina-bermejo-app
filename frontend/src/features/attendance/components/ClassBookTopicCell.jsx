import { Ban } from 'lucide-react';
import { StatusPill } from '@/components/StatusPill';

export function ClassBookTopicCell({ entry }) {
  if (entry.canceled) {
    return (
      <span className="flex flex-wrap items-center gap-2">
        <StatusPill tone="warning" icon={Ban}>Cancelada</StatusPill>
        {entry.observations && <span className="text-ink-faint">{entry.observations}</span>}
      </span>
    );
  }
  if (entry.withoutTopic) return <span className="italic text-ink-faint">Sin tema cargado</span>;
  return (
    <span className="flex max-w-[380px] flex-col">
      <span>{entry.topic}</span>
      {entry.observations && <span className="text-size-12 text-ink-faint">Obs.: {entry.observations}</span>}
    </span>
  );
}
