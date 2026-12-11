import { describe, expect, it } from 'vitest';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { OtherCohortMark } from '@/components/OtherCohortMark';

describe('OtherCohortMark', () => {
  it('rendersNothingWithoutACohortCode', () => {
    const { container } = render(<OtherCohortMark cohortCode={null} />);

    expect(container).toBeEmptyDOMElement();
  });

  it('hidesTheCohortTextUntilItIsClicked', async () => {
    const user = userEvent.setup();
    render(<OtherCohortMark cohortCode="2020-1C" />);

    const button = screen.getByRole('button', { name: 'Cohorte 2020-1C, distinta a la de la comisión. Ver detalle' });
    expect(screen.queryByText('Distinta a la de la comisión')).not.toBeInTheDocument();

    await user.click(button);

    expect(await screen.findByText('Cohorte 2020-1C')).toBeInTheDocument();
    expect(screen.getByText('Distinta a la de la comisión')).toBeInTheDocument();
  });
});
