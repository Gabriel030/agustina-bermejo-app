import { useState } from 'react';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Card } from '@/components/Card';
import { Notice } from '@/components/Notice';
import { toast } from '@/components/ui/toast-store';
import { useUpdateInstitute } from '@/features/platform/hooks/useUpdateInstitute';
import { instituteErrorMessage } from '@/features/platform/lib/instituteView';

const WEB_ADDRESS_PATTERN = /^https?:\/\/\S+$/;

export function InstituteDataTab({ institute }) {
  const [name, setName] = useState(institute.name);
  const [webAddress, setWebAddress] = useState(institute.webAddress);
  const [errors, setErrors] = useState({});
  const mutation = useUpdateInstitute(institute.id);
  const changed = name.trim() !== institute.name || webAddress.trim() !== institute.webAddress;

  function discard() {
    setName(institute.name);
    setWebAddress(institute.webAddress);
    setErrors({});
    mutation.reset();
  }

  async function submit(event) {
    event.preventDefault();
    const next = {};
    if (!name.trim()) next.name = 'Ingresá el nombre del instituto.';
    if (!WEB_ADDRESS_PATTERN.test(webAddress.trim())) next.webAddress = 'Ingresá una dirección que empiece con https://';
    setErrors(next);
    if (Object.keys(next).length > 0) return;
    try {
      await mutation.mutateAsync({ name: name.trim(), webAddress: webAddress.trim() });
      toast.success('Datos del instituto guardados');
    } catch {
      return;
    }
  }

  return (
    <Card className="p-5">
      <form onSubmit={submit} noValidate className="flex max-w-xl flex-col gap-4">
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="institute-data-name">Nombre</Label>
          <Input id="institute-data-name" value={name} maxLength={150} onChange={(event) => setName(event.target.value)} aria-invalid={Boolean(errors.name)} />
          {errors.name && <span role="alert" className="text-size-12 font-semibold text-danger">{errors.name}</span>}
        </div>
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="institute-data-web">Dirección web</Label>
          <Input id="institute-data-web" type="url" inputMode="url" value={webAddress} maxLength={255} onChange={(event) => setWebAddress(event.target.value)} aria-invalid={Boolean(errors.webAddress)} />
          {errors.webAddress && <span role="alert" className="text-size-12 font-semibold text-danger">{errors.webAddress}</span>}
          <p className="text-size-12-5 text-ink-faint">Cambiarla acá solo actualiza el registro del panel. El dominio del servidor del instituto se cambia aparte, en su instalación.</p>
        </div>
        {mutation.isError && <Notice tone="danger" role="alert">{instituteErrorMessage(mutation.error)}</Notice>}
        <div className="flex gap-2">
          <Button type="button" variant="outline" className="min-h-11" disabled={!changed} onClick={discard}>
            Descartar
          </Button>
          <Button type="submit" className="min-h-11" disabled={!changed} loading={mutation.isPending}>
            Guardar cambios
          </Button>
        </div>
      </form>
    </Card>
  );
}
