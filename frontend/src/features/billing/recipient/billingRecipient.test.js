import { describe, expect, it } from 'vitest';
import {
  buildRecipientChangeRows,
  countDraftChanges,
  describeRecipientChange,
  draftFromRecipient,
  formatBillingDocument,
  isValidCuit,
  toChangeRequest,
  validateBillingDraft,
} from './billingRecipient';

const identity = { legalName: 'Ana Pérez', documentType: 'DNI', documentNumber: '30111222' };
const thirdParty = {
  mode: 'THIRD_PARTY',
  legalName: 'Pérez y Asociados SRL',
  documentType: 'CUIT',
  documentNumber: '20123456786',
  vatCondition: 'RESPONSABLE_INSCRIPTO',
  fiscalAddress: 'Av. Corrientes 1234, CABA',
  email: null,
};
const self = { mode: 'SELF', legalName: 'Ana Pérez', documentType: 'DNI', documentNumber: '30111222', vatCondition: null };

describe('isValidCuit', () => {
  it('given a CUIT with a correct verifier digit, when validated with or without hyphens, then accepts it', () => {
    expect(isValidCuit('20123456786')).toBe(true);
    expect(isValidCuit('20-12345678-6')).toBe(true);
  });

  it('given the same CUIT with one digit changed, when validated, then rejects it', () => {
    expect(isValidCuit('20123456787')).toBe(false);
  });

  it('given 10 or 12 digits or an unknown prefix, when validated, then rejects it', () => {
    expect(isValidCuit('2012345678')).toBe(false);
    expect(isValidCuit('201234567860')).toBe(false);
    expect(isValidCuit('99123456786')).toBe(false);
  });
});

describe('validateBillingDraft', () => {
  const draft = (overrides) => ({ ...draftFromRecipient(thirdParty), ...overrides });

  it('given the SELF mode, when validated, then there are no errors', () => {
    expect(validateBillingDraft(draftFromRecipient(self))).toEqual({});
  });

  it('given a complete third party, when validated, then there are no errors', () => {
    expect(validateBillingDraft(draft({}))).toEqual({});
  });

  it('given a CUIT with a wrong verifier digit, when validated, then the number is invalid', () => {
    const errors = validateBillingDraft(draft({ documentNumber: '20123456787' }));
    expect(errors.documentNumber).toEqual({ kind: 'invalid', message: 'El CUIT no es válido. Revisá el último dígito.' });
  });

  it('given a responsable inscripto with DNI, when validated, then asks for a CUIT', () => {
    const errors = validateBillingDraft(draft({ documentType: 'DNI', documentNumber: '34512908' }));
    expect(errors.vatCondition.message).toBe('Un responsable inscripto se factura con CUIT, no con DNI.');
  });

  it('given a DNI with exento, when validated, then only consumidor final is accepted', () => {
    const errors = validateBillingDraft(draft({ documentType: 'DNI', documentNumber: '34512908', vatCondition: 'EXENTO' }));
    expect(errors.vatCondition.message).toBe('El DNI solo se admite para consumidor final.');
  });

  it('given a blank third party, when validated, then the required fields are reported', () => {
    const errors = validateBillingDraft({ ...draftFromRecipient(null), mode: 'THIRD_PARTY' });
    expect(Object.keys(errors).sort()).toEqual(['documentNumber', 'fiscalAddress', 'legalName']);
    expect(errors.legalName.kind).toBe('required');
  });
});

describe('countDraftChanges', () => {
  it('given an untouched draft, when counted, then there are no changes', () => {
    expect(countDraftChanges(draftFromRecipient(self), draftFromRecipient(self))).toBe(0);
  });

  it('given SELF switched to a filled third party, when counted, then adds the mode and each field that differs from the defaults', () => {
    const saved = draftFromRecipient(self);
    const next = { ...draftFromRecipient(thirdParty), mode: 'THIRD_PARTY' };
    expect(countDraftChanges(saved, next)).toBe(4);
  });

  it('given a third party going back to SELF, when counted, then it is one change', () => {
    expect(countDraftChanges(draftFromRecipient(thirdParty), draftFromRecipient(self))).toBe(1);
  });

  it('given only the CUIT written with hyphens, when counted, then it is not a change', () => {
    const saved = draftFromRecipient(thirdParty);
    expect(countDraftChanges(saved, { ...saved, documentNumber: '20-12345678-6' })).toBe(0);
  });
});

describe('toChangeRequest', () => {
  it('given SELF, when built, then sends only the mode', () => {
    expect(toChangeRequest(draftFromRecipient(self))).toEqual({ mode: 'SELF' });
  });

  it('given a third party with blank email and a reason, when built, then trims and nulls the email', () => {
    const request = toChangeRequest({ ...draftFromRecipient(thirdParty), documentNumber: '20-12345678-6', email: ' ' }, ' typo ');
    expect(request).toEqual({
      mode: 'THIRD_PARTY',
      legalName: 'Pérez y Asociados SRL',
      documentType: 'CUIT',
      documentNumber: '20123456786',
      vatCondition: 'RESPONSABLE_INSCRIPTO',
      fiscalAddress: 'Av. Corrientes 1234, CABA',
      email: null,
      reason: 'typo',
    });
  });
});

describe('formatBillingDocument', () => {
  it('given each document type, when formatted, then uses its usual separators', () => {
    expect(formatBillingDocument('CUIT', '20123456786')).toBe('CUIT 20-12345678-6');
    expect(formatBillingDocument('DNI', '34512908')).toBe('DNI 34.512.908');
  });
});

describe('buildRecipientChangeRows', () => {
  it('given only the address changed, when built, then marks one row as modified and the rest unchanged', () => {
    const next = { ...draftFromRecipient(thirdParty), fiscalAddress: 'Av. Colón 1250, Córdoba' };
    const rows = buildRecipientChangeRows(thirdParty, next, identity);
    expect(rows.filter((row) => !row.unchanged).map((row) => row.label)).toEqual(['Domicilio fiscal']);
    expect(buildRecipientChangeRows(thirdParty, next, identity, { onlyChanged: true })).toHaveLength(1);
  });

  it('given a return to SELF, when built, then the new column shows the student identity', () => {
    const rows = buildRecipientChangeRows(thirdParty, draftFromRecipient(self), identity);
    expect(rows.find((row) => row.key === 'document').next).toBe('DNI 30.111.222');
  });
});

describe('describeRecipientChange', () => {
  it('given a mode switch, when described, then gives one row with both recipients', () => {
    const rows = describeRecipientChange({ previous: self, current: thirdParty }, identity);
    expect(rows).toEqual([
      {
        key: 'mode',
        what: 'Se factura a',
        before: 'Ana Pérez · DNI 30.111.222 · Consumidor final',
        after: 'Pérez y Asociados SRL · CUIT 20-12345678-6 · Responsable inscripto',
      },
    ]);
  });

  it('given a changed address on the same third party, when described, then gives that field only', () => {
    const rows = describeRecipientChange({ previous: thirdParty, current: { ...thirdParty, fiscalAddress: 'Otra 1' } }, identity);
    expect(rows).toEqual([{ key: 'address', what: 'Domicilio fiscal', before: 'Av. Corrientes 1234, CABA', after: 'Otra 1' }]);
  });
});
