import { useState } from 'react';
import { Info } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Notice } from '@/components/Notice';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';

function ChangeList({ changes }) {
  return (
    <ul className="m-0 flex list-disc flex-col gap-1 pl-5 text-size-13 text-ink">
      {changes.map((change) => (
        <li key={change.label}>
          <b>{change.label}:</b> {change.detail}
        </li>
      ))}
    </ul>
  );
}

export function PendingChangesBar({ draft }) {
  const [reviewing, setReviewing] = useState(false);
  const [discarding, setDiscarding] = useState(false);
  const { changes, applying, applyError } = draft;
  const dirty = changes.length > 0;

  async function confirmApply() {
    await draft.apply();
    setReviewing(false);
  }

  function confirmDiscard() {
    draft.discard();
    setDiscarding(false);
  }

  return (
    <section aria-label="Cambios por aplicar" className="sticky bottom-0 z-10 flex flex-col gap-3 rounded-card border border-border bg-surface p-3">
      {applyError && <Notice tone="danger" role="alert">{applyError}</Notice>}
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex flex-col">
          <b className="text-size-13 text-ink">{dirty ? 'Cambios por aplicar' : 'Sin cambios por aplicar'}</b>
          <span className="text-size-12 text-ink-soft">
            {dirty ? `${changes.length} ${changes.length === 1 ? 'cambio' : 'cambios'}. Revisalos y aplicalos.` : 'Cambiá un valor para habilitar «Revisar cambios».'}
          </span>
        </div>
        <div className="flex gap-2">
          <Button type="button" variant="outline" className="min-h-11" disabled={!dirty || applying} onClick={() => setDiscarding(true)}>
            Descartar
          </Button>
          <Button type="button" className="min-h-11" disabled={!dirty} loading={applying} onClick={() => setReviewing(true)}>
            Revisar cambios
          </Button>
        </div>
      </div>
      <ConfirmActionDialog
        open={reviewing}
        onOpenChange={setReviewing}
        title="Revisar cambios"
        description="Esto es lo que se va a enviar al instituto."
        confirmLabel="Aplicar"
        confirmVariant="default"
        pending={applying}
        onConfirm={confirmApply}
      >
        <ChangeList changes={changes} />
        <Notice tone="accent" icon={Info} role="note">
          Se aplican cuando el servidor del instituto se conecte (hasta 5 min).
        </Notice>
      </ConfirmActionDialog>
      <ConfirmActionDialog
        open={discarding}
        onOpenChange={setDiscarding}
        title="¿Descartar los cambios?"
        description={`Vas a perder ${changes.length} ${changes.length === 1 ? 'cambio' : 'cambios'} sin aplicar.`}
        confirmLabel="Descartar"
        onConfirm={confirmDiscard}
      />
    </section>
  );
}
