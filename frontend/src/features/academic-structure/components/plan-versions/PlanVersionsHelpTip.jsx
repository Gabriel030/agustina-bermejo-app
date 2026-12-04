import { useState } from 'react';
import { Info } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Tooltip, TooltipContent, TooltipProvider, TooltipTrigger } from '@/components/ui/tooltip';

export function PlanVersionsHelpTip() {
  const [open, setOpen] = useState(false);
  return (
    <TooltipProvider>
      <Tooltip open={open} onOpenChange={setOpen}>
        <TooltipTrigger asChild>
          <Button
            type="button"
            variant="ghost"
            size="icon-sm"
            className="size-11 md:size-8"
            aria-label="Cómo funcionan las versiones"
            onClick={() => setOpen((current) => !current)}
          >
            <Info className="size-4" aria-hidden="true" />
          </Button>
        </TooltipTrigger>
        <TooltipContent side="bottom" className="max-w-72 whitespace-normal">
          Cada cohorte nueva toma la versión vigente. Los alumnos de una versión vencida siguen en ella hasta egresar.
        </TooltipContent>
      </Tooltip>
    </TooltipProvider>
  );
}
