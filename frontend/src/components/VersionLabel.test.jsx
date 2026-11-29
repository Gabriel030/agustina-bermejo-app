import { describe, expect, it } from 'vitest';
import { render, screen } from '@testing-library/react';
import { VersionLabel, formatVersionLabel } from '@/components/VersionLabel';

describe('VersionLabel', () => {
  it('formatVersionLabel joins version, sha and build date', () => {
    expect(formatVersionLabel('v1.4.0', 'abc1234', '2026-11-28T10:00:00Z')).toBe('Versión v1.4.0 · abc1234 · 2026-11-28');
  });

  it('formatVersionLabel omits what is missing', () => {
    expect(formatVersionLabel('v1.4.0', '', '')).toBe('Versión v1.4.0');
  });

  it('formatVersionLabel is empty without a version', () => {
    expect(formatVersionLabel('', 'abc1234', '2026-11-28')).toBe('');
  });

  it('renders the label', () => {
    render(<VersionLabel version="v1.4.0" sha="abc1234" builtAt="2026-11-28T10:00:00Z" />);

    expect(screen.getByTestId('version-label')).toHaveTextContent('Versión v1.4.0 · abc1234 · 2026-11-28');
  });

  it('renders nothing without a version', () => {
    const { container } = render(<VersionLabel version="" sha="" builtAt="" />);

    expect(container).toBeEmptyDOMElement();
  });
});
