import { useRef, useState } from 'react';
import { ImageUp } from 'lucide-react';
import { Card } from '@/components/Card';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { FieldError } from '@/components/FieldError';
import { Button } from '@/components/ui/button';
import { toast } from '@/components/ui/toast-store';
import { describeError } from '@/api/describeError';
import { BRANDING_SLOTS, validateBrandingFile } from '@/lib/brandingSlots';
import { bumpBrandingStamp, brandingUrl } from '@/lib/brandingAssets';
import { useInstitutionBranding, useRemoveBranding, useUploadBranding } from '../hooks/useInstitutionBranding';

function BrandingSlot({ slot, branding }) {
  const inputRef = useRef(null);
  const [error, setError] = useState(null);
  const [confirmingRemoval, setConfirmingRemoval] = useState(false);
  const upload = useUploadBranding();
  const remove = useRemoveBranding();
  const present = branding?.[slot.field] === true;
  const busy = upload.isPending || remove.isPending;
  const errorId = `branding-${slot.kind}-error`;

  function onFile(event) {
    const file = event.target.files?.[0];
    event.target.value = '';
    const problem = validateBrandingFile(slot, file);
    setError(problem);
    if (problem) return;
    upload.mutate(
      { kind: slot.kind, file },
      {
        onSuccess: () => {
          bumpBrandingStamp();
          toast.success(`${slot.label}: actualizado.`);
        },
        onError: (failure) => setError(describeError(failure)),
      },
    );
  }

  function onRemove() {
    setError(null);
    remove.mutate(slot.kind, {
      onSuccess: () => {
        setConfirmingRemoval(false);
        bumpBrandingStamp();
        toast.success(`${slot.label}: quitado.`);
      },
      onError: (failure) => {
        setConfirmingRemoval(false);
        setError(describeError(failure));
      },
    });
  }

  return (
    <div className="flex flex-col gap-3 py-4 sm:flex-row sm:items-center">
      <div
        className={`flex h-20 w-40 shrink-0 items-center justify-center rounded-card border border-border ${slot.kind === 'DARK' ? 'bg-ink' : 'bg-surface-alt'}`}
      >
        {present ? (
          <img src={brandingUrl(slot.kind, { stamp: branding.version, size: slot.kind === 'ICON' ? 192 : undefined })} alt={slot.label} className="max-h-16 max-w-36 object-contain" />
        ) : (
          <span className="text-size-12 text-ink-faint">Sin cargar</span>
        )}
      </div>
      <div className="flex min-w-0 flex-1 flex-col gap-1">
        <p className="text-size-14 font-medium text-ink">
          {slot.label}
          {!slot.required && <span className="font-normal text-ink-faint"> (opcional)</span>}
        </p>
        <p className="text-size-13 text-ink-faint">{slot.hint}</p>
        {error && <FieldError id={errorId}>{error}</FieldError>}
      </div>
      <div className="flex gap-2">
        <input ref={inputRef} type="file" accept={slot.accept} className="sr-only" aria-label={slot.label} aria-describedby={error ? errorId : undefined} onChange={onFile} tabIndex={-1} />
        <Button type="button" variant="outline" disabled={busy} onClick={() => inputRef.current?.click()}>
          <ImageUp aria-hidden="true" />
          {present ? 'Reemplazar' : 'Subir'}
        </Button>
        {present && !slot.required && (
          <Button type="button" variant="outline" disabled={busy} onClick={() => setConfirmingRemoval(true)} aria-label={`Quitar ${slot.label.toLowerCase()}`}>
            Quitar
          </Button>
        )}
      </div>
      <ConfirmActionDialog
        open={confirmingRemoval}
        onOpenChange={setConfirmingRemoval}
        title={`¿Quitar ${slot.label.toLowerCase()}?`}
        description="Mientras no cargues otro, el instituto se muestra sin este archivo."
        confirmLabel="Quitar"
        pending={remove.isPending}
        onConfirm={onRemove}
      />
    </div>
  );
}

export function BrandingCard() {
  const query = useInstitutionBranding();
  return (
    <Card className="divide-y divide-border px-5 py-2" aria-labelledby="branding-heading">
      <h2 id="branding-heading" className="pt-3 text-size-12 font-bold uppercase tracking-wide text-ink-faint">
        Logos
      </h2>
      {query.isPending && <Skeleton className="my-4 h-20 w-full motion-reduce:animate-none" aria-label="Cargando logos" />}
      {query.isError && <LoadErrorState bare error={query.error} resource="los logos" onRetry={() => query.refetch()} />}
      {query.data && BRANDING_SLOTS.map((slot) => <BrandingSlot key={slot.kind} slot={slot} branding={query.data} />)}
    </Card>
  );
}
