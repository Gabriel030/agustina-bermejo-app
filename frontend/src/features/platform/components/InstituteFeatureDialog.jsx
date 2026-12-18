import { ModalMotivo } from '@/components/ModalMotivo';
import { useRequestInstituteFeatureChange } from '@/features/platform/hooks/useRequestInstituteFeatureChange';
import { instituteErrorMessage, moduleLabel } from '@/features/platform/lib/instituteView';

export function InstituteFeatureDialog({ instituteId, change, onClose }) {
  const mutation = useRequestInstituteFeatureChange(instituteId);

  async function confirm(reason) {
    try {
      await mutation.mutateAsync({ code: change.code, enabled: change.enabled, reason });
      mutation.reset();
      onClose();
    } catch {
      return false;
    }
    return true;
  }

  function close() {
    mutation.reset();
    onClose();
  }

  return (
    <ModalMotivo
      key={change ? `${change.code}-${change.enabled}` : 'none'}
      open={Boolean(change)}
      onClose={close}
      onConfirmar={confirm}
      confirmando={mutation.isPending}
      requerido
      minLength={5}
      maxLength={500}
      showCounter
      mensajeRequerido="El motivo es obligatorio."
      titulo={change ? `${change.enabled ? 'Activar' : 'Apagar'} ${moduleLabel(change.code)}` : ''}
      descripcion="Se aplica cuando el instituto se comunique, en unos 5 minutos. Hasta entonces figura «Pendiente». No se borra ningún dato."
      placeholder="Motivo del cambio"
      confirmarLabel="Pedir cambio"
      errorMessage={mutation.isError ? instituteErrorMessage(mutation.error) : undefined}
    />
  );
}
