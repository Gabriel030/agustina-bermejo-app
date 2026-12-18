import { describe, expect, it } from 'vitest';
import { signatoryComparisonRows, signatoryIdOf } from '@/features/reports/lib/reportSignatories';

const signers = [
  { id: 1, name: 'María Quiroga', role: 'Representante legal', hasSignature: true },
  { id: 2, name: 'Pablo Ledesma', role: 'Director', hasSignature: false },
];
const candidates = [...signers, { id: 3, name: 'Julia Sosa', role: 'Subdirectora', hasSignature: true }];

describe('report signatories', () => {
  it('reads an empty select as no signatory', () => {
    expect(signatoryIdOf('')).toBeNull();
    expect(signatoryIdOf('7')).toBe(7);
  });

  it('marks only the signatory positions that changed', () => {
    const [first, second] = signatoryComparisonRows({ signers, firstId: 1, secondId: 3, candidates });

    expect(first).toMatchObject({ label: 'Primer firmante', difference: 'Sin cambios', unchanged: true });
    expect(second).toMatchObject({
      label: 'Segundo firmante',
      today: 'Pablo Ledesma · Director',
      next: 'Julia Sosa · Subdirectora',
      difference: 'Cambia',
      unchanged: false,
    });
  });
});
