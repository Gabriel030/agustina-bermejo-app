import { MoreHorizontal, Undo2 } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuTrigger } from '@/components/ui/dropdown-menu';

export function AllocationActionsMenu({ allocation, onUndo }) {
  return (
    <DropdownMenu>
      <DropdownMenuTrigger asChild>
        <Button type="button" variant="ghost" size="icon" aria-label={`Acciones de la imputación #${allocation.allocationId}`}>
          <MoreHorizontal aria-hidden="true" />
        </Button>
      </DropdownMenuTrigger>
      <DropdownMenuContent align="end" className="w-56 bg-dialog-bg">
        <DropdownMenuItem variant="destructive" onSelect={() => onUndo(allocation)}>
          <Undo2 aria-hidden="true" />
          Deshacer imputación
        </DropdownMenuItem>
      </DropdownMenuContent>
    </DropdownMenu>
  );
}
