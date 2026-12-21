import { useState } from 'react';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { Notice } from '@/components/Notice';
import { OptionalMark } from '@/components/OptionalMark';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { useRegisterInstitute } from '@/features/platform/hooks/useRegisterInstitute';
import { ENVIRONMENT_LABELS, HOST_LABEL_MAX_LENGTH, instituteErrorMessage, instituteFormErrors, instituteRequestOf } from '@/features/platform/lib/instituteView';

const DEFAULT_ENVIRONMENT = 'PROD';

export function RegisterInstituteDialog({ open, onClose, onRegistered }) {
  const [name, setName] = useState('');
  const [environment, setEnvironment] = useState(DEFAULT_ENVIRONMENT);
  const [webAddress, setWebAddress] = useState('');
  const [hostLabel, setHostLabel] = useState('');
  const [errors, setErrors] = useState({});
  const mutation = useRegisterInstitute();

  function clearForm() {
    setName('');
    setEnvironment(DEFAULT_ENVIRONMENT);
    setWebAddress('');
    setHostLabel('');
    setErrors({});
  }

  function close() {
    clearForm();
    mutation.reset();
    onClose();
  }

  async function submit(event) {
    event.preventDefault();
    const nextErrors = instituteFormErrors({ name, webAddress, hostLabel });
    setErrors(nextErrors);
    if (Object.keys(nextErrors).length > 0) return;
    try {
      const registered = await mutation.mutateAsync(instituteRequestOf({ name, webAddress, environment, hostLabel }));
      clearForm();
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
              Se crea el registro y una credencial para que la instalación se conecte al panel. El director se da de alta en la instalación del instituto, no acá.
            </DialogDescription>
          </DialogHeader>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="institute-name">Nombre</Label>
            <Input id="institute-name" className="min-h-11" value={name} maxLength={150} onChange={(event) => setName(event.target.value)} aria-invalid={Boolean(errors.name)} aria-describedby={errors.name ? 'institute-name-error' : undefined} />
            {errors.name && (
              <span id="institute-name-error" role="alert" className="text-size-12 font-semibold text-danger">
                {errors.name}
              </span>
            )}
          </div>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="institute-web">Dirección web</Label>
            <Input id="institute-web" className="min-h-11" type="url" inputMode="url" placeholder="https://" value={webAddress} maxLength={255} onChange={(event) => setWebAddress(event.target.value)} aria-invalid={Boolean(errors.webAddress)} aria-describedby={errors.webAddress ? 'institute-web-error' : undefined} />
            {errors.webAddress && (
              <span id="institute-web-error" role="alert" className="text-size-12 font-semibold text-danger">
                {errors.webAddress}
              </span>
            )}
          </div>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="institute-environment">Ambiente</Label>
            <NativeSelect id="institute-environment" className="[&_select]:h-11 md:[&_select]:h-8" value={environment} onChange={(event) => setEnvironment(event.target.value)} aria-describedby="institute-environment-hint">
              {Object.entries(ENVIRONMENT_LABELS).map(([value, label]) => (
                <NativeSelectOption key={value} value={value}>
                  {label}
                </NativeSelectOption>
              ))}
            </NativeSelect>
            <p id="institute-environment-hint" className="text-size-12-5 text-ink-faint">El mismo instituto puede registrarse en los dos ambientes; cada uno tiene su propia credencial.</p>
          </div>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="institute-host-label">
              Servidor
              <OptionalMark />
            </Label>
            <Input id="institute-host-label" className="min-h-11" placeholder="pc-servidor" value={hostLabel} maxLength={HOST_LABEL_MAX_LENGTH} onChange={(event) => setHostLabel(event.target.value)} aria-invalid={Boolean(errors.hostLabel)} aria-describedby={errors.hostLabel ? 'institute-host-label-hint institute-host-label-error' : 'institute-host-label-hint'} />
            <p id="institute-host-label-hint" className="text-size-12-5 text-ink-faint">Sirve para agrupar instalaciones que comparten máquina, por ejemplo Desarrollo y Producción.</p>
            {errors.hostLabel && (
              <span id="institute-host-label-error" role="alert" className="text-size-12 font-semibold text-danger">
                {errors.hostLabel}
              </span>
            )}
          </div>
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
