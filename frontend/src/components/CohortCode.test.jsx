import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { CohortCode } from '@/components/CohortCode';

describe('CohortCode', () => {
  it('shows the code preceded by a screen reader label', () => {
    render(<CohortCode code="2020-1C" />);
    expect(screen.getByText('2020-1C')).toBeInTheDocument();
    expect(screen.getByText(/Cohorte/)).toHaveClass('sr-only');
  });

  it('shows the missing label when there is no code and one is given', () => {
    render(<CohortCode code={null} missingLabel="Sin cohorte" />);
    expect(screen.getByText('Sin cohorte')).toBeInTheDocument();
  });

  it('shows a dash when there is no code and no missing label', () => {
    render(<CohortCode code={null} />);
    expect(screen.getByLabelText('Sin cohorte')).toHaveTextContent('—');
  });
});
