import { useState } from 'react';
import { Trash2 } from 'lucide-react';
import { toast } from '@/components/ui/toast-store';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Textarea } from '@/components/ui/textarea';
import { Sheet, SheetContent, SheetDescription, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { HeroSlider } from '@/components/HeroSlider';
import { ChoiceChip } from '@/components/ChoiceChip';
import { Notice } from '@/components/Notice';
import { FormField } from '@/features/academic-structure/components/FormField';
import { describeError } from '@/api/describeError';
import { NewsSlide } from '@/features/news/components/NewsCarousel';
import { useCreateNewsItem, useDeleteNewsItem, usePublishNewsItem, useUpdateNewsItem } from '@/features/news/hooks/useNewsItems';
import {
  AUDIENCE_OPTIONS,
  BODY_MAX_LENGTH,
  LINK_MAX_LENGTH,
  TITLE_MAX_LENGTH,
  draftOf,
  emptyDraft,
  deleteImpactOf,
  isDraftChanged,
  previewItemOf,
  saveBodyOf,
  savedErrorOf,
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
  const publish = usePublishNewsItem();
  const [saveError, setSaveError] = useState(null);
  const [publishing, setPublishing] = useState(false);
  const errors = submitted ? validateDraft(draft, { publishing }) : {};
  const fieldId = `news-item-${item?.id ?? 'new'}`;
  const saving = create.isPending || update.isPending || publish.isPending;
  const canPublish = item?.status !== 'PUBLISHED';

  function patch(change) {
    setDraft((current) => ({ ...current, ...change }));
  }

  async function save(andPublish = false) {
    setSubmitted(true);
    setPublishing(andPublish);
    setSaveError(null);
    if (Object.keys(validateDraft(draft, { publishing: andPublish })).length > 0) return;
    let saved;
    try {
      saved = isNew ? await create.mutateAsync(saveBodyOf(draft)) : await update.mutateAsync({ id: item.id, body: saveBodyOf(draft) });
    } catch (error) {
      setSaveError(savedErrorOf(error, describeError));
      return;
    }
    if (!andPublish) {
      toast.success(isNew ? 'Novedad guardada como borrador.' : 'Cambios guardados.');
      onClose();
      return;
    }
    try {
      await publish.mutateAsync(saved?.id ?? item.id);
      toast.success('Novedad publicada.');
      onClose();
    } catch (error) {
      toast.error(`Se guardó como borrador, pero no se pudo publicar. ${describeError(error).message}`);
      onClose();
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
      {saveError && (
        <Notice tone="danger" role="alert" title="No se pudo guardar. Tu texto sigue acá.">
          {saveError.message}
          {saveError.details.length > 0 && (
            <ul className="mt-1 list-disc pl-5">
              {saveError.details.map((detail) => (
                <li key={detail}>{detail}</li>
              ))}
            </ul>
          )}
        </Notice>
      )}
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

      <div className="grid gap-4 sm:grid-cols-2">
        <FormField id={`${fieldId}-from`} label="Visible desde" plainLabel optional error={errors.visibleFrom}>
          <Input id={`${fieldId}-from`} type="date" value={draft.visibleFrom} onChange={(event) => patch({ visibleFrom: event.target.value })} />
        </FormField>
        <FormField id={`${fieldId}-until`} label="Visible hasta" plainLabel optional error={errors.visibleUntil} hint="Se muestra todo ese día.">
          <Input
            id={`${fieldId}-until`}
            type="date"
            value={draft.visibleUntil}
            aria-invalid={errors.visibleUntil ? 'true' : undefined}
            aria-describedby={errors.visibleUntil ? `${fieldId}-until-error` : undefined}
            onChange={(event) => patch({ visibleUntil: event.target.value })}
          />
        </FormField>
      </div>
      <div role="group" aria-labelledby={`${fieldId}-audience`} className="flex flex-col gap-2">
        <span id={`${fieldId}-audience`} className="text-size-13 font-bold text-ink">
          Quién la ve
        </span>
        <div className="flex flex-wrap gap-2">
          {AUDIENCE_OPTIONS.map(({ value, label }) => (
            <ChoiceChip
              key={value}
              selected={draft.audience.includes(value)}
              className="max-md:min-h-11"
              onClick={() =>
                patch({ audience: draft.audience.includes(value) ? draft.audience.filter((role) => role !== value) : [...draft.audience, value] })
              }
            >
              {label}
            </ChoiceChip>
          ))}
        </div>
        {errors.audience && (
          <p role="alert" className="m-0 text-size-13 font-medium text-danger">
            {errors.audience}
          </p>
        )}
      </div>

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
          <Button type="button" variant={canPublish ? 'outline' : 'primary'} loading={saving} disabled={!isDraftChanged(draft, item)} onClick={() => save(false)}>
            {isNew ? 'Guardar borrador' : 'Guardar cambios'}
          </Button>
          {canPublish && (
            <Button type="button" variant="primary" disabled={saving} onClick={() => save(true)}>
              Guardar y publicar
            </Button>
          )}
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
          description={deleteImpactOf(item)}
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
