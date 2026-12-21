import { describe, expect, it } from 'vitest';
import {
  assignableOptions,
  countTypes,
  describeAssignmentEffect,
  describeWeight,
  filterTypes,
  parseWeight,
  presetKeyOf,
  validateCustomWeight,
  validateReinstatementCap,
  validateReinstatementReason,
  validateTypeName,
  weightOfDraft,
} from './absenceTypes';

const types = [
  { id: 1, name: 'Injustificada', weight: 1, active: true },
  { id: 2, name: 'Enfermedad', weight: 0.5, active: true },
  { id: 3, name: 'Paro de transporte', weight: 0, active: false },
];

describe('absence types', () => {
  it('describes the three shortcuts by name and any other value by its number', () => {
    expect(describeWeight(0)).toBe('No cuenta');
    expect(describeWeight(0.5)).toBe('Media falta');
    expect(describeWeight(1)).toBe('Falta completa');
    expect(describeWeight(0.25)).toBe('0,25 de falta');
  });

  it('parses weights with a comma or a dot and rejects values out of range', () => {
    expect(parseWeight('0,75')).toBe(0.75);
    expect(parseWeight('0.5')).toBe(0.5);
    expect(parseWeight('1,5')).toBeNull();
    expect(parseWeight('0,255')).toBeNull();
    expect(parseWeight('')).toBeNull();
    expect(validateCustomWeight('abc')).toMatch(/entre 0 y 1/);
    expect(validateCustomWeight('0,3')).toBeNull();
  });

  it('maps a saved weight back to its shortcut or to other', () => {
    expect(presetKeyOf(0.5)).toBe('half');
    expect(presetKeyOf(0.3)).toBe('other');
    expect(weightOfDraft('full', '')).toBe(1);
    expect(weightOfDraft('other', '0,3')).toBe(0.3);
  });

  it('requires a name of at most 80 characters', () => {
    expect(validateTypeName('   ')).toMatch(/nombre/);
    expect(validateTypeName('a'.repeat(81))).toMatch(/80/);
    expect(validateTypeName('Enfermedad')).toBeNull();
  });

  it('filters and counts types by state', () => {
    expect(countTypes(types)).toEqual({ all: 3, active: 2, inactive: 1 });
    expect(filterTypes(types, 'active').map((type) => type.id)).toEqual([1, 2]);
    expect(filterTypes(types, 'inactive').map((type) => type.id)).toEqual([3]);
    expect(filterTypes(types, 'all')).toHaveLength(3);
  });

  it('offers only active types plus the deactivated one already assigned', () => {
    expect(assignableOptions(types, null).map((option) => option.id)).toEqual([1, 2]);
    const withCurrent = assignableOptions(types, 3);
    expect(withCurrent.map((option) => option.id)).toEqual([1, 2, 3]);
    expect(withCurrent.at(-1).disabled).toBe(true);
  });

  it('explains the effect of each assignment in plain language', () => {
    expect(describeAssignmentEffect(types, null)).toMatch(/falta completa/);
    expect(describeAssignmentEffect(types, 2)).toMatch(/0,5 de falta/);
    expect(describeAssignmentEffect(types, 3)).toMatch(/no suma/);
  });

  it('validates the reinstatement cap and reason', () => {
    expect(validateReinstatementCap('0')).toMatch(/entero/);
    expect(validateReinstatementCap('1,5')).toMatch(/entero/);
    expect(validateReinstatementCap('2')).toBeNull();
    expect(validateReinstatementReason('  ')).toMatch(/motivo/);
    expect(validateReinstatementReason('x'.repeat(501))).toMatch(/500/);
    expect(validateReinstatementReason('Certificado médico')).toBeNull();
  });
});
