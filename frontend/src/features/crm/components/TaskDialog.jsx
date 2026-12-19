import { useState } from 'react';
import { FieldError } from '@/components/FieldError';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { toast } from '@/components/ui/toast-store';
import { describeError } from '@/api/describeError';
import { useCreateProspectTask } from '@/features/crm/hooks/useProspectCrm';

export function TaskDialog({ prospectId, prospectName, assignees, defaultAssigneeId, open, onOpenChange }) {
  const [description, setDescription] = useState('');
  const [dueDate, setDueDate] = useState('');
  const [assigneeId, setAssigneeId] = useState(defaultAssigneeId ?? '');
  const [error, setError] = useState(null);
  const create = useCreateProspectTask(prospectId);

  function close(next) {
    if (!next) {
      setDescription('');
      setDueDate('');
      setError(null);
    }
    onOpenChange(next);
  }

  async function submit(event) {
    event.preventDefault();
    setError(null);
    try {
      await create.mutateAsync({ assignedPersonId: Number(assigneeId), description: description.trim(), dueDate });
      toast.success('Tarea creada');
      close(false);
    } catch (e) {
      setError(describeError(e).message);
    }
  }

  const ready = description.trim() && dueDate && assigneeId;

  return (
    <Dialog open={open} onOpenChange={close}>
      <DialogContent>
        <form onSubmit={submit} className="flex flex-col gap-4">
          <DialogHeader>
            <DialogTitle>Nueva tarea</DialogTitle>
            <DialogDescription>{prospectName}</DialogDescription>
          </DialogHeader>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="task-description">Qué hay que hacer</Label>
            <Input id="task-description" value={description} maxLength={300} required onChange={(e) => setDescription(e.target.value)} />
          </div>
          <div className="grid gap-4 sm:grid-cols-2">
            <div className="flex flex-col gap-1.5">
              <Label htmlFor="task-due">Fecha</Label>
              <Input id="task-due" type="date" value={dueDate} required onChange={(e) => setDueDate(e.target.value)} />
            </div>
            <div className="flex flex-col gap-1.5">
              <Label htmlFor="task-assignee">Responsable</Label>
              <NativeSelect id="task-assignee" className="max-md:[&_select]:h-11" value={assigneeId} onChange={(e) => setAssigneeId(e.target.value)}>
                <NativeSelectOption value="">Elegí una persona</NativeSelectOption>
                {assignees.map((person) => (
                  <NativeSelectOption key={person.id} value={person.id}>{person.lastName}, {person.firstName}</NativeSelectOption>
                ))}
              </NativeSelect>
            </div>
          </div>
          {error && <FieldError className="text-size-13">{error}</FieldError>}
          <DialogFooter>
            <Button type="button" variant="outline" className="max-md:h-11" onClick={() => close(false)}>Cancelar</Button>
            <Button type="submit" className="max-md:h-11" disabled={create.isPending || !ready}>Guardar</Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
