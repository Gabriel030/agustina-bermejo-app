import { describe, expect, it } from 'vitest';
import { screen } from '@testing-library/react';
import { Lock } from 'lucide-react';
import { renderWithProviders } from '@/test/renderWithProviders';
import { Notice } from './Notice';

describe('Notice', () => {
  it('keeps the inline title when there is no icon', () => {
    renderWithProviders(<Notice title="Ojo">texto</Notice>);
    expect(screen.getByRole('note')).toHaveTextContent('Ojo texto');
  });

  it('renders the icon and the title as a block when an icon is given', () => {
    const { container } = renderWithProviders(
      <Notice icon={Lock} title="Aviso" tone="warning">
        detalle
      </Notice>,
    );
    expect(container.querySelector('svg[aria-hidden="true"]')).not.toBeNull();
    expect(screen.getByText('Aviso').tagName).toBe('B');
    expect(screen.getByRole('note')).toHaveClass('border');
  });
});
