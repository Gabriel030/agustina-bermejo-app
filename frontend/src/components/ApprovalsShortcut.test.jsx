import { beforeEach, describe, expect, it, vi } from 'vitest';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { renderWithProviders } from '@/test/renderWithProviders';
import { ApprovalsShortcut } from '@/components/ApprovalsShortcut';

const pending = { count: 0 };

vi.mock('@/features/workspace/hooks/usePendingApprovalsCount', () => ({
  usePendingApprovalsCount: () => pending.count,
}));

beforeEach(() => {
  pending.count = 0;
});

describe('ApprovalsShortcut', () => {
  it('showsTheApprovalsTextWithoutPillWhenNothingIsPending', () => {
    renderWithProviders(<ApprovalsShortcut to="/director/aprobaciones" />);

    const link = screen.getByRole('link', { name: 'Aprobaciones' });
    expect(link).toHaveAttribute('href', '/director/aprobaciones');
    expect(link).toHaveTextContent(/^Aprobaciones$/);
    expect(link.querySelector('[data-slot="status-pill"]')).toBeNull();
  });

  it('showsThePendingCountAsAWarningPillAfterTheText', () => {
    pending.count = 17;
    renderWithProviders(<ApprovalsShortcut to="/director/aprobaciones" />);

    const link = screen.getByRole('link', { name: 'Aprobaciones, 17 pendientes' });
    expect(link).toHaveTextContent('Aprobaciones17 pendientes');
    expect(link.querySelector('[data-slot="status-pill"]')).toHaveAttribute('data-tone', 'warning');
  });

  it('showsOnlyTheCountInThePillWithTheFullWordingAsTooltipWhenCompact', () => {
    pending.count = 120;
    renderWithProviders(<ApprovalsShortcut to="/director/aprobaciones" compact />);

    const link = screen.getByRole('link', { name: 'Aprobaciones, 120 pendientes' });
    expect(link).toHaveTextContent(/^Aprobaciones120$/);
    expect(link).toHaveAttribute('title', '120 pendientes');
    expect(link.querySelector('[data-slot="status-pill"]')).toHaveTextContent(/^120$/);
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
