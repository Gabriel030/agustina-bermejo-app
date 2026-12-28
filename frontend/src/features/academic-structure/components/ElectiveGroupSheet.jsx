import { useState } from 'react';
import { toast } from '@/components/ui/toast-store';
import { Sheet, SheetContent, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { DOMAIN_ERROR_MESSAGES } from '@/api/domainErrorMessages';
import { FormField } from '@/features/academic-structure/components/FormField';
import { useUpdateElectiveGroup } from '@/features/academic-structure/hooks/usePrograms';

const SAVE_FAILED = 'No se pudo guardar el grupo. Revisá los datos e intentá de nuevo.';

export function ElectiveGroupSheet({ open, onClose, group }) {
  const updateGroup = useUpdateElectiveGroup();
  const [name, setName] = useState(group.name ?? '');
  const [description, setDescription] = useState(group.description ?? '');
  const [failure, setFailure] = useState(null);
  const nameMissing = !name.trim();
  const changed = name !== group.name || description !== (group.description ?? '');

  async function handleSave() {
    setFailure(null);
    try {
      await updateGroup.mutateAsync({ id: group.id, name: name.trim(), description: description.trim() });
      toast.success('El grupo electivo se actualizó');
      onClose();
    } catch (error) {
      setFailure(DOMAIN_ERROR_MESSAGES[error?.code] ?? SAVE_FAILED);
    }
  }

  return (
    <Sheet open={open} onOpenChange={(value) => !value && onClose()}>
      <SheetContent className="flex flex-col gap-4 overflow-y-auto">
        <SheetHeader>
          <SheetTitle>Grupo electivo</SheetTitle>
        </SheetHeader>

        <FormField id="elective-group-name" label="Nombre" error={nameMissing ? 'Indicá el nombre del grupo.' : undefined}>
          <Input id="elective-group-name" value={name} onChange={(event) => setName(event.target.value)} />
        </FormField>

        <FormField id="elective-group-description" label="Descripción" optional>
          <Input id="elective-group-description" value={description} onChange={(event) => setDescription(event.target.value)} />
        </FormField>

        {failure && (
          <p role="alert" className="text-size-13 text-danger">
            {failure}
          </p>
        )}

        <div className="flex justify-end gap-2">
          <Button variant="outline" onClick={onClose}>
            Cancelar
          </Button>
          <Button variant="primary" loading={updateGroup.isPending} disabled={nameMissing || !changed} onClick={handleSave}>
            Guardar
          </Button>
        </div>
      </SheetContent>
    </Sheet>
  );
}
