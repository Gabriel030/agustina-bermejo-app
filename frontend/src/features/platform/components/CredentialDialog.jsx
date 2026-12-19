import { useState } from 'react';
import { Check, Copy } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Notice } from '@/components/Notice';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';

export function CredentialDialog({ registered, onClose, title = 'Instituto registrado', warning = 'Este cuadro no se cierra hasta que la copies y no se vuelve a mostrar: si se pierde, hay que generar otra.' }) {
  const [copied, setCopied] = useState(false);
  const [copyFailed, setCopyFailed] = useState(false);

  async function copy() {
    try {
      await navigator.clipboard.writeText(registered.credential);
      setCopied(true);
      setCopyFailed(false);
    } catch {
      setCopyFailed(true);
    }
  }

  function close() {
    setCopied(false);
    setCopyFailed(false);
    onClose();
  }

  return (
    <Dialog open={Boolean(registered)} onOpenChange={() => {}}>
      <DialogContent
        showCloseButton={false}
        onEscapeKeyDown={(event) => event.preventDefault()}
        onPointerDownOutside={(event) => event.preventDefault()}
        onInteractOutside={(event) => event.preventDefault()}
      >
        <DialogHeader>
          <DialogTitle>{title}</DialogTitle>
          <DialogDescription>{registered?.institute.name}</DialogDescription>
        </DialogHeader>
        <Notice tone="warning" role="note">
          <strong>Copiá la credencial ahora.</strong> {warning}
        </Notice>
        <div className="flex flex-col gap-2 sm:flex-row">
          <p data-testid="institute-credential" className="min-w-0 flex-1 select-all break-all rounded-control border border-border px-3 py-3 text-size-14 text-ink">
            {registered?.credential}
          </p>
          <Button type="button" variant="outline" className="min-h-11" onClick={copy} aria-live="polite">
            {copied ? <Check aria-hidden="true" /> : <Copy aria-hidden="true" />}
            {copied ? 'Copiada' : 'Copiar'}
          </Button>
        </div>
        {copyFailed && (
          <Notice tone="danger" role="alert">
            No pudimos copiarla automáticamente. Seleccioná el texto y copialo a mano, y después tocá «Ya la copié».
          </Notice>
        )}
        <p className="text-size-13 text-ink-soft">
          Pegala en la variable <strong>PLATFORM_PANEL_CREDENTIAL</strong> de la instalación del instituto.
        </p>
        <DialogFooter>
          <Button type="button" className="min-h-11" disabled={!copied && !copyFailed} onClick={close}>
            Ya la copié
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
