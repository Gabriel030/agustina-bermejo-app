import { describe, expect, it } from 'vitest';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { DisabledReason } from '@/components/DisabledReason';

describe('DisabledReason', () => {
  it('rendersOnlyTheControlWhenThereIsNoReason', () => {
    const { container } = render(
      <DisabledReason reason={null}>
        <button type="button">Guardar</button>
      </DisabledReason>
    );

    expect(container.querySelector('span')).toBeNull();
    expect(screen.getByRole('button', { name: 'Guardar' })).toBeInTheDocument();
  });

  it('makesTheWrapperFocusableAndDescribedByTheReason', () => {
    render(
      <DisabledReason reason="Solo Dirección puede editar.">
        <button type="button" disabled>Guardar</button>
      </DisabledReason>
    );

    const wrapper = screen.getByRole('button', { name: 'Guardar' }).parentElement;
    expect(wrapper).toHaveAttribute('tabindex', '0');
    const describedBy = wrapper.getAttribute('aria-describedby');
    expect(document.getElementById(describedBy)).toHaveTextContent('Solo Dirección puede editar.');
  });

  it('showsTheReasonInATooltipOnFocus', async () => {
    const user = userEvent.setup();
    render(
      <DisabledReason reason="Solo Dirección puede editar.">
        <button type="button" disabled>Guardar</button>
      </DisabledReason>
    );

    await user.tab();

    expect(await screen.findByRole('tooltip')).toHaveTextContent('Solo Dirección puede editar.');
  });
});
