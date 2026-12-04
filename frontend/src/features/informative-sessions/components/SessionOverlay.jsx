import { X } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogDescription, DialogTitle } from '@/components/ui/dialog';
import { Sheet, SheetContent, SheetDescription, SheetTitle } from '@/components/ui/sheet';
import { useMediaQuery } from '@/hooks/useMediaQuery';

function CloseButton({ disabled, onClick }) {
  return (
    <Button type="button" variant="ghost" size="icon" className="absolute top-2 right-2" disabled={disabled} onClick={onClick}>
      <X aria-hidden="true" />
      <span className="sr-only">Cerrar ventana</span>
    </Button>
  );
}

export function SessionOverlay({ title, description, pending = false, onRequestClose, children }) {
  const compact = useMediaQuery('(max-width: 767px)');
  const close = () => !pending && onRequestClose();

  if (compact) {
    return (
      <Sheet open onOpenChange={(next) => !next && close()}>
        <SheetContent side="bottom" showCloseButton={false} className="max-h-[92dvh] overflow-y-auto px-4 pb-6">
          <div className="flex flex-col gap-1 pr-12 pt-1">
            <SheetTitle>{title}</SheetTitle>
            <SheetDescription>{description}</SheetDescription>
          </div>
          <CloseButton disabled={pending} onClick={close} />
          {children}
        </SheetContent>
      </Sheet>
    );
  }
  return (
    <Dialog open onOpenChange={(next) => !next && close()}>
      <DialogContent showCloseButton={false} className="max-h-[calc(100dvh-2rem)] overflow-y-auto sm:max-w-xl">
        <div className="flex flex-col gap-1 pr-12">
          <DialogTitle className="font-heading text-size-20 font-bold">{title}</DialogTitle>
          <DialogDescription>{description}</DialogDescription>
        </div>
        <CloseButton disabled={pending} onClick={close} />
        {children}
      </DialogContent>
    </Dialog>
  );
}
