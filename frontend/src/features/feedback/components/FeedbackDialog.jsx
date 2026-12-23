import { useState } from 'react';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { Dialog, DialogContent, DialogTitle } from '@/components/ui/dialog';
import { Sheet, SheetContent, SheetTitle } from '@/components/ui/sheet';
import { useActiveRole } from '@/hooks/useActiveRole';
import { useMediaQuery } from '@/hooks/useMediaQuery';
import { useCurrentScreen } from '../hooks/useCurrentScreen';
import { useFeedbackForm } from '../hooks/useFeedbackForm';
import { FeedbackForm } from './FeedbackForm';

const MOBILE_QUERY = '(max-width: 767px)';

function returnFocusOnClose(returnFocusTo) {
  return (event) => {
    event.preventDefault();
    returnFocusTo.current?.focus();
  };
}

function FeedbackOverlay({ mobile, open, onOpenChange, returnFocusTo, children }) {
  const onCloseAutoFocus = returnFocusOnClose(returnFocusTo);
  if (mobile) {
    return (
      <Sheet open={open} onOpenChange={onOpenChange}>
        <SheetContent side="bottom" aria-describedby={undefined} onCloseAutoFocus={onCloseAutoFocus} className="max-h-[92dvh] gap-0 rounded-t-dialog p-0">
          <SheetTitle className="px-5 pt-5 pb-2 pr-14 font-heading text-size-16 font-bold">Enviar feedback</SheetTitle>
          {children}
        </SheetContent>
      </Sheet>
    );
  }
  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent aria-describedby={undefined} onCloseAutoFocus={onCloseAutoFocus} className="max-h-[92dvh] gap-0 p-0 sm:max-w-[540px]">
        <DialogTitle className="px-5 pt-5 pb-2 pr-14 font-heading text-size-16 font-bold">Enviar feedback</DialogTitle>
        {children}
      </DialogContent>
    </Dialog>
  );
}

export function FeedbackDialog({ open, onOpenChange, config, returnFocusTo }) {
  const mobile = useMediaQuery(MOBILE_QUERY);
  const screen = useCurrentScreen();
  const { activeRole } = useActiveRole();
  const [discardOpen, setDiscardOpen] = useState(false);
  const form = useFeedbackForm({ config, screen, activeRole, onSent: () => onOpenChange(false) });

  function closeForm() {
    form.reset();
    onOpenChange(false);
  }

  function handleOpenChange(nextOpen) {
    if (nextOpen) {
      onOpenChange(true);
      return;
    }
    if (form.isDirty) {
      setDiscardOpen(true);
      return;
    }
    closeForm();
  }

  function discardAndClose() {
    setDiscardOpen(false);
    closeForm();
  }

  return (
    <>
      <FeedbackOverlay mobile={mobile} open={open} onOpenChange={handleOpenChange} returnFocusTo={returnFocusTo}>
        <FeedbackForm form={form} config={config} screen={screen} onCancel={() => handleOpenChange(false)} />
      </FeedbackOverlay>
      <ConfirmActionDialog
        open={discardOpen}
        onOpenChange={setDiscardOpen}
        title="¿Descartar el feedback?"
        description="Se pierde lo que escribiste."
        confirmLabel="Descartar"
        cancelLabel="Seguir escribiendo"
        onConfirm={discardAndClose}
      />
    </>
  );
}
