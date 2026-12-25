import { describe, expect, it } from 'vitest';
import { render, screen } from '@testing-library/react';
import { ClosureRoundingLine } from './ClosureRoundingLine';

const sheet = (status, courseworkRounding) => ({ status, scheme: { courseworkRounding } });

describe('ClosureRoundingLine', () => {
  it('given a confirmed closure, then it says how the coursework was calculated even without rounding', () => {
    render(<ClosureRoundingLine sheet={sheet('CLOSED', 'HALF_POINT')} />);
    expect(screen.getByText(/Calculado con redondeo de la cursada/)).toHaveTextContent('a 0,50');
    expect(screen.getByText(/Conserva ese valor/)).toBeInTheDocument();
  });

  it('given an open closure with rounding, then it shows the mode in force', () => {
    render(<ClosureRoundingLine sheet={sheet('DRAFT_AVAILABLE', 'NEAREST_INTEGER')} />);
    expect(screen.getByText(/Redondeo de la cursada/)).toHaveTextContent('al entero más cercano');
  });

  it('given an open closure without rounding, then it shows nothing', () => {
    const { container } = render(<ClosureRoundingLine sheet={sheet('DRAFT_AVAILABLE', 'NONE')} />);
    expect(container).toBeEmptyDOMElement();
  });
});
