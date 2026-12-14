import { describe, expect, it, vi } from 'vitest';
import { screen } from '@testing-library/react';
import { renderWithProviders } from '@/test/renderWithProviders';
import { ReportEntryRow } from '@/features/reports/components/ReportEntryRow';

vi.mock('@/features/reports/lib/reportScreens', async (importOriginal) => ({
  ...(await importOriginal()),
  reportScreenSlugOf: (type) => (type === 'STATUS_MATRIX' ? 'matriz-de-estados' : null),
}));

describe('ReportEntryRow', () => {
  it('links an available report with a screen to that screen', () => {
    renderWithProviders(<ReportEntryRow entry={{ type: 'STATUS_MATRIX', label: 'Matriz de estados por materia', available: true }} />);

    expect(screen.getByRole('link', { name: /Matriz de estados por materia/ })).toHaveAttribute('href', '/matriz-de-estados');
    expect(screen.getByText('Disponible')).toBeInTheDocument();
  });

  it('shows a report without screen as upcoming and without link', () => {
    renderWithProviders(<ReportEntryRow entry={{ type: 'GRADUATES', label: 'Egresados', available: false }} />);

    expect(screen.queryByRole('link')).not.toBeInTheDocument();
    expect(screen.getByText('Egresados')).toBeInTheDocument();
    expect(screen.getByText('Próximamente')).toBeInTheDocument();
  });
});
