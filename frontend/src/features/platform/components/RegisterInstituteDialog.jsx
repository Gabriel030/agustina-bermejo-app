import { useState } from 'react';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Notice } from '@/components/Notice';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { InstituteAdminFields } from '@/features/platform/components/InstituteAdminFields';
import { EMPTY_ADMIN, adminRequestOf, validateAdmin } from '@/features/platform/lib/instituteAdmins';
import { useRegisterInstitute } from '@/features/platform/hooks/useRegisterInstitute';
import { instituteErrorMessage } from '@/features/platform/lib/instituteView';

const WEB_ADDRESS_PATTERN = /^https?:\/\/\S+$/;

export function RegisterInstituteDialog({ open, onClose, onRegistered }) {
  const [name, setName] = useState('');
  const [webAddress, setWebAddress] = useState('');
  const [admin, setAdmin] = useState(EMPTY_ADMIN);
  const [errors, setErrors] = useState({});
  const mutation = useRegisterInstitute();

  function close() {
    setName('');
    setWebAddress('');
    setAdmin(EMPTY_ADMIN);
    setErrors({});
    mutation.reset();
    onClose();
  }

  async function submit(event) {
    event.preventDefault();
    const next = {};
    if (!name.trim()) next.name = 'Ingresá el nombre del instituto.';
    if (!WEB_ADDRESS_PATTERN.test(webAddress.trim())) next.webAddress = 'Ingresá una dirección que empiece con https://';
    const adminErrors = validateAdmin(admin);
    setErrors({ ...next, admin: adminErrors });
    if (Object.keys(next).length > 0 || Object.keys(adminErrors).length > 0) return;
    try {
      const registered = await mutation.mutateAsync({ name: name.trim(), webAddress: webAddress.trim(), firstAdmin: adminRequestOf(admin) });
      setName('');
      setWebAddress('');
      setAdmin(EMPTY_ADMIN);
      mutation.reset();
      onRegistered(registered);
    } catch {
      return;
    }
  }

  return (
    <Dialog open={open} onOpenChange={(next) => !next && close()}>
      <DialogContent>
        <form onSubmit={submit} className="flex flex-col gap-4" noValidate>
          <DialogHeader>
            <DialogTitle>Registrar instituto</DialogTitle>
            <DialogDescription>
              Se crea el registro y una credencial para que la instalación se conecte al panel. Con el primer ADMIN: le llega un mail con una contraseña temporal. Se crea en la instalación del instituto cuando se conecte al panel, hasta unos 5 minutos después.
            </DialogDescription>
          </DialogHeader>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="institute-name">Nombre del instituto</Label>
            <Input id="institute-name" value={name} maxLength={150} onChange={(event) => setName(event.target.value)} aria-invalid={Boolean(errors.name)} aria-describedby={errors.name ? 'institute-name-error' : undefined} />
            {errors.name && (
              <span id="institute-name-error" role="alert" className="text-size-12 font-semibold text-danger">
                {errors.name}
              </span>
            )}
          </div>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="institute-web">Dirección web</Label>
            <Input id="institute-web" type="url" inputMode="url" placeholder="https://" value={webAddress} maxLength={255} onChange={(event) => setWebAddress(event.target.value)} aria-invalid={Boolean(errors.webAddress)} aria-describedby={errors.webAddress ? 'institute-web-error' : undefined} />
            {errors.webAddress && (
              <span id="institute-web-error" role="alert" className="text-size-12 font-semibold text-danger">
                {errors.webAddress}
              </span>
            )}
          </div>
          <fieldset className="flex flex-col gap-3">
            <legend className="mb-1 text-size-14 font-semibold text-ink">Primer ADMIN</legend>
            <InstituteAdminFields idPrefix="first-admin" admin={admin} errors={errors.admin ?? {}} onChange={setAdmin} />
          </fieldset>
          {mutation.isError && <Notice tone="danger" role="alert">{instituteErrorMessage(mutation.error)}</Notice>}
          <DialogFooter>
            <Button type="button" variant="outline" className="min-h-11" onClick={close}>
              Cancelar
            </Button>
            <Button type="submit" className="min-h-11" loading={mutation.isPending}>
              Registrar
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
