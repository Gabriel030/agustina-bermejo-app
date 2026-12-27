import { ARIA_DISABLED_CLASSES } from '@/components/ChangesBar';
import { ChangesTable } from '@/components/ChangesTable';
import { Notice } from '@/components/Notice';
import { Stepper } from '@/components/Stepper';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Sheet, SheetContent, SheetDescription, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import { useMediaQuery } from '@/hooks/useMediaQuery';
import { cn } from '@/lib/utils';

const STEPS = [
  { key: 'changes', label: 'Cambios' },
  { key: 'confirm', label: 'Confirmar' },
];
const COMPACT_QUERY = '(max-width: 767px)';
const BUTTON_SIZE = 'min-h-11 w-full md:min-h-8 sm:w-auto';

function ReviewActions({ draftVersion, canSave, saving, onSave, canPublish, publishing, onPublish, onClose, onDeleteDraft }) {
  const publishLabel = draftVersion == null ? 'Publicar' : `Publicar v${draftVersion}`;
  return (
    <div className="flex flex-col gap-2 sm:flex-row-reverse sm:flex-wrap sm:items-center">
      <Button
        type="button"
        variant="primary"
        className={cn(BUTTON_SIZE, ARIA_DISABLED_CLASSES)}
        loading={publishing}
        aria-disabled={!canPublish || undefined}
        onClick={canPublish ? onPublish : undefined}
      >
        {publishLabel}
      </Button>
      <Button type="button" variant="outline" className={BUTTON_SIZE} disabled={!canSave} loading={saving} onClick={onSave}>
        Guardar borrador
      </Button>
      <Button type="button" variant="outline" className={BUTTON_SIZE} onClick={onClose}>
        Seguir editando
      </Button>
      {onDeleteDraft && (
        <Button type="button" variant="destructive" className={cn(BUTTON_SIZE, 'sm:mr-auto')} onClick={onDeleteDraft}>
          Eliminar borrador guardado
        </Button>
      )}
    </div>
  );
}

function ReviewBody({ comparison, publishBlocker, error, ...actions }) {
  return (
    <div className="flex flex-col gap-4">
      <Stepper pasos={STEPS} pasoActual="confirm" pasosVisitados={['changes']} />
      <ChangesTable rows={comparison.rows} todayLabel={comparison.todayLabel} nextLabel={comparison.nextLabel} />
      {publishBlocker && (
        <Notice tone="warning" role="status">
          {publishBlocker}
        </Notice>
      )}
      {error && (
        <Notice tone="danger" role="alert">
          {error}
        </Notice>
      )}
      <ReviewActions {...actions} />
    </div>
  );
}

export function TemplateReviewDialog({
  open,
  onOpenChange,
  documentName,
  comparison,
  draftVersion,
  hasDraft,
  canSave,
  saving,
  onSave,
  canPublish,
  publishBlocker,
  publishing,
  onPublish,
  onDeleteDraft,
  error,
}) {
  const compact = useMediaQuery(COMPACT_QUERY);
  const title = `Revisar cambios de «${documentName}»`;
  const description = 'Las emisiones nuevas usan esta versión. Los documentos ya emitidos no cambian y una versión publicada no se edita.';
  const body = (
    <ReviewBody
      comparison={comparison}
      publishBlocker={publishBlocker}
      error={error}
      draftVersion={draftVersion}
      canSave={canSave}
      saving={saving}
      onSave={onSave}
      canPublish={canPublish}
      publishing={publishing}
      onPublish={onPublish}
      onClose={() => onOpenChange(false)}
      onDeleteDraft={hasDraft ? onDeleteDraft : null}
    />
  );

  if (compact) {
    return (
      <Sheet open={open} onOpenChange={onOpenChange}>
        <SheetContent side="bottom" className="max-h-[92dvh] overflow-y-auto px-4 pb-6">
          <SheetHeader>
            <SheetTitle>{title}</SheetTitle>
            <SheetDescription>{description}</SheetDescription>
          </SheetHeader>
          {body}
        </SheetContent>
      </Sheet>
    );
  }

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto sm:max-w-xl">
        <DialogHeader>
          <DialogTitle>{title}</DialogTitle>
          <DialogDescription>{description}</DialogDescription>
        </DialogHeader>
        {body}
      </DialogContent>
    </Dialog>
  );
}
