import { ArrowRight } from 'lucide-react';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { StatusPill } from '@/components/StatusPill';

function ChangesList({ changes }) {
  if (changes.length === 0) {
    return <p className="text-size-13 text-ink-faint">Sin cambios respecto de la versión vigente.</p>;
  }
  return (
    <ul className="flex list-disc flex-col gap-1 ps-5 text-size-13 text-ink-soft">
      {changes.map((change) => (
        <li key={change}>{change}</li>
      ))}
    </ul>
  );
}

export function SyllabusPublishDialog({ open, currentNumber, draftNumber, description, changes, pending, onOpenChange, onConfirm }) {
  return (
    <ConfirmActionDialog
      open={open}
      onOpenChange={onOpenChange}
      title={`¿Publicar la versión ${draftNumber}?`}
      description={description}
      confirmLabel={`Publicar versión ${draftNumber}`}
      confirmVariant="primary"
      cancelLabel="Seguir editando"
      pending={pending}
      onConfirm={onConfirm}
    >
      <div className="flex flex-wrap items-center gap-2">
        <StatusPill tone="neutral">{currentNumber ? `Vigente hoy: v${currentNumber}` : 'Vigente hoy: ninguna'}</StatusPill>
        <ArrowRight aria-hidden="true" className="size-4 text-ink-faint" />
        <StatusPill tone="success">{`Nueva: v${draftNumber}`}</StatusPill>
      </div>
      <div className="flex flex-col gap-1.5">
        <b className="text-size-13 font-bold text-ink">Qué cambia</b>
        <ChangesList changes={changes} />
      </div>
    </ConfirmActionDialog>
  );
}
