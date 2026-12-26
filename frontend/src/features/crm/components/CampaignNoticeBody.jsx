import { Megaphone, TriangleAlert } from 'lucide-react';
import { Notice } from '@/components/Notice';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { formatearFecha } from '@/lib/comisiones';

export function CampaignNoticeBody({ notice, appliesText, emptyText }) {
  if (notice.status === 'loading') {
    return (
      <div role="status" aria-busy="true" aria-label="Cargando campaña">
        <Skeleton className="h-16" />
      </div>
    );
  }
  if (notice.status === 'error') {
    return (
      <Notice tone="danger" role="alert" icon={TriangleAlert} title="No pudimos consultar las campañas">
        <Button variant="outline" size="sm" onClick={notice.retry}>
          Reintentar
        </Button>
      </Notice>
    );
  }
  if (notice.status === 'empty') {
    return <p className="text-size-13 text-ink-soft">{emptyText}</p>;
  }
  return (
    <Notice tone="accent" icon={Megaphone} title={`Campaña de mayor beneficio: ${notice.campaign.name}`}>
      {`${appliesText}. Vigente hasta el ${formatearFecha(notice.campaign.validTo)}.`}
    </Notice>
  );
}
