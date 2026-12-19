import { useState } from 'react';
import { MoreHorizontal } from 'lucide-react';
import { toast } from '@/components/ui/toast-store';
import { Button } from '@/components/ui/button';
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuSeparator, DropdownMenuTrigger } from '@/components/ui/dropdown-menu';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { describeError } from '@/api/describeError';
import { NewsPreviewDialog } from '@/features/news/components/NewsPreviewDialog';
import { useDeleteNewsItem } from '@/features/news/hooks/useNewsItems';
import { deleteImpactOf, slideItemOf } from '@/features/news/lib/newsItems';

export function NewsItemActionsMenu({ item, onEdit }) {
  const [previewing, setPreviewing] = useState(false);
  const [deleting, setDeleting] = useState(false);
  const remove = useDeleteNewsItem();

  async function confirmDelete() {
    try {
      await remove.mutateAsync(item.id);
      toast.success('Novedad eliminada.');
      setDeleting(false);
    } catch (error) {
      toast.error(describeError(error).message);
      setDeleting(false);
    }
  }

  return (
    <>
      <DropdownMenu>
        <DropdownMenuTrigger asChild>
          <Button type="button" variant="ghost" size="icon" className="max-md:size-11" aria-label={`Acciones de ${item.title}`}>
            <MoreHorizontal aria-hidden="true" />
          </Button>
        </DropdownMenuTrigger>
        <DropdownMenuContent align="end" className="w-48 bg-dialog-bg">
          <DropdownMenuItem onSelect={() => onEdit(item)}>Editar</DropdownMenuItem>
          <DropdownMenuItem onSelect={() => setPreviewing(true)}>Vista previa</DropdownMenuItem>
          <DropdownMenuSeparator />
          <DropdownMenuItem variant="destructive" onSelect={() => setDeleting(true)}>
            Eliminar
          </DropdownMenuItem>
        </DropdownMenuContent>
      </DropdownMenu>
      <NewsPreviewDialog item={slideItemOf(item)} open={previewing} onOpenChange={setPreviewing} />
      <ConfirmActionDialog
        open={deleting}
        onOpenChange={setDeleting}
        title="Eliminar novedad"
        description={deleteImpactOf(item)}
        confirmLabel="Eliminar novedad"
        pending={remove.isPending}
        onConfirm={confirmDelete}
      />
    </>
  );
}
