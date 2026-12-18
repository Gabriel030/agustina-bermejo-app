import { Recycle } from 'lucide-react';
import { InfoTip } from '@/components/InfoTip';
import { isRepeater } from '@/lib/repeater';

export function RepeaterMark({ attemptNumber, className }) {
  if (!isRepeater(attemptNumber)) return null;

  return (
    <InfoTip label={`Recursa la materia, ${attemptNumber}.º intento. Ver detalle`} className={className}>
      <span className="flex items-center gap-2 font-semibold text-ink">
        <Recycle className="size-3.5 shrink-0" aria-hidden="true" />
        Recursa la materia
      </span>
      <span className="block font-bold">{attemptNumber}.º intento</span>
    </InfoTip>
  );
}
