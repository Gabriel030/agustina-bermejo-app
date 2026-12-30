import { useState } from 'react';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/Card';

export function LockedPlanAddForm({ label, picker, onReview, onCancel }) {
  const [selected, setSelected] = useState(null);
  return (
    <Card className="flex flex-col gap-3 p-3">
      <p className="text-size-12 font-semibold uppercase tracking-wide text-ink-faint">{label}</p>
      {picker({ selected, onSelect: setSelected })}
      <div className="flex justify-end gap-2">
        <Button variant="outline" size="sm" onClick={onCancel}>
          Cancelar
        </Button>
        <Button variant="primary" size="sm" disabled={!selected} onClick={() => onReview(selected)}>
          Revisar impacto
        </Button>
      </div>
    </Card>
  );
}
