import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Sheet, SheetContent, SheetDescription, SheetFooter, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import { useMediaQuery } from '@/hooks/useMediaQuery';

export function PlanVersionDialogShell({ title, description, busy = false, onClose, footer, children }) {
  const compact = useMediaQuery('(max-width: 767px)');
  const handleOpenChange = (open) => {
    if (!open && !busy) onClose();
  };

  if (compact) {
    return (
      <Sheet open onOpenChange={handleOpenChange}>
        <SheetContent side="bottom" className="max-h-[88dvh] gap-3 rounded-t-control p-4">
          <SheetHeader className="p-0">
            <SheetTitle>{title}</SheetTitle>
            <SheetDescription>{description}</SheetDescription>
          </SheetHeader>
          <div className="flex min-h-0 flex-col gap-4 overflow-y-auto">{children}</div>
          <SheetFooter className="flex-row justify-end gap-2 p-0 [&>button]:flex-1">{footer}</SheetFooter>
        </SheetContent>
      </Sheet>
    );
  }

  return (
    <Dialog open onOpenChange={handleOpenChange}>
      <DialogContent className="flex max-h-[calc(100dvh-2rem)] flex-col sm:max-w-170">
        <DialogHeader>
          <DialogTitle>{title}</DialogTitle>
          <DialogDescription>{description}</DialogDescription>
        </DialogHeader>
        <div className="flex min-h-0 flex-col gap-4 overflow-y-auto">{children}</div>
        <DialogFooter>{footer}</DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
