import { useId, useRef } from 'react';
import { Camera, Image as ImageIcon, Paperclip, TriangleAlert, X } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { FieldError } from '@/components/FieldError';
import { Notice } from '@/components/Notice';
import { formatImageSize } from '../lib/formatImageSize';

const IMAGE_ACCEPT = '.jpg,.jpeg,.png,image/jpeg,image/png';
const BYTES_PER_MEGABYTE = 1024 * 1024;

function megabytes(bytes) {
  return Math.round(bytes / BYTES_PER_MEGABYTE);
}

function AttachedImage({ image, position, onRemove }) {
  return (
    <li className="flex items-center gap-2 rounded-control border border-border bg-page p-1.5">
      <div
        role="img"
        aria-label={`Imagen adjunta ${position}: ${image.name}`}
        className="flex size-11 shrink-0 items-center justify-center rounded-control bg-accent-soft text-accent-ink"
      >
        <ImageIcon className="size-4" aria-hidden="true" />
      </div>
      <div className="flex min-w-0 flex-1 flex-col">
        <span className="truncate text-size-13 font-semibold">{image.name}</span>
        <span className="text-size-12 text-ink-faint tabular-nums">{formatImageSize(image.size)}</span>
      </div>
      <Button type="button" variant="ghost" size="icon" className="min-h-11 min-w-11" aria-label={`Quitar imagen ${position}`} onClick={() => onRemove(image.id)}>
        <X className="size-4" aria-hidden="true" />
      </Button>
    </li>
  );
}

export function FeedbackImageAttachments({ images, canAddImage, config, error, captureError, captureButtonRef, onAddImage, onRemoveImage, onCaptureScreen }) {
  const inputId = useId();
  const errorId = `${inputId}-error`;
  const inputRef = useRef(null);

  function handleFileChange(event) {
    const selectedFile = event.target.files?.[0];
    event.target.value = '';
    if (selectedFile) onAddImage(selectedFile);
  }

  return (
    <section className="flex flex-col gap-2" aria-labelledby={`${inputId}-title`}>
      <div className="flex items-center justify-between gap-2">
        <h3 id={`${inputId}-title`} className="text-size-14 font-semibold">
          Imágenes (opcional)
        </h3>
        <span className="text-size-12 text-ink-faint tabular-nums">
          {images.length} de {config.maxImages}
        </span>
      </div>
      {images.length > 0 && (
        <ul className="flex flex-col gap-2">
          {images.map((image, index) => (
            <AttachedImage key={image.id} image={image} position={index + 1} onRemove={onRemoveImage} />
          ))}
        </ul>
      )}
      {canAddImage && (
        <div className="flex flex-wrap gap-2">
          <Button
            type="button"
            variant="outline"
            className="min-h-11"
            aria-describedby={error ? errorId : undefined}
            onClick={() => inputRef.current?.click()}
          >
            <Paperclip className="size-4" aria-hidden="true" />
            Adjuntar imagen
          </Button>
          {onCaptureScreen && (
            <Button ref={captureButtonRef} type="button" variant="outline" className="min-h-11" onClick={onCaptureScreen}>
              <Camera className="size-4" aria-hidden="true" />
              Sacar captura
            </Button>
          )}
          <input ref={inputRef} type="file" accept={IMAGE_ACCEPT} tabIndex={-1} aria-hidden="true" className="sr-only" onChange={handleFileChange} />
        </div>
      )}
      <span className="text-size-12 text-ink-faint">
        JPG o PNG · hasta {config.maxImages} imágenes · máximo {megabytes(config.maxImageBytes)} MB cada una y {megabytes(config.maxTotalBytes)} MB en total.
        Las achicamos antes de enviarlas.
      </span>
      {images.length > 0 && (
        <Notice tone="warning" icon={TriangleAlert}>
          Si la imagen muestra datos de alumnos u otras personas, no la adjuntes.
        </Notice>
      )}
      {captureError && (
        <Notice tone="danger" role="alert" icon={TriangleAlert}>
          {captureError}
        </Notice>
      )}
      <FieldError id={errorId}>{error}</FieldError>
    </section>
  );
}
