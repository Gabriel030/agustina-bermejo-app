import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { renderWithProviders } from '@/test/renderWithProviders';
import { ApprovalsShortcut } from '@/components/ApprovalsShortcut';

const pending = { count: 0 };

vi.mock('@/features/workspace', () => ({
  usePendingApprovalsCount: () => pending.count,
}));

beforeEach(() => {
  pending.count = 0;
});

describe('ApprovalsShortcut', () => {
  it('namesTheShortcutWithoutCounterWhenNothingIsPending', () => {
    renderWithProviders(<ApprovalsShortcut to="/director/aprobaciones" />);

    const link = screen.getByRole('link', { name: 'Aprobaciones' });
    expect(link).toHaveAttribute('href', '/director/aprobaciones');
    expect(link).toHaveTextContent('');
  });

  it('showsThePendingCounterAndIncludesItInTheAccessibleName', () => {
    pending.count = 17;
    renderWithProviders(<ApprovalsShortcut to="/director/aprobaciones" />);

    const link = screen.getByRole('link', { name: 'Aprobaciones, 17 pendientes' });
    expect(link).toHaveTextContent('17');
  });

  it('isReachableByKeyboardWithAVisibleFocusRing', async () => {
    const user = userEvent.setup();
    renderWithProviders(<ApprovalsShortcut to="/director/aprobaciones" />);

    await user.tab();

    const link = screen.getByRole('link', { name: 'Aprobaciones' });
    expect(link).toHaveFocus();
    expect(link.className).toContain('focus-visible:outline-2');
  });
});
