import { describe, expect, it, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Calendar } from 'lucide-react';
import { EmptyState } from './EmptyState';

function iconOf(container) {
  return container.querySelector('[data-testid="empty-state-tile"] svg');
}

describe('EmptyState', () => {
  it('rendersTitleAndDescription', () => {
    render(<EmptyState title="Sin datos" description="Todavía no hay nada." />);
    expect(screen.getByText('Sin datos')).toBeInTheDocument();
    expect(screen.getByText('Todavía no hay nada.')).toBeInTheDocument();
  });

  it('drawsADefaultIconInsideTheTileForEveryVariant', () => {
    ['initial', 'filtered', 'forbidden', 'error'].forEach((variant) => {
      const { container, unmount } = render(<EmptyState variant={variant} title="x" />);
      expect(iconOf(container)).not.toBeNull();
      expect(container.firstChild).toHaveAttribute('data-variant', variant);
      unmount();
    });
  });

  it('usesDifferentDefaultIconsPerVariant', () => {
    const markup = ['initial', 'filtered', 'forbidden'].map((variant) => {
      const { container, unmount } = render(<EmptyState variant={variant} title="x" />);
      const html = iconOf(container).outerHTML;
      unmount();
      return html;
    });
    expect(new Set(markup).size).toBe(3);
  });

  it('fallsBackToInitialForAnUnknownVariant', () => {
    const { container } = render(<EmptyState variant="nope" title="x" />);
    expect(iconOf(container)).not.toBeNull();
  });

  it('acceptsALucideComponentAsIcon', () => {
    const { container: withDefault, unmount } = render(<EmptyState title="x" />);
    const defaultIcon = iconOf(withDefault).outerHTML;
    unmount();
    const { container } = render(<EmptyState icon={Calendar} title="x" />);
    expect(iconOf(container).outerHTML).not.toBe(defaultIcon);
    expect(iconOf(container)).toHaveClass('size-6');
  });

  it('hidesTheIconFromAssistiveTech', () => {
    const { container } = render(<EmptyState title="x" />);
    expect(iconOf(container)).toHaveAttribute('aria-hidden', 'true');
  });

  it('doesNotStretchByItself', () => {
    const { container } = render(<EmptyState title="x" />);
    expect(container.firstChild).not.toHaveClass('flex-1');
  });

  it('rendersTheGivenAction', () => {
    render(<EmptyState title="x" action={<button type="button">Crear</button>} />);
    expect(screen.getByRole('button', { name: 'Crear' })).toBeInTheDocument();
  });

  it('offersClearFiltersOnlyOnTheFilteredVariant', async () => {
    const onClearFilters = vi.fn();
    const { rerender } = render(<EmptyState variant="filtered" title="x" onClearFilters={onClearFilters} />);
    await userEvent.setup().click(screen.getByRole('button', { name: 'Limpiar filtros' }));
    expect(onClearFilters).toHaveBeenCalledTimes(1);
    rerender(<EmptyState variant="initial" title="x" onClearFilters={onClearFilters} />);
    expect(screen.queryByRole('button', { name: 'Limpiar filtros' })).not.toBeInTheDocument();
  });

  it('showsNoActionOnTheForbiddenVariantUnlessProvided', () => {
    render(<EmptyState variant="forbidden" title="x" onClearFilters={vi.fn()} />);
    expect(screen.queryByRole('button')).not.toBeInTheDocument();
  });

  it('keepsRenderingALegacyElementIcon', () => {
    render(<EmptyState icon={<svg data-testid="custom-icon" />} title="x" />);
    expect(screen.getByTestId('custom-icon')).toBeInTheDocument();
  });

  it('rendersALucideComponentPassedAsIcon', () => {
    const { container } = render(<EmptyState icon={Calendar} title="x" />);
    expect(iconOf(container)).not.toBeNull();
  });
});
