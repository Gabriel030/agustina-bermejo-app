import { useState } from 'react';
import { Trash2 } from 'lucide-react';
import { toast } from '@/components/ui/toast-store';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Textarea } from '@/components/ui/textarea';
import { Sheet, SheetContent, SheetDescription, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { HeroSlider } from '@/components/HeroSlider';
import { FormField } from '@/features/academic-structure/components/FormField';
import { describeError } from '@/api/describeError';
import { NewsSlide } from '@/features/news/components/NewsCarousel';
import { useCreateNewsItem, useDeleteNewsItem, useUpdateNewsItem } from '@/features/news/hooks/useNewsItems';
import {
  BODY_MAX_LENGTH,
  LINK_MAX_LENGTH,
  TITLE_MAX_LENGTH,
  draftOf,
  emptyDraft,
  isDraftChanged,
  previewItemOf,
  saveBodyOf,
  validateDraft,
} from '@/features/news/lib/newsItems';

function Counter({ value, max }) {
  return (
    <span className="self-end text-size-12 tabular-nums text-ink-faint" aria-hidden="true">
      {value.length} / {max}
    </span>
  );
}

function NewsItemForm({ item, onClose }) {
  const isNew = item == null;
  const [draft, setDraft] = useState(() => (isNew ? emptyDraft() : draftOf(item)));
  const [submitted, setSubmitted] = useState(false);
  const [deleting, setDeleting] = useState(false);
  const create = useCreateNewsItem();
  const update = useUpdateNewsItem();
  const remove = useDeleteNewsItem();
  const errors = submitted ? validateDraft(draft) : {};
  const fieldId = `news-item-${item?.id ?? 'new'}`;
  const saving = create.isPending || update.isPending;

  function patch(change) {
    setDraft((current) => ({ ...current, ...change }));
  }

  async function save() {
    setSubmitted(true);
    if (Object.keys(validateDraft(draft)).length > 0) return;
    try {
      if (isNew) {
        await create.mutateAsync(saveBodyOf(draft));
        toast.success('Novedad guardada como borrador.');
      } else {
        await update.mutateAsync({ id: item.id, body: saveBodyOf(draft) });
        toast.success('Cambios guardados.');
      }
      onClose();
    } catch (error) {
      toast.error(describeError(error).message);
    }
  }

  async function confirmDelete() {
    try {
      await remove.mutateAsync(item.id);
      toast.success('Novedad eliminada.');
      onClose();
    } catch (error) {
      toast.error(describeError(error).message);
      setDeleting(false);
    }
  }

  return (
    <div className="flex flex-col gap-5 px-1 pb-2 pt-3">
      <FormField id={`${fieldId}-title`} label="Título" plainLabel error={errors.title}>
        <Input
          id={`${fieldId}-title`}
          value={draft.title}
          maxLength={TITLE_MAX_LENGTH}
          aria-invalid={errors.title ? 'true' : undefined}
          aria-describedby={errors.title ? `${fieldId}-title-error` : undefined}
          placeholder="Ej.: Muestra anual de producciones"
          onChange={(event) => patch({ title: event.target.value })}
        />
        <Counter value={draft.title} max={TITLE_MAX_LENGTH} />
      </FormField>
      <FormField id={`${fieldId}-body`} label="Texto" plainLabel error={errors.body}>
        <Textarea
          id={`${fieldId}-body`}
          value={draft.body}
          maxLength={BODY_MAX_LENGTH}
          rows={4}
          aria-invalid={errors.body ? 'true' : undefined}
          aria-describedby={errors.body ? `${fieldId}-body-error` : undefined}
          placeholder="Ej.: Viernes 18 a las 19:00 en el auditorio. Entrada libre."
          onChange={(event) => patch({ body: event.target.value })}
        />
        <Counter value={draft.body} max={BODY_MAX_LENGTH} />
      </FormField>
      <FormField
        id={`${fieldId}-link`}
        label="Enlace"
        plainLabel
        optional
        error={errors.linkUrl}
        hint="Una dirección https:// o una ruta interna. El alumnado la abre desde «Ver más»."
      >
        <Input
          id={`${fieldId}-link`}
          value={draft.linkUrl}
          maxLength={LINK_MAX_LENGTH}
          inputMode="url"
          aria-invalid={errors.linkUrl ? 'true' : undefined}
          aria-describedby={errors.linkUrl ? `${fieldId}-link-error` : undefined}
          placeholder="https://… o /alumno/calendario"
          onChange={(event) => patch({ linkUrl: event.target.value })}
        />
      </FormField>

      <section aria-labelledby={`${fieldId}-preview`} className="flex flex-col gap-2">
        <h3 id={`${fieldId}-preview`} className="text-size-13 font-bold text-ink">
          Vista previa
        </h3>
        <div inert>
          <HeroSlider label="Vista previa de la novedad" slides={[{ key: 'preview', tone: 'accent', content: <NewsSlide item={previewItemOf(draft)} /> }]} />
        </div>
      </section>

      <div className="flex flex-wrap items-center justify-between gap-3 border-t border-border pt-4">
        <div className="flex flex-wrap gap-2">
          <Button type="button" variant="primary" loading={saving} disabled={!isDraftChanged(draft, item)} onClick={save}>
            {isNew ? 'Guardar borrador' : 'Guardar cambios'}
          </Button>
          <Button type="button" variant="outline" disabled={saving} onClick={onClose}>
            Cancelar
          </Button>
        </div>
        {!isNew && (
          <Button type="button" variant="outline" className="text-danger" onClick={() => setDeleting(true)}>
            <Trash2 aria-hidden="true" className="size-4" />
            Eliminar
          </Button>
        )}
      </div>

      {!isNew && (
        <ConfirmActionDialog
          open={deleting}
          onOpenChange={setDeleting}
          title="Eliminar novedad"
          description={
            item.status === 'PUBLISHED'
              ? `«${item.title}» está publicada: el alumnado deja de verla. Esta acción no se puede deshacer.`
              : `«${item.title}» se elimina para siempre. Esta acción no se puede deshacer.`
          }
          confirmLabel="Eliminar novedad"
          pending={remove.isPending}
          onConfirm={confirmDelete}
        />
      )}
    </div>
  );
}

export function NewsItemSheet({ mode, item, onClose }) {
  const open = mode !== null;
  const isNew = mode === 'create';
  return (
    <Sheet open={open} onOpenChange={(next) => !next && onClose()}>
      <SheetContent className="w-full overflow-y-auto p-4 sm:max-w-xl">
        <SheetHeader>
          <SheetTitle>{isNew ? 'Nueva novedad' : 'Editar novedad'}</SheetTitle>
          <SheetDescription>
            {isNew ? 'Se guarda como borrador; la publicás cuando quieras.' : 'Los cambios se ven en el Inicio del alumnado apenas los guardás.'}
          </SheetDescription>
        </SheetHeader>
        {open && <NewsItemForm key={isNew ? 'new' : item.id} item={isNew ? null : item} onClose={onClose} />}
      </SheetContent>
    </Sheet>
  );
}
