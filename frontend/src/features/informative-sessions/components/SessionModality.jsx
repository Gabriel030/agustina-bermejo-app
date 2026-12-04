import { MapPin, Video } from 'lucide-react';
import { MODALITY_LABELS } from '@/features/informative-sessions/lib/sessionForm';

export function SessionModality({ session, withPlace = true }) {
  const Icon = session.modality === 'ONLINE' ? Video : MapPin;
  return (
    <div className="flex items-center gap-2">
      <Icon className="size-4 text-ink-faint" aria-hidden="true" />
      <div className="min-w-0">
        <div className="font-semibold text-ink">{MODALITY_LABELS[session.modality]}</div>
        {withPlace && session.modality === 'IN_PERSON' && session.location && (
          <div className="truncate text-size-13 text-ink-soft">{session.location}</div>
        )}
      </div>
    </div>
  );
}
