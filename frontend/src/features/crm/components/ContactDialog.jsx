import { useState } from 'react';
import { FieldError } from '@/components/FieldError';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Label } from '@/components/ui/label';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { Textarea } from '@/components/ui/textarea';
import { toast } from '@/components/ui/toast-store';
import { describeError } from '@/api/describeError';
import { useRegisterContact } from '@/features/crm/hooks/useProspectCrm';
import { CONTACT_TYPE_LABEL } from '@/features/crm/lib/prospectCrm';

export function ContactDialog({ prospectId, prospectName, open, onOpenChange }) {
  const [type, setType] = useState('CALL');
  const [note, setNote] = useState('');
  const [error, setError] = useState(null);
  const register = useRegisterContact(prospectId);

  function close(next) {
    if (!next) {
      setType('CALL');
      setNote('');
      setError(null);
    }
    onOpenChange(next);
  }

  async function submit(event) {
    event.preventDefault();
    setError(null);
    try {
      await register.mutateAsync({ type, note: note.trim() });
      toast.success('Contacto registrado');
      close(false);
    } catch (e) {
      setError(describeError(e).message);
    }
  }

  return (
    <Dialog open={open} onOpenChange={close}>
      <DialogContent>
        <form onSubmit={submit} className="flex flex-col gap-4">
          <DialogHeader>
            <DialogTitle>Registrar contacto</DialogTitle>
            <DialogDescription>{prospectName}</DialogDescription>
          </DialogHeader>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="contact-type">Tipo</Label>
            <NativeSelect id="contact-type" className="max-md:[&_select]:h-11" value={type} onChange={(e) => setType(e.target.value)}>
              {Object.entries(CONTACT_TYPE_LABEL).map(([value, label]) => (
                <NativeSelectOption key={value} value={value}>{label}</NativeSelectOption>
              ))}
            </NativeSelect>
          </div>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="contact-note">Qué se habló</Label>
            <Textarea id="contact-note" value={note} maxLength={2000} required rows={4} onChange={(e) => setNote(e.target.value)} />
          </div>
          {error && <FieldError className="text-size-13">{error}</FieldError>}
          <DialogFooter>
            <Button type="button" variant="outline" className="max-md:h-11" onClick={() => close(false)}>Cancelar</Button>
            <Button type="submit" className="max-md:h-11" disabled={register.isPending || !note.trim()}>Guardar</Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
