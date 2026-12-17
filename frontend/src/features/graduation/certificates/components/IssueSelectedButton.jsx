import { Award, Lock } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Tooltip, TooltipContent, TooltipProvider, TooltipTrigger } from '@/components/ui/tooltip';

const DISABLED_REASON = 'Seleccioná al menos un egresado listo para emitir.';

export function IssueSelectedButton({ disabled, onClick, className }) {
  function handleClick(event) {
    if (disabled) {
      event.preventDefault();
      return;
    }
    onClick();
  }
  return (
    <>
      <TooltipProvider>
        <Tooltip open={disabled ? undefined : false}>
          <TooltipTrigger asChild>
            <Button
              type="button"
              variant="secondary"
              className={className}
              aria-disabled={disabled || undefined}
              aria-describedby={disabled ? 'issue-selected-disabled-reason' : undefined}
              onClick={handleClick}
            >
              {disabled ? <Lock aria-hidden="true" /> : <Award aria-hidden="true" />}
              Emitir seleccionados
            </Button>
          </TooltipTrigger>
          {disabled && <TooltipContent>{DISABLED_REASON}</TooltipContent>}
        </Tooltip>
      </TooltipProvider>
      {disabled && (
        <span id="issue-selected-disabled-reason" className="sr-only">
          {DISABLED_REASON}
        </span>
      )}
    </>
  );
}
