import { describe, expect, it, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { PlanVersionsTable } from './PlanVersionsTable';

const DRAFT_PLAN = {
  id: 13,
  name: 'Plan 2099',
  versionNumber: 3,
  status: 'DRAFT',
  locked: false,
  validFrom: '2099-03-01',
  validUntil: null,
  graduationDeadline: null,
  subjectCount: 12,
};

function buildActions(overrides = {}) {
  return { onActivate: vi.fn(), onExpire: vi.fn(), onViewSubjects: vi.fn(), onCreateFrom: vi.fn(), ...overrides };
}

describe('PlanVersionsTable', () => {
  it('lists each version in a table row with its name and subject count', () => {
    render(<PlanVersionsTable plans={[DRAFT_PLAN]} today="2026-12-04" actions={buildActions()} />);

    const row = screen.getByText('Plan 2099').closest('tr');
    expect(row).toHaveTextContent('v3');
    expect(row).toHaveTextContent('12');
  });

  it('keeps the same row element when the parent rerenders with new action callbacks', () => {
    const { rerender } = render(<PlanVersionsTable plans={[DRAFT_PLAN]} today="2026-12-04" actions={buildActions()} />);
    const rowBefore = screen.getByText('Plan 2099').closest('tr');
    const buttonBefore = screen.getByRole('button', { name: 'Editar materias' });

    rerender(<PlanVersionsTable plans={[DRAFT_PLAN]} today="2026-12-04" actions={buildActions()} />);

    expect(screen.getByText('Plan 2099').closest('tr')).toBe(rowBefore);
    expect(screen.getByRole('button', { name: 'Editar materias' })).toBe(buttonBefore);
  });

  it('calls the latest onViewSubjects after a rerender', async () => {
    const user = userEvent.setup();
    const stale = buildActions();
    const latest = buildActions();
    const { rerender } = render(<PlanVersionsTable plans={[DRAFT_PLAN]} today="2026-12-04" actions={stale} />);
    rerender(<PlanVersionsTable plans={[DRAFT_PLAN]} today="2026-12-04" actions={latest} />);

    await user.click(screen.getByRole('button', { name: 'Editar materias' }));

    expect(latest.onViewSubjects).toHaveBeenCalledWith(DRAFT_PLAN);
    expect(stale.onViewSubjects).not.toHaveBeenCalled();
  });

  it('shows an empty state when there are no versions', () => {
    render(<PlanVersionsTable plans={[]} today="2026-12-04" actions={buildActions()} />);

    expect(screen.getByText('Esta carrera todavía no tiene versiones')).toBeInTheDocument();
  });
});
