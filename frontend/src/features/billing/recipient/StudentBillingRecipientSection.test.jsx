import { describe, expect, it } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { myModulesFixture } from '@/test/fixtures/myModules';
import { billingRecipientChange, selfBillingRecipient, thirdPartyBillingRecipient } from '@/test/mocks/billingRecipientHandlers';
import { Toaster } from '@/components/ui/toaster';
import { useMyModules } from '@/hooks/useMyModules';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { toast } from '@/components/ui/toast-store';
import { StudentBillingRecipientSection } from './StudentBillingRecipientSection';

const API = 'http://localhost:8080';
const student = { id: 9, nombre: 'Ana', apellido: 'Pérez', dni: '30111222', minor: false };

function grantPermissions(codes = ['billing.manage_any_billing_recipient']) {
  server.use(http.get(`${API}/me/permissions`, () => HttpResponse.json({ permissionCodes: codes })));
}

function mockRecipient(recipient, history = []) {
  server.use(
    http.get(`${API}/students/9/billing-recipient`, () => HttpResponse.json(recipient)),
    http.get(`${API}/students/9/billing-recipient/history`, () => HttpResponse.json(history)),
  );
}

function renderSection(props = {}) {
  toast.dismiss();
  return renderWithProviders(
    <>
      <StudentBillingRecipientSection studentId={9} student={student} {...props} />
      <Toaster />
    </>,
  );
}

function AccessProbe() {
  const { permissionCodes } = useMyPermissions();
  const { billingMode } = useMyModules();
  return permissionCodes && billingMode ? <span>Acceso resuelto</span> : null;
}

function renderGatedSection() {
  return renderWithProviders(
    <>
      <AccessProbe />
      <StudentBillingRecipientSection studentId={9} student={student} />
    </>,
  );
}

describe('StudentBillingRecipientSection', () => {
  it('given staff without the billing permission, when it renders, then shows nothing and does not ask for the data', async () => {
    grantPermissions(['attendance.read_section']);
    let requested = false;
    server.use(http.get(`${API}/students/9/billing-recipient`, () => {
      requested = true;
      return HttpResponse.json(selfBillingRecipient());
    }));

    renderGatedSection();

    await screen.findByText('Acceso resuelto');
    expect(screen.queryByText('Datos de facturación')).not.toBeInTheDocument();
    expect(requested).toBe(false);
  });

  it('given billing is off, when it renders, then shows nothing', async () => {
    grantPermissions();
    server.use(http.get(`${API}/me/modules`, () => HttpResponse.json(myModulesFixture('OFF'))));

    renderGatedSection();

    await screen.findByText('Acceso resuelto');
    expect(screen.queryByText('Datos de facturación')).not.toBeInTheDocument();
  });

  it('given no own loading, when it renders, then shows the default recipient and an empty history', async () => {
    grantPermissions();
    mockRecipient(selfBillingRecipient());
    renderSection();

    expect(await screen.findByText('Por defecto')).toBeInTheDocument();
    expect(screen.getByText('DNI 30.111.222')).toBeInTheDocument();
    expect(screen.getByText('Sin cambios: se usan los datos del legajo.')).toBeInTheDocument();
    expect(await screen.findByText('Todavía no hay cambios')).toBeInTheDocument();
  });

  it('given a third party and a history, when it renders, then shows the data, who changed it last and each change', async () => {
    grantPermissions();
    mockRecipient(thirdPartyBillingRecipient(), [
      billingRecipientChange({ id: 2, changedByName: 'Marina Quiroga', changedByPersonId: 3, reason: 'Pedido por mail', previous: thirdPartyBillingRecipient({ fiscalAddress: 'Av. Colón 1205' }), current: thirdPartyBillingRecipient({ fiscalAddress: 'Av. Colón 1250' }) }),
      billingRecipientChange({ id: 1, changedByName: 'Ana Pérez', changedByPersonId: 9 }),
    ]);
    renderSection();

    expect(await screen.findByText('Tercero')).toBeInTheDocument();
    expect(screen.getByText('CUIT 30-12345678-1')).toBeInTheDocument();
    expect(screen.getByText('Av. Corrientes 1234, CABA')).toBeInTheDocument();
    expect(screen.getByText('01/12/2026 · Marina Quiroga')).toBeInTheDocument();
    expect(await screen.findByText('Pedido por mail')).toBeInTheDocument();
    expect(screen.getByText('Ana Pérez (alumno)')).toBeInTheDocument();
    expect(screen.getAllByText('Av. Colón 1250').length).toBeGreaterThan(0);
  });

  it('given a minor student, when it renders, then says that only the administration loads these data', async () => {
    grantPermissions();
    mockRecipient(selfBillingRecipient());
    renderSection({ student: { ...student, minor: true } });

    expect(await screen.findByText('Alumno menor de edad')).toBeInTheDocument();
  });

  it('given the data fails to load, when it renders, then offers to retry', async () => {
    grantPermissions();
    server.use(http.get(`${API}/students/9/billing-recipient`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })));
    renderSection();

    expect(await screen.findByText('No pudimos cargar los datos de facturación')).toBeInTheDocument();
  });

  it('given a third party, when staff edits the address and confirms with a reason, then sends the change and closes', async () => {
    grantPermissions();
    mockRecipient(thirdPartyBillingRecipient());
    let sentBody;
    server.use(
      http.put(`${API}/students/9/billing-recipient`, async ({ request }) => {
        sentBody = await request.json();
        return HttpResponse.json(thirdPartyBillingRecipient({ fiscalAddress: 'Av. Corrientes 1250, CABA' }));
      }),
    );
    const user = userEvent.setup();
    renderSection();

    await user.click(await screen.findByRole('button', { name: 'Editar datos' }));
    const sheet = await screen.findByRole('dialog', { name: 'Editar datos de facturación' });
    expect(within(sheet).getByText('Ana Pérez · DNI 30111222')).toBeInTheDocument();
    expect(within(sheet).getByText('Los avisos de deuda siguen llegando solo al alumno.')).toBeInTheDocument();
    const address = within(sheet).getByLabelText('Domicilio fiscal');
    await user.clear(address);
    await user.type(address, 'Av. Corrientes 1250, CABA');
    await user.click(within(sheet).getByRole('button', { name: 'Revisar cambios' }));

    expect(await within(sheet).findByText('Modificado')).toBeInTheDocument();
    expect(within(sheet).getAllByText('Sin cambios').length).toBeGreaterThan(0);
    await user.type(within(sheet).getByLabelText(/Motivo del cambio/), 'Error de tipeo');
    await user.click(within(sheet).getByRole('button', { name: 'Confirmar y guardar' }));

    expect(await screen.findByText(/Datos de facturación actualizados/)).toBeInTheDocument();
    expect(sentBody).toMatchObject({ mode: 'THIRD_PARTY', fiscalAddress: 'Av. Corrientes 1250, CABA', reason: 'Error de tipeo' });
    await waitFor(() => expect(screen.queryByRole('dialog', { name: 'Editar datos de facturación' })).not.toBeInTheDocument());
  });

  it('given the server rejects the change, when staff confirms, then shows the domain message and keeps the sheet', async () => {
    grantPermissions();
    mockRecipient(selfBillingRecipient());
    server.use(
      http.put(`${API}/students/9/billing-recipient`, () => HttpResponse.json(errorBody('INVALID_CUIT'), { status: 400 })),
    );
    const user = userEvent.setup();
    renderSection();

    await user.click(await screen.findByRole('button', { name: 'Editar datos' }));
    const sheet = await screen.findByRole('dialog', { name: 'Editar datos de facturación' });
    await user.click(within(sheet).getByRole('radio', { name: /Otra persona o empresa/ }));
    await user.type(within(sheet).getByLabelText('Razón social o nombre completo'), 'Pérez y Asociados SRL');
    await user.type(within(sheet).getByLabelText('Número'), '30123456781');
    await user.type(within(sheet).getByLabelText('Domicilio fiscal'), 'Av. Corrientes 1234');
    await user.click(within(sheet).getByRole('button', { name: 'Revisar cambios' }));
    await user.click(await within(sheet).findByRole('button', { name: 'Confirmar y guardar' }));

    expect(await within(sheet).findByText('El CUIT no es válido.')).toBeInTheDocument();
    expect(sheet).toBeInTheDocument();
  });
});
