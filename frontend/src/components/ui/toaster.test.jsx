import { act, fireEvent, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { toast } from '@/components/ui/toast-store';
import { Toaster } from '@/components/ui/toaster';

afterEach(() => {
  act(() => toast.dismiss());
  vi.useRealTimers();
});

function politeRegion() {
  return screen.getByRole('status');
}

function focusShortcut() {
  fireEvent.keyDown(document, { code: 'KeyT', key: 't', altKey: true });
}

describe('Toaster', () => {
  it('announces successes politely and errors as alerts', () => {
    render(<Toaster />);

    act(() => {
      toast.success('Cambios guardados');
      toast.error('No se pudo guardar la nota.');
    });

    expect(screen.getByRole('status')).toHaveTextContent('Cambios guardados');
    expect(screen.getByRole('alert')).toHaveTextContent('No se pudo guardar la nota.');
  });

  it('keeps the status and alert regions mounted and empty without toasts', () => {
    render(<Toaster />);

    expect(screen.getByRole('status')).toBeEmptyDOMElement();
    expect(screen.getByRole('alert')).toBeEmptyDOMElement();
    expect(screen.getByRole('status')).toHaveClass('pointer-events-none');
    expect(screen.getByRole('alert')).toHaveClass('pointer-events-none');
  });

  it('shows the description under the message', () => {
    render(<Toaster />);

    act(() => toast.success('Cambios guardados', { description: 'La comisión se actualizó correctamente.' }));

    expect(screen.getByText('La comisión se actualizó correctamente.')).toBeInTheDocument();
  });

  it('runs the action and dismisses the toast', async () => {
    const user = userEvent.setup();
    const onSeeRequests = vi.fn();
    render(<Toaster />);

    act(() =>
      toast.warning('Pedido enviado. Todavía no se aplicó.', {
        action: { label: 'Ver mis pedidos', onClick: onSeeRequests },
      }),
    );
    await user.click(screen.getByRole('button', { name: 'Ver mis pedidos' }));

    expect(onSeeRequests).toHaveBeenCalledTimes(1);
    expect(screen.queryByText('Pedido enviado. Todavía no se aplicó.')).not.toBeInTheDocument();
  });

  it('closes with the Cerrar button and keeps working without an action', async () => {
    const user = userEvent.setup();
    const onClose = vi.fn();
    render(<Toaster />);

    act(() => toast.success('Reunión cancelada', { cancel: { label: 'Cerrar', onClick: onClose } }));
    await user.click(screen.getByRole('button', { name: 'Cerrar' }));

    expect(onClose).toHaveBeenCalledTimes(1);
    expect(screen.queryByText('Reunión cancelada')).not.toBeInTheDocument();
  });

  it('dismisses a focused toast with the Escape key', async () => {
    const user = userEvent.setup();
    render(<Toaster />);

    act(() => toast.success('Reunión cancelada', { cancel: { label: 'Cerrar', onClick: () => {} } }));
    screen.getByRole('button', { name: 'Cerrar' }).focus();
    await user.keyboard('{Escape}');

    expect(screen.queryByText('Reunión cancelada')).not.toBeInTheDocument();
  });

  it('dismisses itself after its duration', async () => {
    render(<Toaster />);

    act(() => toast.info('Se cierra solo', { duration: 30 }));

    expect(await screen.findByText('Se cierra solo')).toBeInTheDocument();
    await waitFor(() => expect(screen.queryByText('Se cierra solo')).not.toBeInTheDocument());
  });

  it('stays open while hovered and resumes its countdown after leaving', () => {
    vi.useFakeTimers();
    render(<Toaster />);

    act(() => toast.info('Pausado al pasar el mouse', { duration: 1000 }));
    const item = screen.getByText('Pausado al pasar el mouse').closest('[tabindex]');
    fireEvent.pointerEnter(item);
    act(() => vi.advanceTimersByTime(5000));
    expect(screen.getByText('Pausado al pasar el mouse')).toBeInTheDocument();

    fireEvent.pointerLeave(item);
    act(() => vi.advanceTimersByTime(1000));
    expect(screen.queryByText('Pausado al pasar el mouse')).not.toBeInTheDocument();
  });

  it('keeps a toast with infinite duration until it is dismissed', () => {
    vi.useFakeTimers();
    render(<Toaster />);

    act(() => toast.success('Sin vencimiento', { duration: Infinity }));
    act(() => vi.advanceTimersByTime(1_000_000));

    expect(screen.getByText('Sin vencimiento')).toBeInTheDocument();
  });

  it('shows only the three newest toasts', () => {
    render(<Toaster />);

    act(() => {
      toast.message('Primero', { duration: Infinity });
      toast.message('Segundo', { duration: Infinity });
      toast.message('Tercero', { duration: Infinity });
      toast.message('Cuarto', { duration: Infinity });
    });

    expect(Array.from(politeRegion().children, (item) => item.textContent)).toEqual(['Segundo', 'Tercero', 'Cuarto']);
  });

  it('dismisses one toast by id and clears all of them without dismiss arguments', () => {
    render(<Toaster />);
    let keptId;
    let droppedId;

    act(() => {
      keptId = toast.success('Se queda', { duration: Infinity });
      droppedId = toast.error('Se va', { duration: Infinity });
    });
    act(() => toast.dismiss(droppedId));

    expect(screen.getByText('Se queda')).toBeInTheDocument();
    expect(screen.queryByText('Se va')).not.toBeInTheDocument();
    expect(keptId).not.toBe(droppedId);

    act(() => toast.dismiss());

    expect(screen.getByRole('status')).toBeEmptyDOMElement();
  });

  it('renders without inline style attributes', () => {
    render(<Toaster />);

    act(() => {
      toast.success('Cambios guardados', {
        description: 'La comisión se actualizó correctamente.',
        cancel: { label: 'Cerrar', onClick: () => {} },
      });
      toast.error('No se pudo guardar la nota.', { action: { label: 'Reintentar', onClick: () => {} } });
    });

    expect(document.body.querySelectorAll('[style]')).toHaveLength(0);
  });

  it('pauses while focused and resumes with the time that was left', () => {
    vi.useFakeTimers();
    render(<Toaster />);

    act(() => toast.info('Pausado por foco', { duration: 1000 }));
    const item = screen.getByText('Pausado por foco').closest('[tabindex]');
    act(() => item.focus());
    act(() => vi.advanceTimersByTime(5000));
    expect(screen.getByText('Pausado por foco')).toBeInTheDocument();

    act(() => item.blur());
    act(() => vi.advanceTimersByTime(999));
    expect(screen.getByText('Pausado por foco')).toBeInTheDocument();
    act(() => vi.advanceTimersByTime(1));
    expect(screen.queryByText('Pausado por foco')).not.toBeInTheDocument();
  });

  it('resumes with the remaining time after a pause in the middle of the countdown', () => {
    vi.useFakeTimers();
    render(<Toaster />);

    act(() => toast.info('Pausa a mitad', { duration: 1000 }));
    const item = screen.getByText('Pausa a mitad').closest('[tabindex]');
    act(() => vi.advanceTimersByTime(300));
    fireEvent.pointerEnter(item);
    act(() => vi.advanceTimersByTime(10_000));
    fireEvent.pointerLeave(item);
    act(() => vi.advanceTimersByTime(699));
    expect(screen.getByText('Pausa a mitad')).toBeInTheDocument();
    act(() => vi.advanceTimersByTime(1));
    expect(screen.queryByText('Pausa a mitad')).not.toBeInTheDocument();
  });

  it('moves focus to the latest toast with Alt+T', () => {
    render(<Toaster />);

    act(() => {
      toast.success('Primera', { duration: Infinity });
      toast.info('Reciente', { duration: Infinity });
    });
    focusShortcut();

    expect(document.activeElement).toHaveTextContent('Reciente');
  });

  it('returns focus to the previous element when the focused toast is dismissed with Escape', async () => {
    const user = userEvent.setup();
    render(
      <>
        <button type="button">Origen</button>
        <Toaster />
      </>,
    );
    const origin = screen.getByRole('button', { name: 'Origen' });

    act(() => toast.success('Guardado', { duration: Infinity }));
    origin.focus();
    focusShortcut();
    expect(document.activeElement).toHaveTextContent('Guardado');
    await user.keyboard('{Escape}');

    expect(screen.queryByText('Guardado')).not.toBeInTheDocument();
    expect(origin).toHaveFocus();
  });

  it('returns focus to the previous element when the toast closes from its button', async () => {
    const user = userEvent.setup();
    render(
      <>
        <button type="button">Origen</button>
        <Toaster />
      </>,
    );
    const origin = screen.getByRole('button', { name: 'Origen' });

    act(() => toast.success('Reunión cancelada', { cancel: { label: 'Cerrar', onClick: () => {} } }));
    origin.focus();
    focusShortcut();
    await user.click(screen.getByRole('button', { name: 'Cerrar' }));

    expect(origin).toHaveFocus();
  });

  it('does not take focus back from a dialog opened by the toast action', async () => {
    const user = userEvent.setup();
    render(
      <>
        <button type="button">Origen</button>
        <button type="button">Dentro del diálogo</button>
        <Toaster />
      </>,
    );

    act(() =>
      toast.warning('Pedido enviado', {
        duration: Infinity,
        action: {
          label: 'Abrir detalle',
          onClick: () => screen.getByRole('button', { name: 'Dentro del diálogo' }).focus(),
        },
      }),
    );
    screen.getByRole('button', { name: 'Origen' }).focus();
    focusShortcut();
    await user.click(screen.getByRole('button', { name: 'Abrir detalle' }));

    expect(screen.getByRole('button', { name: 'Dentro del diálogo' })).toHaveFocus();
  });

  it('restarts the countdown when a toast is shown again with the same id', () => {
    vi.useFakeTimers();
    render(<Toaster />);

    act(() => toast.info('Repetido', { id: 'repeated', duration: 1000 }));
    act(() => vi.advanceTimersByTime(800));
    act(() => toast.info('Repetido', { id: 'repeated', duration: 1000 }));
    act(() => vi.advanceTimersByTime(800));
    expect(screen.getByText('Repetido')).toBeInTheDocument();

    act(() => vi.advanceTimersByTime(200));
    expect(screen.queryByText('Repetido')).not.toBeInTheDocument();
  });
});
