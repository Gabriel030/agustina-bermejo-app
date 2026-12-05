import { StatCard } from '@/components/StatCard';
import { cn } from '@/lib/utils';

export function WhatsAppStats({ dailyLimit, approvedTemplates, totalTemplates }) {
  const loaded = approvedTemplates !== null;
  const none = loaded && approvedTemplates === 0;
  let caption = 'no se pudo cargar';
  if (loaded) caption = none ? 'ninguna lista para enviar' : 'listas para enviar';

  return (
    <div className="grid grid-cols-2 gap-4">
      <StatCard label="Tope diario">
        <div className="font-heading text-size-20 font-bold text-ink">{dailyLimit}</div>
        <div className="text-size-12 text-ink-soft">mensajes por día</div>
      </StatCard>
      <StatCard label="Plantillas aprobadas" className={cn(none && 'border-transparent bg-warning-bg')}>
        <div className="font-heading text-size-20 font-bold text-ink">{loaded ? `${approvedTemplates} de ${totalTemplates}` : '—'}</div>
        <div className="text-size-12 text-ink-soft">{caption}</div>
      </StatCard>
    </div>
  );
}
