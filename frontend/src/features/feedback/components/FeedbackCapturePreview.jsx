import { useEffect, useRef } from 'react';
import { TriangleAlert } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { FieldError } from '@/components/FieldError';
import { Notice } from '@/components/Notice';

export function FeedbackCapturePreview({ previewUrl, error, onAttach, onDiscard }) {
  const attachButtonRef = useRef(null);

  useEffect(() => {
    attachButtonRef.current?.focus();
  }, []);

  return (
    <section
      aria-label="Vista previa de la captura"
      className="absolute inset-0 z-10 flex flex-col gap-4 overflow-y-auto rounded-[inherit] bg-dialog-bg p-5"
    >
      <h3 className="font-heading text-size-16 font-bold">Vista previa de la captura</h3>
      <p className="text-size-13 text-ink-soft">Revisá que no se vea nada privado antes de adjuntarla.</p>
      <img
        src={previewUrl}
        alt="Vista previa de la captura de pantalla"
        className="max-h-[50dvh] w-full rounded-control border border-border object-contain"
      />
      <Notice tone="warning" icon={TriangleAlert}>
        Si la imagen muestra datos de alumnos u otras personas, no la adjuntes.
      </Notice>
      <FieldError>{error}</FieldError>
      <div className="mt-auto flex justify-end gap-2">
        <Button type="button" variant="outline" className="min-h-11" onClick={onDiscard}>
          Descartar
        </Button>
        <Button ref={attachButtonRef} type="button" variant="primary" className="min-h-11" onClick={onAttach}>
          Adjuntar
        </Button>
      </div>
    </section>
  );
}
