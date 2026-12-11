import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { CohortCode, CohortCodeList } from '@/components/CohortCode';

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

describe('CohortCodeList', () => {
  it('shows the missing label when there are no codes', () => {
    render(<CohortCodeList codes={[]} missingLabel="Sin cohorte" />);
    expect(screen.getByText('Sin cohorte')).toBeInTheDocument();
  });

  it('shows a single code as is', () => {
    render(<CohortCodeList codes={['2020-1C']} />);
    expect(screen.getByText('2020-1C')).toBeInTheDocument();
  });

  it('offers every code on wide screens and the first plus a counter on narrow ones', () => {
    render(<CohortCodeList codes={['2020-1C', '2022-2C', '2024-1C']} />);
    expect(screen.getAllByText('2020-1C')).toHaveLength(2);
    expect(screen.getByText('+2')).toBeInTheDocument();
    expect(screen.getByText(/cohortes más: 2022-2C, 2024-1C/)).toHaveClass('sr-only');
  });
});
