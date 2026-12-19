import { useState } from 'react';
import { toast } from '@/components/ui/toast-store';
import { Button } from '@/components/ui/button';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { describeError } from '@/api/describeError';
import { usePublishNewsItem, useWithdrawNewsItem } from '@/features/news/hooks/useNewsItems';

export function NewsItemStatusButton({ item }) {
  const [confirming, setConfirming] = useState(false);
  const publish = usePublishNewsItem();
  const withdraw = useWithdrawNewsItem();
  const publishing = item.status !== 'PUBLISHED';
  const mutation = publishing ? publish : withdraw;

  async function confirm() {
    try {
      await mutation.mutateAsync(item.id);
      toast.success(publishing ? 'Novedad publicada.' : 'Novedad retirada.');
    } catch (error) {
      toast.error(describeError(error).message);
    }
    setConfirming(false);
  }

  return (
    <>
      <Button
        type="button"
        variant={publishing ? 'primary' : 'outline'}
        size="sm"
        aria-label={`${publishing ? 'Publicar' : 'Retirar'} ${item.title}`}
        onClick={() => setConfirming(true)}
      >
        {publishing ? 'Publicar' : 'Retirar'}
      </Button>
      <ConfirmActionDialog
        open={confirming}
        onOpenChange={setConfirming}
        title={publishing ? 'Publicar novedad' : 'Retirar novedad'}
        description={
          publishing
            ? `«${item.title}» pasa a verse en el Inicio de todo el alumnado. Puede haber hasta 5 publicadas a la vez.`
            : `«${item.title}» deja de verse en el Inicio del alumnado y queda como borrador.`
        }
        confirmLabel={publishing ? 'Publicar novedad' : 'Retirar novedad'}
        confirmVariant="primary"
        pending={mutation.isPending}
        onConfirm={confirm}
      />
    </>
  );
}
