import { describe, expect, it } from 'vitest';
import { buildAccountStatementPage, accountStatementStudents } from '@/test/mocks/accountStatementHandlers';

const page = (query = '') => buildAccountStatementPage(new URLSearchParams(query));

describe('account statement mock', () => {
  it('reproduces the demo totals', () => {
    const result = page();
    expect(result.counts).toEqual({ all: 55, blocked: 2, overdue: 6, upToDate: 49 });
    expect(result.totalElements).toBe(55);
    expect(accountStatementStudents).toHaveLength(55);
  });

  it('orders by standing putting blocked students first', () => {
    const result = page();
    expect(result.items.slice(0, 2).map((item) => item.standing)).toEqual(['BLOCKED', 'BLOCKED']);
    expect(result.items[0].fullName).toBe('Cabral, Romina');
    expect(result.items).toHaveLength(10);
  });

  it('keeps blocked students inside the overdue filter and leaves counts untouched', () => {
    const overdue = page('status=OVERDUE&size=100');
    expect(overdue.totalElements).toBe(6);
    expect(overdue.items.filter((item) => item.standing === 'BLOCKED')).toHaveLength(2);
    expect(overdue.counts.all).toBe(55);
    expect(page('status=BLOCKED').totalElements).toBe(2);
    expect(page('status=UP_TO_DATE').totalElements).toBe(49);
  });

  it('searches ignoring accents and case by name, file and dni', () => {
    expect(page('search=NUNEZ').items.map((item) => item.fullName)).toEqual(['Núñez, Paula']);
    expect(page('search=l-0412').items.map((item) => item.studentId)).toEqual([101]);
    expect(page('search=32333444').items.map((item) => item.studentId)).toEqual([103]);
  });

  it('filters by career and lists the career facet', () => {
    const result = page('career=Seguridad e Higiene&size=100');
    expect(result.items.every((item) => item.careerName === 'Seguridad e Higiene')).toBe(true);
    expect(result.careers).toContain('Marketing Digital');
  });

  it('sorts and paginates', () => {
    const byDebt = page('sortBy=DEBT&sortDir=DESC');
    expect(byDebt.items[0].overdueDebt.amount).toBe('186000.00');
    const second = page('page=1&size=10');
    expect(second.page).toBe(1);
    expect(second.items[0].studentId).not.toBe(page().items[0].studentId);
    expect(page('sortBy=LAST_PAYMENT&sortDir=ASC&size=100').items.at(-1).lastPaymentDate).not.toBeUndefined();
  });

  it('rejects invalid enum values', () => {
    expect(page('status=NOPE')).toBeNull();
    expect(page('sortBy=NOPE')).toBeNull();
    expect(page('sortDir=UP')).toBeNull();
  });
});
