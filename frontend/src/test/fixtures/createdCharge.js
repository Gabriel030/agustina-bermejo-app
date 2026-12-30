import { invoiceFixture } from '@/test/fixtures/invoices';

export function createdChargeResponse() {
  const invoice = invoiceFixture({ invoiceType: 'ADMINISTRATIVE_FEE' });
  delete invoice.pendingAuthorizations;
  return {
    ...invoice,
    lines: [],
    creditNotes: [],
    description: 'Duplicado de libreta',
    examBoardRegistrationId: 1,
    productRef: { type: 'PROGRAM', catalogId: 3, enrollmentId: 9 },
    studentDni: '40000000',
    studentId: 4,
    subjectId: 1,
    paymentDate: '2027-01-20T10:00:00',
    paymentMethod: 'CASH',
  };
}
