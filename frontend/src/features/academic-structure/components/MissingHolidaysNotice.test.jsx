import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { MissingHolidaysNotice } from '@/features/academic-structure/components/MissingHolidaysNotice';

const mocks = vi.hoisted(() => ({ holidays: { isSuccess: true, data: [] }, codes: new Set() }));

vi.mock('@/features/academic-structure/hooks/useHolidays', () => ({ useHolidays: () => mocks.holidays }));
vi.mock('@/hooks/useMyPermissions', () => ({ useMyPermissions: () => ({ permissionCodes: mocks.codes }) }));

function renderNotice() {
  return render(
    <MemoryRouter>
      <MissingHolidaysNotice holidaysPath="/director/feriados" />
    </MemoryRouter>,
  );
}

describe('MissingHolidaysNotice', () => {
  beforeEach(() => {
    mocks.holidays = { isSuccess: true, data: [] };
    mocks.codes = new Set();
  });

  it('offers loading holidays to someone who can manage them', () => {
    mocks.codes = new Set(['academicstructure.manage_holidays']);
    renderNotice();
    expect(screen.getByText(/Faltan feriados de/)).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Cargar feriados' })).toHaveAttribute('href', expect.stringMatching(/^\/director\/feriados\?anio=\d{4}$/));
  });

  it('shows the notice without a button when the person cannot manage holidays', () => {
    renderNotice();
    expect(screen.getByText(/Faltan feriados de/)).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Cargar feriados' })).toBeNull();
  });

  it('shows nothing when the year already has holidays', () => {
    mocks.holidays = { isSuccess: true, data: [{ id: 1, date: '2026-01-01' }] };
    renderNotice();
    expect(screen.queryByText(/Faltan feriados de/)).toBeNull();
  });
});
