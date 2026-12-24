import { http, HttpResponse } from 'msw';

const API = 'http://localhost:8080';

export const selfBillingRecipient = (overrides = {}) => ({
  mode: 'SELF',
  legalName: 'Ana Pérez',
  documentType: 'DNI',
  documentNumber: '30111222',
  vatCondition: null,
  fiscalAddress: null,
  email: null,
  ...overrides,
});

export const thirdPartyBillingRecipient = (overrides = {}) => ({
  mode: 'THIRD_PARTY',
  legalName: 'Pérez y Asociados SRL',
  documentType: 'CUIT',
  documentNumber: '30123456781',
  vatCondition: 'RESPONSABLE_INSCRIPTO',
  fiscalAddress: 'Av. Corrientes 1234, CABA',
  email: 'facturacion@perez.example',
  ...overrides,
});

export const billingRecipientChange = (overrides = {}) => ({
  id: 1,
  changedAt: '2026-12-01T10:15:00',
  changedByPersonId: 7,
  changedByName: 'Ana Pérez',
  reason: null,
  previous: selfBillingRecipient(),
  current: thirdPartyBillingRecipient(),
  ...overrides,
});

const echoRequest = async ({ request }) => {
  const body = await request.json().catch(() => ({ mode: 'SELF' }));
  if (body.mode === 'SELF') {
    return HttpResponse.json(selfBillingRecipient());
  }
  return HttpResponse.json({
    mode: body.mode,
    legalName: body.legalName ?? null,
    documentType: body.documentType ?? null,
    documentNumber: body.documentNumber ?? null,
    vatCondition: body.vatCondition ?? null,
    fiscalAddress: body.fiscalAddress ?? null,
    email: body.email ?? null,
  });
};

export const billingRecipientHandlers = [
  http.get(`${API}/me/billing-recipient`, () => HttpResponse.json(selfBillingRecipient())),
  http.put(`${API}/me/billing-recipient`, echoRequest),
  http.get(`${API}/students/:id/billing-recipient`, () => HttpResponse.json(selfBillingRecipient())),
  http.put(`${API}/students/:id/billing-recipient`, echoRequest),
  http.get(`${API}/students/:id/billing-recipient/history`, () => HttpResponse.json([billingRecipientChange()])),
];
