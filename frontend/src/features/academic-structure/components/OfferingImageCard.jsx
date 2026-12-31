import { useRef, useState } from 'react';
import { ImageUp, Trash2 } from 'lucide-react';
import { DOMAIN_ERROR_MESSAGES } from '@/api/domainErrorMessages';
import { Card } from '@/components/Card';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { OfferingImage } from '@/components/OfferingImage';
import { Button } from '@/components/ui/button';
import { toast } from '@/components/ui/toast-store';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { useOfferingImage } from '@/features/academic-structure/hooks/useOfferingImage';
import { OFFERING_IMAGE_TYPES, OfferingImageError, processOfferingImage } from '@/lib/offeringImage';

const PROBLEMS = {
  UNSUPPORTED_FORMAT: 'Elegí una imagen en formato JPG, PNG o WebP.',
  TOO_LARGE: 'Esa imagen es demasiado grande. Elegí una de hasta 25 MB.',
  TOO_SMALL: 'Esa imagen es muy chica. Necesitamos al menos 320 × 180 píxeles.',
};

export function OfferingImageCard({ resource, id, imageUrl, permission, embedded = false, disabled = false, describedBy }) {
  const { permissionCodes } = useMyPermissions();
  const canManage = permissionCodes?.has(permission) ?? false;
  const { upload, remove } = useOfferingImage(resource, id);
  const inputRef = useRef(null);
  const [preparing, setPreparing] = useState(false);
  const [removing, setRemoving] = useState(false);

  if (!embedded && !canManage && !imageUrl) return null;
  const Container = embedded ? 'div' : Card;
  const Heading = embedded ? 'h3' : 'h2';
  const lockProps = disabled ? { disabled: true, 'aria-describedby': describedBy } : {};

  async function onFileChange(event) {
    const file = event.target.files?.[0];
    event.target.value = '';
    if (!file) return;
    setPreparing(true);
    try {
      await upload.mutateAsync(await processOfferingImage(file));
      toast.success('Imagen actualizada.');
    } catch (error) {
      toast.error(
        error instanceof OfferingImageError
          ? PROBLEMS[error.code]
          : (DOMAIN_ERROR_MESSAGES[error.code] ?? 'No pudimos guardar la imagen. Probá de nuevo.'),
      );
    } finally {
      setPreparing(false);
    }
  }

  async function onRemove() {
    try {
      await remove.mutateAsync();
      setRemoving(false);
      toast.success('Quitamos la imagen.');
    } catch {
      toast.error('No pudimos quitar la imagen. Probá de nuevo.');
    }
  }

  return (
    <Container className={embedded ? undefined : 'p-4'}>
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center">
        <div className="w-full shrink-0 sm:w-48">
          <OfferingImage
            imageUrl={imageUrl}
            className="rounded-control"
            fallback={
              <div className="flex aspect-video w-full items-center justify-center rounded-control border border-dashed border-border text-size-12 text-ink-faint">
                Sin imagen
              </div>
            }
          />
        </div>
        <div className="min-w-0 flex-1">
          <Heading className={embedded ? 'text-size-13 font-bold text-ink' : 'text-size-12 font-bold uppercase tracking-widest text-ink-faint'}>Imagen</Heading>
          <p className="mt-1 text-size-12 text-ink-faint">
            Se ve en el catálogo y en el detalle. Se recorta al centro en 16:9; conviene una foto sin texto. Los cambios se guardan al instante.
          </p>
        </div>
        {canManage && (
          <div className="flex flex-wrap gap-2">
            <Button
              type="button"
              variant="outline"
              size="sm"
              loading={preparing || upload.isPending}
              onClick={() => inputRef.current?.click()}
              {...lockProps}
            >
              <ImageUp className="mr-1.5 h-3.5 w-3.5" />
              {imageUrl ? 'Cambiar imagen' : 'Subir imagen'}
            </Button>
            {imageUrl && (
              <Button
                type="button"
                variant="outline"
                size="sm"
                className="text-danger hover:border-danger/50 hover:text-danger"
                onClick={() => setRemoving(true)}
                {...lockProps}
              >
                <Trash2 className="mr-1.5 h-3.5 w-3.5" />
                Quitar
              </Button>
            )}
            <input
              ref={inputRef}
              type="file"
              accept={OFFERING_IMAGE_TYPES.join(',')}
              className="hidden"
              aria-label="Elegir imagen"
              onChange={onFileChange}
            />
          </div>
        )}
      </div>
      <ConfirmActionDialog
        open={removing}
        onOpenChange={setRemoving}
        title="¿Quitar la imagen?"
        description="El catálogo y el detalle se van a ver sin imagen."
        confirmLabel="Quitar imagen"
        pending={remove.isPending}
        onConfirm={onRemove}
      />
    </Container>
  );
}
