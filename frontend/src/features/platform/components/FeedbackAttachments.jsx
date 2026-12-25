import { useState } from 'react';
import { ImageOff } from 'lucide-react';
import { Dialog, DialogContent, DialogDescription, DialogTitle } from '@/components/ui/dialog';
import { Button } from '@/components/ui/button';
import { Skeleton } from '@/components/Skeleton';
import { usePlatformFeedbackAttachment } from '@/features/platform/hooks/usePlatformFeedbackAttachment';

function UnavailableImage({ number, reason }) {
  return (
    <div className="flex h-20 w-28 flex-col items-center justify-center gap-1 rounded-control border border-dashed border-border bg-neutral-bg px-2 text-center text-size-12 text-ink-soft">
      <ImageOff aria-hidden="true" className="size-4" />
      <span>{reason}</span>
      <span className="sr-only">Imagen {number}</span>
    </div>
  );
}

function FeedbackAttachment({ feedbackId, attachment, number }) {
  const available = attachment.state === 'AVAILABLE';
  const { url, isError } = usePlatformFeedbackAttachment(feedbackId, attachment.position, available);
  const [open, setOpen] = useState(false);
  const alt = `Imagen adjunta ${number}`;

  if (!available) return <UnavailableImage number={number} reason="Imagen pendiente" />;
  if (isError) return <UnavailableImage number={number} reason="No se pudo cargar" />;
  if (!url) return <Skeleton className="h-20 w-28 rounded-control" />;

  return (
    <>
      <Button type="button" variant="ghost" aria-label={`Ampliar imagen ${number}`} onClick={() => setOpen(true)} className="h-auto overflow-hidden rounded-control border border-border p-0">
        <img src={url} alt={alt} className="h-20 w-28 object-cover" />
      </Button>
      <Dialog open={open} onOpenChange={setOpen}>
        <DialogContent className="sm:max-w-3xl">
          <DialogTitle>{alt}</DialogTitle>
          <DialogDescription className="sr-only">Vista ampliada de la imagen adjunta</DialogDescription>
          <img src={url} alt={alt} className="max-h-[70vh] w-full rounded-control object-contain" />
        </DialogContent>
      </Dialog>
    </>
  );
}

export function FeedbackAttachments({ feedbackId, attachments }) {
  if (!attachments.length) return null;
  return (
    <div className="flex flex-wrap gap-2">
      {attachments.map((attachment, index) => (
        <FeedbackAttachment key={attachment.position} feedbackId={feedbackId} attachment={attachment} number={index + 1} />
      ))}
    </div>
  );
}
