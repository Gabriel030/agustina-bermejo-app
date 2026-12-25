import { Calculator } from 'lucide-react';
import { Card } from '@/components/Card';
import { GradeRoundingSettings } from '@/features/evaluation';

export function InstituteGradeRoundingCard() {
  return (
    <Card className="flex flex-col gap-4 p-5" aria-labelledby="institute-grade-rounding-title">
      <h2 id="institute-grade-rounding-title" className="flex items-center gap-2 font-heading text-size-17 font-semibold text-ink">
        <Calculator aria-hidden="true" className="size-4 text-primary" />
        Redondeo de notas
      </h2>
      <GradeRoundingSettings idPrefix="institute-grade-rounding" />
    </Card>
  );
}
