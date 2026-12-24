export const VAT_CONDITION_LABELS = {
  RESPONSABLE_INSCRIPTO: 'Responsable inscripto',
  MONOTRIBUTISTA: 'Monotributista',
  EXENTO: 'Exento',
  CONSUMIDOR_FINAL: 'Consumidor final',
  NO_ALCANZADO: 'No alcanzado',
};

export const VAT_CONDITION_OPTIONS = Object.entries(VAT_CONDITION_LABELS).map(([value, label]) => ({ value, label }));

export const BILLING_DOCUMENT_OPTIONS = [
  { value: 'CUIT', label: 'CUIT' },
  { value: 'CUIL', label: 'CUIL' },
  { value: 'DNI', label: 'DNI' },
];

export const LEGAL_NAME_MAX = 200;
export const DOCUMENT_NUMBER_MAX = 20;
export const FISCAL_ADDRESS_MAX = 300;
export const EMAIL_MAX = 254;
export const REASON_MAX = 300;

export const EMPTY_THIRD_PARTY = {
  legalName: '',
  documentType: 'CUIT',
  documentNumber: '',
  vatCondition: 'RESPONSABLE_INSCRIPTO',
  fiscalAddress: '',
  email: '',
};

const THIRD_PARTY_FIELDS = Object.keys(EMPTY_THIRD_PARTY);
const CUIT_WEIGHTS = [5, 4, 3, 2, 7, 6, 5, 4, 3, 2];
const CUIT_PREFIXES = ['20', '23', '24', '25', '26', '27', '30', '33', '34'];
const VAT_REQUIRING_CUIT = ['RESPONSABLE_INSCRIPTO', 'MONOTRIBUTISTA'];
const VAT_NOUNS = { RESPONSABLE_INSCRIPTO: 'Un responsable inscripto', MONOTRIBUTISTA: 'Un monotributista' };
const EMAIL_FORMAT = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const DNI_FORMAT = /^\d{7,8}$/;
const CHANGED = 'Modificado';
const UNCHANGED = 'Sin cambios';

export function stripDocumentNumber(value) {
  return String(value ?? '').replace(/[\s.-]/g, '');
}

export function isValidCuit(value) {
  const digits = stripDocumentNumber(value);
  if (!/^\d{11}$/.test(digits) || !CUIT_PREFIXES.includes(digits.slice(0, 2))) return false;
  const sum = CUIT_WEIGHTS.reduce((total, weight, index) => total + Number(digits[index]) * weight, 0);
  const remainder = sum % 11;
  if (remainder === 1) return false;
  const verifier = remainder === 0 ? 0 : 11 - remainder;
  return verifier === Number(digits[10]);
}

export function formatBillingDocument(documentType, documentNumber) {
  const digits = stripDocumentNumber(documentNumber);
  if (!digits) return '—';
  if ((documentType === 'CUIT' || documentType === 'CUIL') && digits.length === 11) {
    return `${documentType} ${digits.slice(0, 2)}-${digits.slice(2, 10)}-${digits.slice(10)}`;
  }
  if (documentType === 'DNI') {
    return `DNI ${digits.replace(/\B(?=(\d{3})+(?!\d))/g, '.')}`;
  }
  return `${documentType ?? ''} ${digits}`.trim();
}

export function draftFromRecipient(recipient) {
  if (!recipient || recipient.mode !== 'THIRD_PARTY') return { mode: 'SELF', ...EMPTY_THIRD_PARTY };
  return {
    mode: 'THIRD_PARTY',
    legalName: recipient.legalName ?? '',
    documentType: recipient.documentType ?? EMPTY_THIRD_PARTY.documentType,
    documentNumber: recipient.documentNumber ?? '',
    vatCondition: recipient.vatCondition ?? EMPTY_THIRD_PARTY.vatCondition,
    fiscalAddress: recipient.fiscalAddress ?? '',
    email: recipient.email ?? '',
  };
}

function normalizedField(field, value) {
  return field === 'documentNumber' ? stripDocumentNumber(value) : String(value ?? '').trim();
}

export function countDraftChanges(saved, draft) {
  if (draft.mode === 'SELF') return saved.mode === 'SELF' ? 0 : 1;
  const modeChange = saved.mode === draft.mode ? 0 : 1;
  const base = saved.mode === 'THIRD_PARTY' ? saved : EMPTY_THIRD_PARTY;
  const changedFields = THIRD_PARTY_FIELDS.filter((field) => normalizedField(field, base[field]) !== normalizedField(field, draft[field]));
  return modeChange + changedFields.length;
}

export function validateBillingDraft(draft) {
  if (draft.mode === 'SELF') return {};
  const errors = {};
  const required = (field, message) => {
    if (!String(draft[field] ?? '').trim()) errors[field] = { kind: 'required', message };
  };
  required('legalName', 'Ingresá la razón social o el nombre completo.');
  required('documentNumber', 'Ingresá el número de documento.');
  required('fiscalAddress', 'Ingresá el domicilio fiscal.');
  validateDocumentNumber(draft, errors);
  validateVatCondition(draft, errors);
  const email = draft.email.trim();
  if (email && !EMAIL_FORMAT.test(email)) errors.email = { kind: 'invalid', message: 'El correo no es válido.' };
  return errors;
}

function validateDocumentNumber(draft, errors) {
  if (errors.documentNumber) return;
  const isTaxId = draft.documentType === 'CUIT' || draft.documentType === 'CUIL';
  if (isTaxId && !isValidCuit(draft.documentNumber)) {
    errors.documentNumber = { kind: 'invalid', message: `El ${draft.documentType} no es válido. Revisá el último dígito.` };
  }
  if (!isTaxId && !DNI_FORMAT.test(stripDocumentNumber(draft.documentNumber))) {
    errors.documentNumber = { kind: 'invalid', message: 'El DNI tiene 7 u 8 números, sin puntos ni espacios.' };
  }
}

function validateVatCondition(draft, errors) {
  if (VAT_REQUIRING_CUIT.includes(draft.vatCondition) && draft.documentType !== 'CUIT') {
    errors.vatCondition = { kind: 'invalid', message: `${VAT_NOUNS[draft.vatCondition]} se factura con CUIT, no con ${draft.documentType}.` };
    return;
  }
  if (draft.documentType === 'DNI' && draft.vatCondition !== 'CONSUMIDOR_FINAL') {
    errors.vatCondition = { kind: 'invalid', message: 'El DNI solo se admite para consumidor final.' };
  }
}

export function toChangeRequest(draft, reason) {
  const trimmedReason = reason?.trim();
  const reasonPart = trimmedReason ? { reason: trimmedReason } : {};
  if (draft.mode === 'SELF') return { mode: 'SELF', ...reasonPart };
  return {
    mode: 'THIRD_PARTY',
    legalName: draft.legalName.trim(),
    documentType: draft.documentType,
    documentNumber: stripDocumentNumber(draft.documentNumber),
    vatCondition: draft.vatCondition,
    fiscalAddress: draft.fiscalAddress.trim(),
    email: draft.email.trim() || null,
    ...reasonPart,
  };
}

export function selfIdentityOf(person) {
  if (!person) return null;
  const legalName = [person.nombre, person.apellido].filter(Boolean).join(' ');
  return { legalName, documentType: 'DNI', documentNumber: person.dni };
}

function displayOf(values, identity) {
  if (values.mode !== 'THIRD_PARTY') {
    const self = identity ?? values;
    return {
      name: self.legalName ?? '—',
      document: formatBillingDocument(self.documentType ?? 'DNI', self.documentNumber),
      vat: VAT_CONDITION_LABELS.CONSUMIDOR_FINAL,
      address: null,
      email: null,
    };
  }
  return {
    name: values.legalName || '—',
    document: formatBillingDocument(values.documentType, values.documentNumber),
    vat: VAT_CONDITION_LABELS[values.vatCondition] ?? '—',
    address: values.fiscalAddress || null,
    email: values.email || null,
  };
}

export function describeRecipient(values, identity) {
  const { name, document, vat } = displayOf(values, identity);
  return [name, document, vat].join(' · ');
}

export function buildRecipientChangeRows(current, next, identity, { onlyChanged = false } = {}) {
  const today = displayOf(current, identity);
  const target = displayOf(next, identity);
  const definitions = [
    ['name', 'Se factura a', today.name, target.name],
    ['document', 'Documento', today.document, target.document],
    ['vat', 'Condición de IVA', today.vat, target.vat],
    ['address', 'Domicilio fiscal', today.address, target.address],
    ['email', 'Correo del comprobante', today.email, target.email],
  ];
  const rows = definitions.map(([key, label, before, after]) => {
    const unchanged = (before ?? '') === (after ?? '');
    return { key, label, today: before, next: after, unchanged, difference: unchanged ? UNCHANGED : CHANGED };
  });
  return onlyChanged ? rows.filter((row) => !row.unchanged) : rows;
}

export function describeRecipientChange(change, identity) {
  const { previous, current } = change;
  if (previous.mode !== current.mode) {
    return [{ key: 'mode', what: 'Se factura a', before: describeRecipient(previous, identity), after: describeRecipient(current, identity) }];
  }
  if (current.mode === 'SELF') return [];
  const before = displayOf(previous, identity);
  const after = displayOf(current, identity);
  const fields = [
    ['name', 'Razón social', before.name, after.name],
    ['document', 'Documento', before.document, after.document],
    ['vat', 'Condición frente al IVA', before.vat, after.vat],
    ['address', 'Domicilio fiscal', before.address, after.address],
    ['email', 'Correo del comprobante', before.email, after.email],
  ];
  return fields
    .filter(([, , from, to]) => (from ?? '') !== (to ?? ''))
    .map(([key, what, from, to]) => ({ key, what, before: from ?? '—', after: to ?? '—' }));
}

export function formatChangeMoment(value) {
  const [date, time = ''] = String(value).split('T');
  const [year, month, day] = date.split('-');
  return `${day}/${month}/${year} ${time.slice(0, 5)}`.trim();
}

export function buildHistoryRows(changes, identity, studentPersonId) {
  return changes.flatMap((change) =>
    describeRecipientChange(change, identity).map((entry) => ({
      id: `${change.id}-${entry.key}`,
      changedAt: formatChangeMoment(change.changedAt),
      changedBy: `${change.changedByName ?? 'Usuario'}${change.changedByPersonId === studentPersonId ? ' (alumno)' : ''}`,
      what: entry.what,
      before: entry.before,
      after: entry.after,
      reason: change.reason,
    })),
  );
}
