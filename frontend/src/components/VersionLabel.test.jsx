import { describe, expect, it } from 'vitest';
import { render, screen } from '@testing-library/react';
import { VersionLabel } from '@/components/VersionLabel';

describe('VersionLabel', () => {
  it('renders the label', () => {
    render(<VersionLabel version="v1.4.0" sha="abc1234" builtAt="2026-11-28T10:00:00Z" />);

    expect(screen.getByTestId('version-label')).toHaveTextContent('Versión v1.4.0 · abc1234 · 2026-11-28');
  });

  it('renders nothing without a version', () => {
    const { container } = render(<VersionLabel version="" sha="" builtAt="" />);

    expect(container).toBeEmptyDOMElement();
  });
});
