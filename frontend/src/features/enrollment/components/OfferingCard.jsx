import { Link } from 'react-router-dom';
import { Megaphone } from 'lucide-react';
import { Card } from '@/components/Card';
import { InfoTip } from '@/components/InfoTip';
import { formatMoney } from '@/lib/billing';
import { OfferingImage } from '@/components/OfferingImage';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { AREA_LABELS, ADMISSION_BADGES } from '@/features/enrollment/lib/catalogOffering';

function AdmissionBadge({ item, badge }) {
  if (item.kind === 'course') return <StatusPill tone={ADMISSION_BADGES.unknown.tone}>{ADMISSION_BADGES.unknown.label}</StatusPill>;
  if (!badge) return <Skeleton className="h-[26px] w-32 rounded-full" />;
  return <StatusPill tone={badge.tone}>{badge.label}</StatusPill>;
}

function CampaignMark({ item, campaign, pending }) {
  if (item.kind !== 'program') return null;
  return (
    <div className="flex min-h-[26px] min-w-0 max-w-full items-center">
      {pending && <Skeleton className="h-[26px] w-40 max-w-full rounded-full" />}
      {!pending && campaign && (
        <StatusPill tone="accent" icon={Megaphone} className="min-w-0 max-w-full truncate">
          {`Campaña: ${campaign.name}`}
        </StatusPill>
      )}
    </div>
  );
}

function CourseFacts({ item }) {
  if (item.kind !== 'course') return null;
  const [next, ...later] = item.starts;
  return (
    <div className="flex flex-col gap-1">
      {next && (
        <div className="flex items-center gap-2 text-size-13 text-ink-soft">
          <span>{`Próximo inicio ${next.text}`}</span>
          {later.length > 0 && (
            <InfoTip label={`Otras fechas de ${item.name}`}>
              <p className="font-semibold text-ink">Otras fechas</p>
              <ul className="mt-1">
                {later.map((start) => (
                  <li key={start.id}>{start.text}</li>
                ))}
              </ul>
            </InfoTip>
          )}
        </div>
      )}
      {item.price && <p className="font-semibold text-ink">{formatMoney(item.price)}</p>}
    </div>
  );
}

export function OfferingCard({ item, badge, campaign, campaignPending = false }) {
  const areaLabel = AREA_LABELS[item.area];
  const meta = [item.duration, item.modality].filter(Boolean);
  return (
    <li>
      <Card className="flex h-full min-w-0 flex-col overflow-hidden p-0">
        <OfferingImage
          imageUrl={item.imageUrl}
          fallback={
            <div
              aria-hidden="true"
              className="flex aspect-video w-full items-center justify-center bg-accent-soft font-heading text-size-20 font-bold text-(--accent)"
            >
              {item.name.slice(0, 1).toUpperCase()}
            </div>
          }
        />
        <div className="flex flex-1 flex-col gap-2 p-4">
        <div className="flex flex-wrap items-center gap-1.5">
          <StatusPill tone="neutral">{item.typeLabel}</StatusPill>
          {areaLabel && <StatusPill tone="accent">{areaLabel}</StatusPill>}
          <AdmissionBadge item={item} badge={badge} />
        </div>
        <CampaignMark item={item} campaign={campaign} pending={campaignPending} />
        <h3 className="font-heading text-size-15 font-semibold text-ink">{item.name}</h3>
        {meta.length > 0 && (
          <div className="flex flex-wrap gap-x-3 gap-y-1 text-size-13 text-ink-soft">
            {meta.map((part) => (
              <span key={part}>{part}</span>
            ))}
          </div>
        )}
        <CourseFacts item={item} />
        <div className="mt-auto flex justify-end pt-1 max-sm:[&>a]:w-full">
          <Button asChild variant="outline" className="min-h-11 sm:min-h-9">
            <Link to={item.to} aria-label={`Ver detalle de ${item.name}`}>
              Ver detalle
            </Link>
          </Button>
        </div>
        </div>
      </Card>
    </li>
  );
}
