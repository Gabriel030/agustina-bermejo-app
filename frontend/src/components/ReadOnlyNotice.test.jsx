import { describe, expect, it } from 'vitest';
import { render, screen } from '@testing-library/react';
import { ReadOnlyNotice } from '@/components/ReadOnlyNotice';

describe('ReadOnlyNotice', () => {
  it('prefixesTheExplanationWithTheReadOnlyLabel', () => {
    render(<ReadOnlyNotice>Los cambios los hace el Director.</ReadOnlyNotice>);

    expect(screen.getByRole('note')).toHaveTextContent('Solo lectura. Los cambios los hace el Director.');
  });

  it('showsTheLockIconHiddenFromAssistiveTechnology', () => {
    const { container } = render(<ReadOnlyNotice>Texto</ReadOnlyNotice>);

    expect(container.querySelector('svg.lucide-lock')).toHaveAttribute('aria-hidden', 'true');
  });

  it('usesTheNeutralToneOfTheNotice', () => {
    render(<ReadOnlyNotice>Texto</ReadOnlyNotice>);

    expect(screen.getByRole('note')).toHaveClass('bg-neutral-bg');
  });

  it('allowsOverridingTheRole', () => {
    render(<ReadOnlyNotice role="status">Texto</ReadOnlyNotice>);

    expect(screen.getByRole('status')).toBeInTheDocument();
  });
});
