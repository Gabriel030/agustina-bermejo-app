import { describe, expect, it } from 'vitest';
import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { VersionLabel } from '@/components/VersionLabel';

function renderLabel(props) {
  return render(
    <MemoryRouter>
      <VersionLabel {...props} />
    </MemoryRouter>,
  );
}

describe('VersionLabel', () => {
  it('renders the label', () => {
    renderLabel({ version: 'v1.4.0', sha: 'abc1234', builtAt: '2026-11-28T10:00:00Z' });

    expect(screen.getByTestId('version-label')).toHaveTextContent('Versión v1.4.0 · abc1234 · 2026-11-28');
  });

  it('givenAVersion_whenRendered_thenTheLabelIsATappableLinkToTheNovedades', () => {
    renderLabel({ version: 'v1.4.0', sha: '', builtAt: '' });

    const link = screen.getByRole('link', { name: 'Versión v1.4.0, ver novedades' });
    expect(link).toHaveAttribute('href', '/novedades');
    expect(link).toHaveClass('min-h-11');
  });

  it('renders nothing without a version', () => {
    const { container } = renderLabel({ version: '', sha: '', builtAt: '' });

    expect(container).toBeEmptyDOMElement();
  });
});
