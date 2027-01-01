import { useState } from 'react';
import { FormField } from '@/features/academic-structure';
import { Button } from '@/components/ui/button';
import { DocumentField } from '@/components/DocumentField';
import { validateDocument } from '@/lib/documentType';
import { Input } from '@/components/ui/input';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { Dialog, DialogContent, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { RoleToggleList } from '@/components/RoleToggleList';
import { useAuth } from '@/context/AuthContext';
import { useCan } from '@/hooks/useCan';
import { useRoleCatalog } from '@/hooks/useRoleCatalog';
import { manageableStaffRoles } from '@/features/identity/staffRoles';

const EMPTY = {
  nombre: '', apellido: '', email: '', documentType: 'DNI', dni: '', roles: [],
  street: '', number: '', floor: '', city: '', state: '', postalCode: '', country: '',
};

export function AltaPersonalModal({ open, onClose, onConfirmar, isPending }) {
  const { usuario } = useAuth();
  const { roles: catalogRoles, labelOf } = useRoleCatalog({ enabled: open });
  const rolesDisponibles = manageableStaffRoles(usuario?.roles, catalogRoles).map((id) => ({ id, label: labelOf(id) }));

  const canAssignMultipleRoles = useCan('identity.change_staff_role');

  const [form, setForm] = useState(EMPTY);

  function set(field) {
    return (e) => setForm((prev) => ({ ...prev, [field]: e.target.value }));
  }

  function handleClose() {
    setForm(EMPTY);
    onClose();
  }

  function handleConfirmar() {
    onConfirmar({
      nombre: form.nombre, apellido: form.apellido, email: form.email,
      documentType: form.documentType, dni: form.dni, role: form.roles[0], roles: form.roles,
      street: form.street || undefined, number: form.number || undefined,
      floor: form.floor || undefined, city: form.city || undefined,
      state: form.state || undefined, postalCode: form.postalCode || undefined,
      country: form.country || undefined,
    });
  }

  const valido = form.nombre && form.apellido && form.email && !validateDocument(form.documentType, form.dni) && form.roles.length > 0;

  return (
    <Dialog open={open} onOpenChange={(o) => !o && handleClose()}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] max-w-lg overflow-y-auto">
        <DialogHeader>
          <DialogTitle>Alta de personal</DialogTitle>
        </DialogHeader>

        <div className="flex flex-col gap-4">
          <div className="grid grid-cols-2 gap-3">
            <FormField id="staff-first-name" label="Nombre">
              <Input id="staff-first-name" aria-required="true" value={form.nombre} onChange={set('nombre')} placeholder="Ej: María" />
            </FormField>
            <FormField id="staff-last-name" label="Apellido">
              <Input id="staff-last-name" aria-required="true" value={form.apellido} onChange={set('apellido')} placeholder="Ej: García" />
            </FormField>
          </div>

          <FormField id="staff-email" label="Email">
            <Input id="staff-email" aria-required="true" type="email" value={form.email} onChange={set('email')} placeholder="correo@ejemplo.com" />
          </FormField>

          <div className="grid grid-cols-2 gap-3">
            <FormField id="staff-document" label="Documento">
              <DocumentField
                type={form.documentType}
                number={form.dni}
                inputId="staff-document"
                onTypeChange={(v) => setForm((prev) => ({ ...prev, documentType: v }))}
                onNumberChange={(v) => setForm((prev) => ({ ...prev, dni: v }))}
              />
            </FormField>
            {!canAssignMultipleRoles && (
              <FormField id="staff-role" label="Rol">
                <Select value={form.roles[0] ?? ''} onValueChange={(v) => setForm((prev) => ({ ...prev, roles: [v] }))}>
                  <SelectTrigger id="staff-role" aria-label="Rol" aria-required="true">
                    <SelectValue placeholder="Seleccioná un rol" />
                  </SelectTrigger>
                  <SelectContent>
                    {rolesDisponibles.map(({ id, label }) => (
                      <SelectItem key={id} value={id}>{label}</SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              </FormField>
            )}
          </div>

          {canAssignMultipleRoles && (
            <RoleToggleList
              legend="Roles"
              idPrefix="staff-role"
              roles={rolesDisponibles}
              selected={form.roles}
              onChange={(roles) => setForm((prev) => ({ ...prev, roles }))}
            />
          )}

          <div className="grid grid-cols-2 gap-3">
            <FormField id="staff-street" label="Calle" optional>
              <Input id="staff-street" value={form.street} onChange={set('street')} placeholder="Av. Corrientes" />
            </FormField>
            <FormField id="staff-number" label="Número" optional>
              <Input id="staff-number" value={form.number} onChange={set('number')} placeholder="1234" />
            </FormField>
          </div>

          <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
            <FormField id="staff-floor" label="Piso" optional>
              <Input id="staff-floor" value={form.floor} onChange={set('floor')} placeholder="2B" />
            </FormField>
            <FormField id="staff-city" label="Ciudad" optional>
              <Input id="staff-city" value={form.city} onChange={set('city')} placeholder="Buenos Aires" />
            </FormField>
            <FormField id="staff-postal-code" label="CP" optional>
              <Input id="staff-postal-code" value={form.postalCode} onChange={set('postalCode')} placeholder="1000" />
            </FormField>
          </div>
        </div>

        <DialogFooter>
          <Button variant="outline" onClick={handleClose} disabled={isPending}>
            Cancelar
          </Button>
          <Button variant="primary" onClick={handleConfirmar} disabled={!valido || isPending}>
            {isPending ? 'Creando...' : 'Crear personal'}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
