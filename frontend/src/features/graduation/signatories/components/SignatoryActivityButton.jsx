import { useState } from 'react';
import { toast } from '@/components/ui/toast-store';
import { Button } from '@/components/ui/button';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { describeError } from '@/api/describeError';
import { UsageList } from '@/features/graduation/signatories/components/SignatoryForm';
import { useSetSignatoryActive } from '@/features/graduation/signatories/hooks/useCertificateSignatories';
import { deactivationDescriptionOf } from '@/features/graduation/signatories/lib/certificateSignatories';

export function SignatoryActivityButton({ signatory }) {
  const [confirming, setConfirming] = useState(false);
  const setActive = useSetSignatoryActive();

  async function change(active) {
    try {
      await setActive.mutateAsync({ id: signatory.id, active });
      toast.success(active ? 'Firmante activado.' : 'Firmante desactivado.');
    } catch (error) {
      toast.error(describeError(error).message);
    }
    setConfirming(false);
  }

  if (!signatory.active) {
    return (
      <Button type="button" variant="outline" size="sm" aria-label={`Activar a ${signatory.name}`} loading={setActive.isPending} onClick={() => change(true)}>
        Activar
      </Button>
    );
  }
  return (
    <>
      <Button type="button" variant="ghost-destructive" size="sm" aria-label={`Desactivar a ${signatory.name}`} onClick={() => setConfirming(true)}>
        Desactivar
      </Button>
      <ConfirmActionDialog
        open={confirming}
        onOpenChange={setConfirming}
        title={`Desactivar a ${signatory.name}`}
        description={deactivationDescriptionOf(signatory)}
        confirmLabel="Desactivar firmante"
        pending={setActive.isPending}
        onConfirm={() => change(false)}
      >
        {signatory.usedInTemplates.length > 0 && <UsageList usages={signatory.usedInTemplates} />}
      </ConfirmActionDialog>
    </>
  );
}
