import { describeError } from '@/api/describeError';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { ChangesTable } from '@/components/ChangesTable';
import { Notice } from '@/components/Notice';
import { toast } from '@/components/ui/toast-store';
import { useAssociateSyllabus } from '@/features/academic-structure/hooks/useSyllabus';
import { syllabusOriginPhrase } from '@/features/academic-structure/lib/syllabus';

export function SyllabusAssociateDialog({ owner, source, onClose }) {
  const associate = useAssociateSyllabus(owner);

  async function confirmAssociation() {
    try {
      await associate.mutateAsync(source.id);
      toast.success(`Ahora usa el programa de «${source.name}»`);
      onClose();
    } catch (error) {
      toast.error(describeError(error).message);
    }
  }

  return (
    <ConfirmActionDialog
      open
      onOpenChange={(open) => {
        if (!open) onClose();
      }}
      title="¿Usar este programa?"
      description={`${owner.ownerLabel} va a usar el programa de «${source.name}». Lo edita ${syllabusOriginPhrase(owner.kind)}.`}
      confirmLabel="Usar este programa"
      confirmVariant="primary"
      pending={associate.isPending}
      onConfirm={confirmAssociation}
    >
      <ChangesTable
        rows={[
          { key: 'program', label: 'Programa', today: 'Sin programa propio', next: source.name },
          { key: 'editing', label: 'Edición', today: 'Editable aquí', next: `Solo lectura: lo edita ${syllabusOriginPhrase(owner.kind)}` },
        ]}
      />
      <Notice tone="neutral">Si el programa de origen publica una versión nueva, la vas a ver automáticamente.</Notice>
    </ConfirmActionDialog>
  );
}
