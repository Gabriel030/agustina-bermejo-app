import { act, fireEvent, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { toast } from '@/components/ui/toast-store';
import { Toaster } from '@/components/ui/toaster';

afterEach(() => {
  act(() => toast.dismiss());
  vi.useRealTimers();
});

function notificationRegion() {
  return screen.getByRole('region', { name: 'Notificaciones' });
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
    const item = screen.getByText('Pausado al pasar el mouse').closest('[role]');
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

    expect(Array.from(notificationRegion().children, (item) => item.textContent)).toEqual(['Segundo', 'Tercero', 'Cuarto']);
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

    expect(screen.queryByRole('region', { name: 'Notificaciones' })).not.toBeInTheDocument();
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
});
