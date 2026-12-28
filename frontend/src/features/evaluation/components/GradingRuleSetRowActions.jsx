import { MoreHorizontal } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuTrigger } from '@/components/ui/dropdown-menu';

function canRetire(ruleSet) {
  return !ruleSet.systemDefault && ruleSet.status !== 'RETIRED';
}

export function GradingRuleSetRowActions({ ruleSet, onEdit, onCopy, onRetire }) {
  if (ruleSet.systemDefault) {
    return (
      <Button variant="outline" size="sm" aria-label={`Copiar ${ruleSet.name}`} className="min-h-11 md:min-h-7" onClick={() => onCopy(ruleSet)}>
        Copiar
      </Button>
    );
  }
  const primaryLabel = ruleSet.status === 'RETIRED' ? 'Ver' : 'Editar';
  return (
    <div className="flex items-center justify-end gap-2">
      <Button variant="outline" size="sm" aria-label={`${primaryLabel} ${ruleSet.name}`} className="min-h-11 md:min-h-7" onClick={() => onEdit(ruleSet)}>
        {primaryLabel}
      </Button>
      <DropdownMenu modal={false}>
        <DropdownMenuTrigger asChild>
          <Button variant="outline" size="icon" aria-label={`Más acciones para ${ruleSet.name}`} className="size-11 md:size-7">
            <MoreHorizontal aria-hidden="true" />
          </Button>
        </DropdownMenuTrigger>
        <DropdownMenuContent align="end">
          <DropdownMenuItem onSelect={() => onCopy(ruleSet)}>Copiar</DropdownMenuItem>
          {canRetire(ruleSet) && (
            <DropdownMenuItem variant="destructive" onSelect={() => onRetire(ruleSet)}>
              Dar de baja…
            </DropdownMenuItem>
          )}
        </DropdownMenuContent>
      </DropdownMenu>
    </div>
  );
}
