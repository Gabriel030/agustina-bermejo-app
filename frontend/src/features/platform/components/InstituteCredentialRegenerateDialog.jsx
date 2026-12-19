import { ModalMotivo } from '@/components/ModalMotivo';
import { useRegenerateInstituteCredential } from '@/features/platform/hooks/useRegenerateInstituteCredential';
import { credentialErrorMessage } from '@/features/platform/lib/instituteView';

export function InstituteCredentialRegenerateDialog({ instituteId, instituteName, open, onClose, onRegenerated }) {
  const mutation = useRegenerateInstituteCredential(instituteId);

  async function confirm(reason) {
    try {
      const regenerated = await mutation.mutateAsync(reason);
      mutation.reset();
      onRegenerated(regenerated);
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
      key={open ? 'open' : 'closed'}
      open={open}
      onClose={close}
      onConfirmar={confirm}
      confirmando={mutation.isPending}
      requerido
      minLength={10}
      maxLength={500}
      showCounter
      mensajeRequerido="El motivo es obligatorio."
      titulo={`Revocar y generar otra credencial de ${instituteName}`}
      descripcion="La credencial actual deja de funcionar en cuanto confirmes: el instituto no podrá comunicarse con la plataforma hasta que cargues la nueva en su instalación. Queda registrado quién lo hizo y por qué."
      placeholder="Motivo de la revocación"
      confirmarLabel="Revocar y generar otra"
      confirmarVariant="destructive"
      errorMessage={mutation.isError ? credentialErrorMessage(mutation.error) : undefined}
    />
  );
}
