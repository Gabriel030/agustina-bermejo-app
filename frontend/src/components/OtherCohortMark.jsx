import { GraduationCap } from 'lucide-react';
import { PopoverMark } from '@/components/PopoverMark';

export function OtherCohortMark({ cohortCode, className }) {
  if (!cohortCode) return null;

  return (
    <PopoverMark
      slot="other-cohort-mark"
      label={`Cohorte ${cohortCode}, distinta a la de la comisión. Ver detalle`}
      icon={GraduationCap}
      className={className}
    >
      <span>Cohorte {cohortCode}</span>
      <span className="font-normal text-ink-faint">Distinta a la de la comisión</span>
    </PopoverMark>
  );
}
