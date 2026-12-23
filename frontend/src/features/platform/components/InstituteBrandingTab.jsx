import { useRef, useState } from 'react';
import { ImageUp, Info, Trash2 } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/Card';
import { FieldError } from '@/components/FieldError';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { describeError } from '@/api/describeError';
import { validateBrandingFile } from '@/lib/brandingSlots';
import { useInstituteBranding, useRemoveInstituteBranding, useUploadInstituteBranding } from '@/features/platform/hooks/useInstituteBranding';
import { BRANDING_ACTION_LABEL, BRANDING_STATE, DARK_LOGO_FALLBACK, INSTITUTE_BRANDING_SLOTS, brandingFileButtonLabel, brandingRejectionText, brandingStateOf } from '@/features/platform/lib/instituteBranding';
import { formatDateTime } from '@/lib/billing';

const UPLOAD_FAILURE_MESSAGE = 'No pudimos subir el archivo. Probá de nuevo.';

function formatFileSize(bytes) {
  return bytes < 1024 * 1024 ? `${Math.max(1, Math.round(bytes / 1024))} KB` : `${(bytes / (1024 * 1024)).toFixed(1).replace('.', ',')} MB`;
}

function BrandingSlotRow({ instituteId, slot, entry }) {
  const inputRef = useRef(null);
  const [error, setError] = useState(null);
  const [chosenFile, setChosenFile] = useState(null);
  const [removing, setRemoving] = useState(false);
  const upload = useUploadInstituteBranding(instituteId);
  const remove = useRemoveInstituteBranding(instituteId);
  const status = BRANDING_STATE[entry.state];
  const busy = upload.isPending || remove.isPending;
  const errorId = `institute-branding-${slot.kind}-error`;

  function onFile(event) {
    const file = event.target.files?.[0];
    event.target.value = '';
    const problem = validateBrandingFile(slot, file);
    setError(problem);
    if (!problem) setChosenFile(file);
  }

  function onConfirmUpload() {
    upload.mutate(
      { kind: slot.kind, file: chosenFile },
      {
        onSuccess: () => setChosenFile(null),
        onError: (failure) => {
          setChosenFile(null);
          setError(failure?.status === 400 ? describeError(failure).message : UPLOAD_FAILURE_MESSAGE);
        },
      },
    );
  }

  function onConfirmRemove() {
    setError(null);
    remove.mutate(slot.kind, {
      onSuccess: () => setRemoving(false),
      onError: (failure) => {
        setRemoving(false);
        setError(describeError(failure).message);
      },
    });
  }

  return (
    <li className="flex flex-col gap-3 px-4 py-4 sm:flex-row sm:items-center">
      <div className="flex min-w-0 flex-1 flex-col gap-1">
        <span className="flex items-center gap-1.5 font-heading text-size-14 font-semibold text-ink">
          {slot.title}
        </span>
        <span className="text-size-13 text-ink-soft">{slot.subtitle}</span>
        <span className="text-size-12 text-ink-soft">{slot.spec}</span>
        {slot.note && <span className="text-size-12 text-ink-soft">{slot.note}</span>}
        {slot.removable && <span className="text-size-12 text-ink-faint">{DARK_LOGO_FALLBACK}</span>}
        <div className="mt-1 flex flex-wrap items-center gap-2">
          <StatusPill tone={status.tone} dot>{status.label}</StatusPill>
          {entry.action && entry.state !== 'NONE' && <span className="text-size-12 text-ink-soft">{BRANDING_ACTION_LABEL[entry.action]}</span>}
          {entry.state === 'PENDING' && entry.requestedAt && <span className="text-size-12 text-ink-soft">el {formatDateTime(entry.requestedAt)}</span>}
          {entry.state === 'APPLIED' && entry.resolvedAt && <span className="text-size-12 text-ink-soft">el {formatDateTime(entry.resolvedAt)}</span>}
          {entry.state === 'REJECTED' && <span className="text-size-12 font-semibold text-danger">{brandingRejectionText(entry.rejectionCode)}</span>}
        </div>
        {error && <FieldError id={errorId}>{error}</FieldError>}
      </div>
      <div className="flex gap-2">
        <input ref={inputRef} type="file" accept={slot.accept} className="sr-only" aria-label={slot.title} aria-describedby={error ? errorId : undefined} onChange={onFile} tabIndex={-1} />
        <Button type="button" variant="outline" className="min-h-11" disabled={busy} onClick={() => inputRef.current?.click()}>
          <ImageUp aria-hidden="true" />
          {brandingFileButtonLabel(entry)}
        </Button>
        {slot.removable && (
          <Button type="button" variant="ghost" className="min-h-11" disabled={busy} onClick={() => setRemoving(true)}>
            <Trash2 aria-hidden="true" />
            Quitar
          </Button>
        )}
      </div>
      <ConfirmActionDialog
        open={Boolean(chosenFile)}
        onOpenChange={(next) => !next && setChosenFile(null)}
        title={`¿Enviar ${slot.title.toLowerCase()}?`}
        description={chosenFile ? `${chosenFile.name} · ${formatFileSize(chosenFile.size)}. Se aplica en el instituto en hasta 5 min.` : ''}
        confirmLabel="Enviar"
        confirmVariant="default"
        pending={upload.isPending}
        onConfirm={onConfirmUpload}
      />
      <ConfirmActionDialog
        open={removing}
        onOpenChange={setRemoving}
        title="¿Quitar el logo oscuro?"
        description="Se aplica en el instituto en hasta 5 min. Después el instituto usa el logo principal."
        confirmLabel="Quitar"
        pending={remove.isPending}
        onConfirm={onConfirmRemove}
      />
    </li>
  );
}

export function InstituteBrandingTab({ institute }) {
  const query = useInstituteBranding(institute.id);

  if (query.isLoading) return <Skeleton className="h-40 w-full" aria-label="Cargando logos" />;
  if (query.isError) return <LoadErrorState error={query.error} onRetry={query.refetch} resource="los logos" description="Revisá tu conexión e intentá de nuevo." />;

  const { kinds } = query.data;
  const anyPending = kinds.some((entry) => entry.state === 'PENDING');

  return (
    <div className="flex flex-col gap-4">
      {anyPending && (
        <Notice tone="accent" icon={Info} title="Cambio pendiente" role="status">
          Se aplica cuando el servidor del instituto se conecte (hasta 5 min). Si enviás otro archivo, reemplaza al pedido pendiente.
        </Notice>
      )}
      <Card className="p-0">
        <ul aria-label="Logos del instituto" className="divide-y divide-border">
          {INSTITUTE_BRANDING_SLOTS.map((slot) => (
            <BrandingSlotRow key={slot.kind} instituteId={institute.id} slot={slot} entry={brandingStateOf(kinds, slot.kind)} />
          ))}
        </ul>
      </Card>
    </div>
  );
}
