import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Card } from '@/components/Card';

export function InstituteDataTab({ draft }) {
  const { name, setName, webAddress, setWebAddress, errors } = draft;
  return (
    <Card className="p-5">
      <div className="flex max-w-xl flex-col gap-4">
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
      </div>
    </Card>
  );
}
