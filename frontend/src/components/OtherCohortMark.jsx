import { GraduationCap } from 'lucide-react';
import { InfoTip } from '@/components/InfoTip';

export function OtherCohortMark({ cohortCode, className }) {
  if (!cohortCode) return null;

  return (
    <InfoTip label={`Cohorte ${cohortCode}, distinta a la de la comisión. Ver detalle`} className={className}>
      <span className="flex items-center gap-2 font-semibold text-ink">
        <GraduationCap className="size-3.5 shrink-0" aria-hidden="true" />
        Cohorte {cohortCode}
      </span>
      <span className="block">Distinta a la de la comisión</span>
    </InfoTip>
  );
}
