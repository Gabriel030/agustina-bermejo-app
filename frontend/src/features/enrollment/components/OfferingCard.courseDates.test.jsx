import { describe, expect, it } from 'vitest';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { renderWithProviders } from '@/test/renderWithProviders';
import { buildOfferingItems } from '@/features/enrollment/lib/catalogOffering';
import { OfferingCard } from './OfferingCard';

const course = {
  id: 5,
  name: 'Curso X',
  price: { amount: 52000, currency: 'ARS' },
  openEditions: [
    { id: 2, startDate: '2027-08-02', teachingMode: null },
    { id: 1, startDate: '2027-06-07', teachingMode: null },
    { id: 3, startDate: '2026-03-01', teachingMode: null },
  ],
};

describe('OfferingCard course dates', () => {
  it('shows the next start with the price and keeps later dates behind the info button', async () => {
    const [item] = buildOfferingItems([], [course], '2027-01-01');
    renderWithProviders(
      <ul>
        <OfferingCard item={item} />
      </ul>,
    );
    expect(screen.getByText(/Próximo inicio .*07\/06\/2027/)).toBeInTheDocument();
    expect(screen.getByText(/52\.000/)).toBeInTheDocument();
    expect(screen.queryByText(/02\/08\/2027/)).not.toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Otras fechas de Curso X' }));
    expect(screen.getByText(/02\/08\/2027/)).toBeInTheDocument();
    expect(screen.queryByText(/01\/03\/2026/)).not.toBeInTheDocument();
  });
});
