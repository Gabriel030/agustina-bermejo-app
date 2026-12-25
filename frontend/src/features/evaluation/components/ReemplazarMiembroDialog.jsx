import { useState } from 'react';
import { Button } from '@/components/ui/button';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { useInstructores } from '../hooks/useMesasDeExamen';

export function ReemplazarMiembroDialog({ member, tribunalIds, onClose, onReemplazar, enviando }) {
  const { data: instructores } = useInstructores();
  const [replacementId, setReplacementId] = useState('');
  const candidates = (instructores ?? []).filter((instructor) => !tribunalIds.includes(instructor.id));

  return (
    <Dialog open={Boolean(member)} onOpenChange={(isOpen) => !isOpen && onClose()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>{`Reemplazar a ${member?.name ?? ''}`}</DialogTitle>
          <DialogDescription>Elegí al docente que lo reemplaza. Tiene que estar habilitado en la materia.</DialogDescription>
        </DialogHeader>
        <Select value={replacementId} onValueChange={setReplacementId}>
          <SelectTrigger><SelectValue placeholder="Elegí un docente" /></SelectTrigger>
          <SelectContent>
            {candidates.map((instructor) => <SelectItem key={instructor.id} value={String(instructor.id)}>{instructor.name}</SelectItem>)}
          </SelectContent>
        </Select>
        <DialogFooter>
          <Button variant="outline" disabled={enviando} onClick={onClose} className="min-h-11 md:min-h-8">Cancelar</Button>
          <Button variant="primary" loading={enviando} disabled={!replacementId} onClick={() => onReemplazar(Number(replacementId))} className="min-h-11 md:min-h-8">
            Reemplazar
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
