import { describe, expect, it, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import { PermissionCell } from './PermissionCell';

function renderCell(permission) {
  render(<PermissionCell permission={permission} role="PRECEPTOR" granted={false} changed={false} editable onToggle={vi.fn()} />);
}

describe('PermissionCell', () => {
  it('shows a permission fixed to the ADMIN without a checkbox', () => {
    renderCell({ code: 'billing.decide_authorization_request', description: 'Decidir solicitudes', fixedToDirector: true, directorIrrevocable: false, sensitive: true, kind: 'CHANGE' });
    expect(screen.queryByRole('checkbox')).toBeNull();
    expect(screen.getByRole('img', { name: /exclusivo del ADMIN/ })).toBeInTheDocument();
  });

  it('keeps the checkbox for a delegable permission', () => {
    renderCell({ code: 'announcement.create', description: 'Crear avisos', fixedToDirector: false, directorIrrevocable: false, sensitive: false, kind: 'CHANGE' });
    expect(screen.getByRole('checkbox')).toBeInTheDocument();
  });

  it('locks the ADMIN cell of a permission fixed to the ADMIN', () => {
    render(<PermissionCell permission={{ code: 'billing.run_billing', description: 'Ejecutar corrida', fixedToDirector: true, directorIrrevocable: false, sensitive: true, kind: 'CHANGE' }} role="DIRECTOR" granted changed={false} editable onToggle={vi.fn()} />);
    expect(screen.queryByRole('checkbox')).toBeNull();
    expect(screen.getByRole('img', { name: /no se le puede quitar al ADMIN/ })).toBeInTheDocument();
  });


  it('locks the ADMIN cell of an irrevocable permission that is still delegable', () => {
    render(<PermissionCell permission={{ code: 'billing.read_prices', description: 'Ver precios', fixedToDirector: false, directorIrrevocable: true, sensitive: false, kind: 'CHANGE' }} role="DIRECTOR" granted changed={false} editable onToggle={vi.fn()} />);
    expect(screen.queryByRole('checkbox')).toBeNull();
    expect(screen.getByRole('img', { name: /no se le puede quitar al ADMIN/ })).toBeInTheDocument();
  });

  it('lets the ADMIN cell be toggled like any other role for an ordinary permission', async () => {
    const onToggle = vi.fn();
    render(<PermissionCell permission={{ code: 'attendance.record', description: 'Tomar asistencia', fixedToDirector: false, directorIrrevocable: false, sensitive: false, kind: 'CHANGE' }} role="DIRECTOR" granted changed={false} editable onToggle={onToggle} />);
    const checkbox = screen.getByRole('checkbox');
    expect(checkbox).toHaveAttribute('aria-checked', 'true');
    checkbox.click();
    expect(onToggle).toHaveBeenCalledWith('DIRECTOR', 'attendance.record');
  });
});
