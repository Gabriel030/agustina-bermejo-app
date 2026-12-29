import { toast } from '@/components/ui/toast-store';
import { ModalMotivo } from '@/components/ModalMotivo';
import { useCloseDiscountDefinition } from '../hooks/useDiscountDefinitions';
import { isAwaitingAuthorization } from './discountLabels';

export const CLOSURE_REASON_MAX_LENGTH = 450;

function closureCopy({ appliesDirectly, isPromotion, name }) {
  const noun = isPromotion ? 'promoción' : 'descuento';
  const article = isPromotion ? 'la' : 'lo';
  const state = isPromotion ? 'abierta' : 'vigente';
  return {
    title: appliesDirectly ? `Cerrar "${name}"` : `Proponer cerrar "${name}"`,
    description: appliesDirectly
      ? `Deja de ofrecerse desde hoy. Los alumnos que ya ${article} obtuvieron ${article} conservan. No se puede reabrir.`
      : `El ADMIN decide. Mientras tanto ${isPromotion ? 'la' : 'el'} ${noun} sigue ${state}.`,
    confirmLabel: appliesDirectly ? `Cerrar ${noun}` : 'Enviar al ADMIN',
    successMessage: appliesDirectly ? (isPromotion ? 'Promoción cerrada.' : 'Descuento cerrado.') : 'Pedido de cierre enviado al ADMIN.',
  };
}

export function CloseDefinitionDialog({ open, onClose, definition, appliesDirectly, onClosed, onSeeRequests }) {
  const mutation = useCloseDiscountDefinition();
  const copy = closureCopy({ appliesDirectly, isPromotion: definition.discountType === 'COHORT_PROMOTION', name: definition.name });

  async function confirm(reason) {
    try {
      const result = await mutation.mutateAsync({ id: definition.id, reason });
      toast.success(
        copy.successMessage,
        isAwaitingAuthorization(result) ? { action: { label: 'Ver mis pedidos', onClick: onSeeRequests } } : undefined,
      );
      onClosed();
      return true;
    } catch (error) {
      toast.error(error?.violations?.[0]?.message ?? 'No pudimos cerrarlo. Probá de nuevo.');
      return false;
    }
  }

  return (
    <ModalMotivo
      open={open}
      onClose={onClose}
      onConfirmar={confirm}
      confirmando={mutation.isPending}
      requerido
      titulo={copy.title}
      descripcion={copy.description}
      placeholder={`Qué lo motiva (hasta ${CLOSURE_REASON_MAX_LENGTH} caracteres)`}
      confirmarLabel={copy.confirmLabel}
      confirmarVariant={appliesDirectly ? 'destructive' : 'default'}
      maxLength={CLOSURE_REASON_MAX_LENGTH}
      mensajeRequerido="El motivo es obligatorio."
    />
  );
}
