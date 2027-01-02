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
import { usePublishPreview, useSendAnnouncementNow } from '../hooks/useSendAnnouncementNow';
import { fechaLocalMinima, mensajeDeErrorDeAviso } from '../lib/formularioDeAviso';
import { formatearFechaCorta } from '@/lib/avisos';

function describe(preview) {
  if (preview.isError) return mensajeDeErrorDeAviso(preview.error, 'No pudimos calcular los destinatarios. Probá de nuevo.');
  if (preview.data === undefined) return 'Calculando destinatarios…';
  const count = preview.data.recipientCount;
  if (count === 0) return 'Ese grupo no tiene ningún alumno hoy. Editá el aviso y elegí otro grupo.';
  const students = count === 1 ? '1 alumno' : `${count} alumnos`;
  return `Lo van a recibir ${students} en Novedades y en la campana. No se puede deshacer.`;
}

export function SendNowDialog({ announcement, sectionId, type, onClose, onSent, onChangeExpiry }) {
  const preview = usePublishPreview(announcement?.id);
  const sendNow = useSendAnnouncementNow(sectionId, type);
  const draft = announcement?.status === 'DRAFT';
  const expired = !!announcement?.expiresAt && announcement.expiresAt < fechaLocalMinima();
  const label = draft ? 'Publicar aviso' : 'Enviar ahora';

  async function confirm() {
    try {
      await sendNow.mutateAsync(announcement.id);
      toast.success(draft ? 'Aviso publicado' : 'Aviso enviado');
      onSent?.();
    } catch (error) {
      toast.error(mensajeDeErrorDeAviso(error, 'No pudimos enviar el aviso. Probá de nuevo.'));
    }
    onClose();
  }

  return (
    <Dialog open={!!announcement} onOpenChange={(open) => !open && onClose()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>{draft ? '¿Publicar el aviso?' : '¿Enviar ahora?'}</DialogTitle>
          <DialogDescription>
            {expired
              ? `El aviso venció el ${formatearFechaCorta(announcement.expiresAt)}. Elegí otra fecha de vencimiento antes de mandarlo.`
              : describe(preview)}
          </DialogDescription>
        </DialogHeader>
        <DialogFooter>
          <Button variant="outline" autoFocus onClick={onClose}>
            Volver
          </Button>
          {expired ? (
            <Button variant="primary" onClick={onChangeExpiry}>
              Cambiar fecha
            </Button>
          ) : (
            <Button
              variant="primary"
              loading={sendNow.isPending}
              disabled={!preview.data?.recipientCount || preview.isFetching}
              onClick={confirm}
            >
              {label}
            </Button>
          )}
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
