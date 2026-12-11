import { describe, expect, it } from 'vitest';
import { render, screen } from '@testing-library/react';
import { SectionCode } from './SectionCode';

describe('SectionCode', () => {
  it('rendersTheCodeAsGiven', () => {
    render(<SectionCode code="DM01-2026A-01" />);
    expect(screen.getByText('DM01-2026A-01')).toBeInTheDocument();
  });

  it('rendersNothingWhenThereIsNoCode', () => {
    const { container } = render(<SectionCode code={null} />);
    expect(container).toBeEmptyDOMElement();
  });
});
