import { useState } from 'react';
import { FieldError } from '@/components/FieldError';
import { History, Eye, Construction, FileText } from 'lucide-react';
import { describeError } from '@/api/describeError';
import { ChangesBar } from '@/components/ChangesBar';
import { ReadOnlyNotice } from '@/components/ReadOnlyNotice';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { EmptyState } from '@/components/EmptyState';
import { Card } from '@/components/Card';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { useMediaQuery } from '@/hooks/useMediaQuery';
import { useReturnFocus } from '@/features/graduation/certificates/hooks/useReturnFocus';
import { TemplateHistorySheet } from '@/features/graduation/certificates/components/TemplateHistorySheet';
import { TemplateLogoField } from '@/features/graduation/certificates/components/TemplateLogoField';
import { TemplatePreviewDialog, TemplatePreviewPanel } from '@/features/graduation/certificates/components/TemplatePreview';
import { TemplateReviewDialog } from '@/features/graduation/certificates/components/TemplateReviewDialog';
import { TemplateSignatories } from '@/features/graduation/certificates/components/TemplateSignatories';
import { TemplateTextFields } from '@/features/graduation/certificates/components/TemplateTextFields';
import {
  useCertificateTemplate,
  useDiscardTemplateDraft,
  usePublishTemplate,
  useSaveTemplateDraft,
  useTemplateSignatories,
} from '@/features/graduation/certificates/hooks/useCertificateTemplate';
import {
  baselineOf,
  canPublish,
  comparisonOf,
  contentFromForm,
  isSameForm,
  publishBlockerOf,
  statusOf,
  tabOf,
  validateForm,
} from '@/features/graduation/certificates/lib/certificateTemplate';

const WIDE_QUERY = '(min-width: 1280px)';
const CHANGES_BAR_INFO = 'Guardar el borrador no cambia lo que usan las emisiones. Al publicar, las emisiones nuevas usan la versión nueva.';

function PanelSkeleton() {
  return (
    <div className="flex flex-col gap-4" role="status" aria-label="Cargando">
      <Skeleton className="h-14" />
      <Skeleton className="h-56" />
      <Skeleton className="h-40" />
    </div>
  );
}

function PanelLoadError({ error, onRetry }) {
  if (error?.status === 422) {
    return (
      <Card className="flex flex-1 flex-col p-12" role="alert">
        <EmptyState
          icon={Construction}
          title="Esta plantilla todavía no está disponible"
          description={describeError(error).message}
          action={<Button onClick={onRetry}>Reintentar</Button>}
        />
      </Card>
    );
  }
  return <LoadErrorState error={error} onRetry={onRetry} resource="la plantilla" />;
}

function defaultHintOf({ template }) {
  if (template.draft) return 'Todavía no se usa: falta publicar.';
  if (template.published) return 'Las emisiones nuevas usan la versión publicada.';
  return 'Completá los datos y guardá el borrador para empezar.';
}

function discardEditsDescriptionOf({ draftVersion }) {
  const base = 'Se pierden las ediciones de esta pantalla.';
  if (draftVersion == null) return base;
  return `${base} El borrador guardado (v${draftVersion}) se conserva.`;
}

function deleteDraftDescriptionOf({ template, dirty, draftVersion }) {
  const fallback = template.published ? `La plantilla vuelve a la versión publicada v${template.published.versionNumber}` : 'La plantilla queda sin configurar';
  const unsaved = dirty ? ' Tus cambios sin guardar también se descartan.' : '';
  return `Se elimina el borrador v${draftVersion}. ${fallback}.${unsaved}`;
}

export function TemplatePanel({ templateKey, readOnly, edit, onEdit, onSettled }) {
  const tab = tabOf(templateKey);
  const template = useCertificateTemplate(templateKey);
  const signatories = useTemplateSignatories(templateKey);
  const save = useSaveTemplateDraft(templateKey);
  const discard = useDiscardTemplateDraft(templateKey);
  const publish = usePublishTemplate(templateKey);
  const wide = useMediaQuery(WIDE_QUERY);
  const [previewOpen, setPreviewOpen] = useState(false);
  const [historyOpen, setHistoryOpen] = useState(false);
  const [reviewOpen, setReviewOpen] = useState(false);
  const [confirmDiscardEdits, setConfirmDiscardEdits] = useState(false);
  const [confirmDeleteDraft, setConfirmDeleteDraft] = useState(false);
  const [actionError, setActionError] = useState(null);
  const [notice, setNotice] = useState(null);
  const [basedOnVersionNumber, setBasedOnVersionNumber] = useState(null);
  const historyFocus = useReturnFocus();
  const previewFocus = useReturnFocus();

  if (template.isPending) return <PanelSkeleton />;
  if (template.isError) return <PanelLoadError error={template.error} onRetry={template.refetch} />;

  const data = template.data;
  const baseline = baselineOf(data);
  const form = edit ?? baseline;
  const dirty = !isSameForm(form, baseline);
  const errors = validateForm(form, templateKey, data.allowedMarkers);
  const hasErrors = Object.keys(errors).length > 0;
  const status = statusOf({ template: data, dirty });
  const neverConfigured = !data.published && !data.draft;
  const showRequired = dirty || !neverConfigured;
  const blocker = publishBlockerOf({ template: data, dirty, form, signatories: signatories.data, templateKey, allowedMarkers: data.allowedMarkers });
  const publishable = canPublish({ template: data, dirty, form, signatories: signatories.data, templateKey, allowedMarkers: data.allowedMarkers });
  const draftVersion = data.draft?.versionNumber ?? null;
  const comparison = comparisonOf({ template: data, form, dirty, signatories: signatories.data, templateKey });
  const changedCount = comparison.rows.filter((row) => !row.unchanged).length;
  const savedDraftLabel = draftVersion == null ? undefined : `Hay un borrador guardado (v${draftVersion})`;

  function change(next) {
    setNotice(null);
    setActionError(null);
    onEdit(isSameForm(next, baseline) ? null : next);
  }

  async function saveDraft() {
    setActionError(null);
    try {
      await save.mutateAsync({ content: contentFromForm(form), basedOnVersionNumber });
      setBasedOnVersionNumber(null);
      onSettled();
      setNotice('Borrador guardado.');
    } catch (error) {
      setActionError(describeError(error).message);
    }
  }

  async function deleteDraft() {
    setActionError(null);
    try {
      await discard.mutateAsync();
      setBasedOnVersionNumber(null);
      onSettled();
      setReviewOpen(false);
      setNotice('Borrador eliminado.');
    } catch (error) {
      setActionError(describeError(error).message);
    } finally {
      setConfirmDeleteDraft(false);
    }
  }

  async function publishDraft() {
    setActionError(null);
    try {
      await publish.mutateAsync();
      onSettled();
      setReviewOpen(false);
      setNotice(`Versión ${draftVersion} publicada.`);
    } catch (error) {
      setActionError(describeError(error).message);
    }
  }

  function discardEdits() {
    setConfirmDiscardEdits(false);
    setActionError(null);
    setNotice(null);
    onEdit(null);
  }

  function useVersionAsBase(baseForm, number) {
    setActionError(null);
    onEdit(isSameForm(baseForm, baseline) ? null : baseForm);
    setBasedOnVersionNumber(number);
    setNotice(`Cargamos la v${number} como borrador. Guardalo para conservarlo.`);
  }

  const previewProps = { templateKey, template: data, canSeeDraft: !readOnly, dirty };

  return (
    <div className="flex flex-col gap-4 xl:grid xl:grid-cols-[minmax(0,1fr)_400px] xl:items-start">
      <div className="flex min-w-0 flex-col gap-4">
        {readOnly && (
          <ReadOnlyNotice>Esta plantilla la edita el ADMIN. Podés ver cómo está configurada, pero no modificarla.</ReadOnlyNotice>
        )}

        <div className="flex flex-wrap items-center justify-end gap-2">
          <Button type="button" variant="outline" className="min-h-11 md:min-h-8" onClick={(event) => {
              historyFocus.remember(event);
              setHistoryOpen(true);
            }}>
            <History aria-hidden="true" className="size-4" />
            Historial
          </Button>
          {!wide && (
            <Button type="button" variant="outline" className="min-h-11 md:min-h-8" onClick={(event) => {
                previewFocus.remember(event);
                setPreviewOpen(true);
              }}>
              <Eye aria-hidden="true" className="size-4" />
              Vista previa
            </Button>
          )}
        </div>

        {notice && (
          <Notice tone="success" role="status">
            {notice}
          </Notice>
        )}

        {actionError && !reviewOpen && (
          <FieldError className="text-size-14 font-medium">
            {actionError}
          </FieldError>
        )}

        {neverConfigured && !dirty && (
          <Card className="p-4">
            <EmptyState
              icon={FileText}
              title="Todavía no hay plantilla"
              description={
                readOnly
                  ? 'El ADMIN todavía no configuró este documento.'
                  : `Completá textos, logo y firmantes de «${tab.documentName}», guardá el borrador y publicá.`
              }
            />
          </Card>
        )}

        <Card className="flex flex-col gap-4 p-4 md:p-5">
          <h2 className="font-heading text-size-15 font-semibold text-ink">Contenido</h2>
          <TemplateLogoField
            templateKey={templateKey}
            logoImageId={form.logoImageId}
            readOnly={readOnly}
            onChange={(logoImageId) => change({ ...form, logoImageId })}
          />
          <TemplateTextFields templateKey={templateKey} allowedMarkers={data.allowedMarkers} form={form} readOnly={readOnly} showRequired={showRequired} onChange={change} />
          <TemplateSignatories
            documentName={tab.documentName}
            form={form}
            readOnly={readOnly}
            signatories={signatories}
            errors={errors}
            showRequired={showRequired}
            onChange={change}
          />
        </Card>

        <div className="flex flex-col gap-3">
          <div>
            <StatusPill tone={status.tone}>{status.label}</StatusPill>
          </div>
          {readOnly ? (
            <ChangesBar readOnly changeCount={0} aria-label="Cambios de la plantilla" info={defaultHintOf({ template: data })} />
          ) : (
            <ChangesBar
              changeCount={changedCount}
              savedDraftLabel={savedDraftLabel}
              aria-label="Cambios de la plantilla"
              info={CHANGES_BAR_INFO}
              onDiscard={() => setConfirmDiscardEdits(true)}
              onReview={() => setReviewOpen(true)}
            />
          )}
        </div>
      </div>

      {wide && (
        <aside aria-label="Vista previa">
          <TemplatePreviewPanel {...previewProps} />
        </aside>
      )}

      {!wide && <TemplatePreviewDialog open={previewOpen} onOpenChange={setPreviewOpen} onCloseAutoFocus={previewFocus.onCloseAutoFocus} {...previewProps} />}
      <TemplateHistorySheet
        open={historyOpen}
        onOpenChange={setHistoryOpen}
        templateKey={templateKey}
        template={data}
        canUseAsBase={!readOnly}
        onUseAsBase={useVersionAsBase}
        onCloseAutoFocus={historyFocus.onCloseAutoFocus}
      />
      {!readOnly && (
        <TemplateReviewDialog
          open={reviewOpen}
          onOpenChange={setReviewOpen}
          documentName={tab.documentName}
          comparison={comparison}
          draftVersion={draftVersion}
          hasDraft={draftVersion != null}
          canSave={dirty && !hasErrors}
          saving={save.isPending}
          onSave={saveDraft}
          canPublish={publishable}
          publishBlocker={blocker}
          publishing={publish.isPending}
          onPublish={publishDraft}
          onDeleteDraft={() => setConfirmDeleteDraft(true)}
          error={actionError}
        />
      )}
      <ConfirmActionDialog
        open={confirmDiscardEdits}
        onOpenChange={setConfirmDiscardEdits}
        title="Descartar los cambios sin guardar"
        description={discardEditsDescriptionOf({ draftVersion })}
        confirmLabel="Descartar cambios"
        onConfirm={discardEdits}
      />
      <ConfirmActionDialog
        open={confirmDeleteDraft}
        onOpenChange={setConfirmDeleteDraft}
        title={`Eliminar el borrador v${draftVersion}`}
        description={deleteDraftDescriptionOf({ template: data, dirty, draftVersion })}
        confirmLabel="Eliminar borrador guardado"
        pending={discard.isPending}
        onConfirm={deleteDraft}
      />
    </div>
  );
}
