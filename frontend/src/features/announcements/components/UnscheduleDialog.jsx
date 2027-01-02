import { toast } from '@/components/ui/toast-store';
import { Button } from '@/components/ui/button';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog';
import { useUnscheduleAnnouncement } from '../hooks/useSendAnnouncementNow';
import { mensajeDeErrorDeAviso } from '../lib/formularioDeAviso';
import { formatearFechaCorta } from '@/lib/avisos';

export function UnscheduleDialog({ announcement, sectionId, type, onClose }) {
  const unschedule = useUnscheduleAnnouncement(sectionId, type);

  async function confirm() {
    try {
      await unschedule.mutateAsync(announcement.id);
      toast.success('Envío cancelado. Quedó en Borradores.');
    } catch (error) {
      toast.error(mensajeDeErrorDeAviso(error, 'No pudimos cancelar el envío. Probá de nuevo.'));
    }
    onClose();
  }

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>¿Cancelar el envío?</DialogTitle>
          <DialogDescription>
            No sale el {formatearFechaCorta(announcement.scheduledFor)}. El aviso queda en Borradores y podés volver a
            programarlo.
          </DialogDescription>
        </DialogHeader>
        <DialogFooter>
          <Button variant="outline" autoFocus onClick={onClose}>
            Mantener programado
          </Button>
          <Button variant="primary" loading={unschedule.isPending} onClick={confirm}>
            Cancelar envío
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
