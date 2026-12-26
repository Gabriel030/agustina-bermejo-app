import { useId, useState } from 'react';
import { SlidersHorizontal } from 'lucide-react';
import { Card } from '@/components/Card';
import { InfoTip } from '@/components/InfoTip';
import { Button } from '@/components/ui/button';

export function ReportParametersCard({ activeCount, infoText, onClearFilters, children }) {
  const [open, setOpen] = useState(false);
  const panelId = useId();

  return (
    <Card className="flex flex-col gap-4 p-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-1">
          <h2 className="font-heading text-size-15 font-bold">Parámetros</h2>
          <InfoTip label="Cómo funcionan los parámetros">{infoText}</InfoTip>
        </div>
        <Button type="button" variant="outline" className="md:hidden" aria-expanded={open} aria-controls={panelId} onClick={() => setOpen((value) => !value)}>
          <SlidersHorizontal className="size-4" aria-hidden="true" />
          Filtros{activeCount > 0 ? ` (${activeCount})` : ''}
        </Button>
        <div className="flex items-center gap-2">
          {activeCount > 0 && (
            <Button type="button" variant="link" onClick={onClearFilters}>
              Limpiar todos
            </Button>
          )}
        </div>
      </div>
      <div id={panelId} className={open ? 'flex flex-col gap-4 md:flex' : 'hidden flex-col gap-4 md:flex'}>
        {children}
      </div>
    </Card>
  );
}
