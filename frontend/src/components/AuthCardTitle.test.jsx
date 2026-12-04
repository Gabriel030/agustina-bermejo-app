import { createRef } from 'react';
import { describe, expect, it } from 'vitest';
import { render, screen } from '@testing-library/react';
import { AuthCardTitle } from '@/components/AuthCardTitle';

describe('AuthCardTitle', () => {
  it('rendersTheTitleAsHeadingWithThePageTitleToken', () => {
    render(<AuthCardTitle title="Ingresá a tu cuenta" />);

    expect(screen.getByRole('heading', { level: 1, name: 'Ingresá a tu cuenta' })).toHaveClass('text-size-page-title');
  });

  it('rendersTheSubtitleOnlyWhenGiven', () => {
    const { rerender } = render(<AuthCardTitle title="Creá tu cuenta" />);
    expect(screen.queryByText('Registrate para anotarte')).not.toBeInTheDocument();

    rerender(<AuthCardTitle title="Creá tu cuenta" subtitle="Registrate para anotarte" />);
    expect(screen.getByText('Registrate para anotarte')).toBeInTheDocument();
  });

  it('forwardsRefAndTabIndexToTheHeadingForFocusManagement', () => {
    const headingRef = createRef();
    render(<AuthCardTitle title="Activá tu cuenta" titleProps={{ ref: headingRef, tabIndex: -1 }} />);

    expect(headingRef.current).toBe(screen.getByRole('heading', { name: 'Activá tu cuenta' }));
    expect(headingRef.current).toHaveAttribute('tabindex', '-1');
  });
});
