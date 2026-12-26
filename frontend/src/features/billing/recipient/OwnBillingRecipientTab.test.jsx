import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { errorBody } from '@/test/fixtures/errors';
import { thirdPartyBillingRecipient } from '@/test/mocks/billingRecipientHandlers';
import { Toaster } from '@/components/ui/toaster';
import { toast } from '@/components/ui/toast-store';
import { OwnBillingRecipientTab } from './OwnBillingRecipientTab';

vi.mock('@/hooks/useActiveRole', () => ({ useActiveRole: () => ({ roleBase: 'alumno' }) }));

const API = 'http://localhost:8080';
const person = { nombre: 'Ana', apellido: 'Pérez', dni: '30111222' };

function renderTab() {
  toast.dismiss();
  return renderWithProviders(
    <>
      <OwnBillingRecipientTab person={person} />
      <Toaster />
    </>,
  );
}

async function chooseThirdParty(user) {
  await user.click(await screen.findByRole('radio', { name: /Otra persona o empresa/ }));
}

async function fillThirdParty(user, { documentNumber = '30123456781', address = 'Av. Corrientes 1234, CABA' } = {}) {
  await user.type(screen.getByLabelText('Razón social o nombre completo'), 'Pérez y Asociados SRL');
  await user.type(screen.getByLabelText('Número'), documentNumber);
  await user.type(screen.getByLabelText('Domicilio fiscal'), address);
}

describe('OwnBillingRecipientTab', () => {
  it('given no third party loaded, when it opens, then offers myself with my DNI and nothing to apply', async () => {
    renderTab();

    expect(await screen.findByRole('radio', { name: /Yo, con mi DNI/ })).toBeChecked();
    expect(screen.getByText('Ana Pérez · DNI 30.111.222 · Consumidor final')).toBeInTheDocument();
    expect(screen.getByText('Sin cambios por aplicar')).toBeInTheDocument();
    expect(screen.queryByLabelText('Razón social o nombre completo')).not.toBeInTheDocument();
  });

  it('given I pick another person, when the form opens, then shows the authorization warning and the fiscal fields', async () => {
    const user = userEvent.setup();
    renderTab();

    await chooseThirdParty(user);

    expect(screen.getByText('Cargá solo datos de quien te autorizó')).toBeInTheDocument();
    expect(screen.getByLabelText('Condición frente al IVA')).toBeInTheDocument();
    expect(screen.getByLabelText(/Correo para enviar el comprobante/)).toBeInTheDocument();
  });

  it('given I pick another person, when the form opens, then the email hint says debt notices keep reaching me', async () => {
    const user = userEvent.setup();
    renderTab();

    await chooseThirdParty(user);

    expect(screen.getByText('Los avisos de deuda siguen llegando solo a vos.')).toBeInTheDocument();
  });

  it('given the tab is loaded, when it opens, then the question and options sit inside a card', async () => {
    renderTab();

    const question = await screen.findByText('¿A nombre de quién se factura?');

    expect(question.closest('[class*="rounded-card"]')).not.toBeNull();
  });

  it('given a CUIT with a wrong verifier digit, when I review, then the field says what to fix and no dialog opens', async () => {
    const user = userEvent.setup();
    renderTab();
    await chooseThirdParty(user);

    await fillThirdParty(user, { documentNumber: '30123456782' });
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));

    expect(screen.getByText('El CUIT no es válido. Revisá el último dígito.')).toBeInTheDocument();
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });

  it('given a responsable inscripto with DNI, when I pick the DNI, then asks for a CUIT', async () => {
    const user = userEvent.setup();
    renderTab();
    await chooseThirdParty(user);

    await user.selectOptions(screen.getByLabelText('Tipo de documento'), 'DNI');

    expect(screen.getByText('Un responsable inscripto se factura con CUIT, no con DNI.')).toBeInTheDocument();
  });

  it('given required fields left blank, when I review, then each one is reported', async () => {
    const user = userEvent.setup();
    renderTab();
    await chooseThirdParty(user);

    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));

    expect(screen.getByText('Ingresá la razón social o el nombre completo.')).toBeInTheDocument();
    expect(screen.getByText('Ingresá el domicilio fiscal.')).toBeInTheDocument();
  });

  it('given a valid third party, when I review and confirm, then sends it and tells me it was saved', async () => {
    let sentBody;
    server.use(
      http.put(`${API}/me/billing-recipient`, async ({ request }) => {
        sentBody = await request.json();
        return HttpResponse.json(thirdPartyBillingRecipient());
      }),
    );
    const user = userEvent.setup();
    renderTab();
    await chooseThirdParty(user);
    await fillThirdParty(user);

    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));
    const dialog = await screen.findByRole('dialog', { name: 'Revisá antes de guardar' });
    expect(within(dialog).getByText('Confirmás que tenés autorización de esa persona o empresa para cargar sus datos.')).toBeInTheDocument();
    expect(within(dialog).getByText('Pérez y Asociados SRL')).toBeInTheDocument();
    await user.click(within(dialog).getByRole('button', { name: 'Confirmar y guardar' }));

    expect(await screen.findByText('Datos de facturación guardados. Se aplican a tus próximos pagos.')).toBeInTheDocument();
    expect(sentBody).toMatchObject({ mode: 'THIRD_PARTY', legalName: 'Pérez y Asociados SRL', documentType: 'CUIT', documentNumber: '30123456781', vatCondition: 'RESPONSABLE_INSCRIPTO' });
    expect(sentBody.email).toBeNull();
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
    expect(screen.getByText('Sin cambios por aplicar')).toBeInTheDocument();
  });

  it('given a third party already loaded, when I go back to myself and review, then the dialog warns the data stays in the history', async () => {
    server.use(http.get(`${API}/me/billing-recipient`, () => HttpResponse.json(thirdPartyBillingRecipient())));
    let sentBody;
    server.use(
      http.put(`${API}/me/billing-recipient`, async ({ request }) => {
        sentBody = await request.json();
        return HttpResponse.json({ mode: 'SELF', legalName: 'Ana Pérez', documentType: 'DNI', documentNumber: '30111222', vatCondition: null, fiscalAddress: null, email: null });
      }),
    );
    const user = userEvent.setup();
    renderTab();

    expect(await screen.findByText(/Tus próximos pagos se facturan a/)).toBeInTheDocument();
    await user.click(screen.getByRole('radio', { name: /Yo, con mi DNI/ }));
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));

    const dialog = await screen.findByRole('dialog', { name: 'Revisá antes de guardar' });
    expect(within(dialog).getByText(/quedan en el historial que ve la administración/)).toBeInTheDocument();
    await user.click(within(dialog).getByRole('button', { name: 'Confirmar y guardar' }));
    await waitFor(() => expect(sentBody).toEqual({ mode: 'SELF' }));
  });

  it('given the server says I am a minor, when I confirm, then switches to the read-only view', async () => {
    server.use(
      http.put(`${API}/me/billing-recipient`, () =>
        HttpResponse.json(errorBody('BILLING_RECIPIENT_MINOR_NOT_ALLOWED'), { status: 422 }),
      ),
    );
    const user = userEvent.setup();
    renderTab();
    await chooseThirdParty(user);
    await fillThirdParty(user);
    await user.click(screen.getByRole('button', { name: 'Revisar cambios' }));

    await user.click(await screen.findByRole('button', { name: 'Confirmar y guardar' }));

    expect(await screen.findByText('Los datos de facturación los carga la administración')).toBeInTheDocument();
    expect(screen.queryByRole('radio')).not.toBeInTheDocument();
  });

  it('given the data fails to load, when it opens, then offers to retry', async () => {
    server.use(http.get(`${API}/me/billing-recipient`, () => HttpResponse.json(errorBody('INTERNAL_ERROR'), { status: 500 })));
    renderTab();

    expect(await screen.findByText('No pudimos cargar tus datos de facturación')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Reintentar' })).toBeInTheDocument();
  });
});
