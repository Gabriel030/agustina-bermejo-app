import { describe, expect, it, vi } from 'vitest';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { renderWithProviders } from '@/test/renderWithProviders';
import { ChangesBar } from './ChangesBar';

describe('ChangesBar', () => {
  it('shows the empty title, the hint and both buttons disabled when there are no changes', async () => {
    const onReview = vi.fn();
    const onDiscard = vi.fn();
    renderWithProviders(<ChangesBar changeCount={0} onReview={onReview} onDiscard={onDiscard} />);
    expect(screen.getByText('Sin cambios por aplicar')).toBeInTheDocument();
    expect(screen.getByText('Cambiá un valor para habilitar «Revisar cambios»')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Revisar cambios' }));
    await userEvent.click(screen.getByRole('button', { name: 'Descartar' }));
    expect(onReview).not.toHaveBeenCalled();
    expect(onDiscard).not.toHaveBeenCalled();
    expect(screen.getByRole('button', { name: 'Revisar cambios' })).toHaveAttribute('aria-disabled', 'true');
  });

  it('counts the pending changes and runs both actions', async () => {
    const onReview = vi.fn();
    const onDiscard = vi.fn();
    renderWithProviders(<ChangesBar changeCount={2} onReview={onReview} onDiscard={onDiscard} />);
    expect(screen.getByText('2 cambios por aplicar')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Revisar cambios' }));
    await userEvent.click(screen.getByRole('button', { name: 'Descartar' }));
    expect(onReview).toHaveBeenCalledTimes(1);
    expect(onDiscard).toHaveBeenCalledTimes(1);
  });

  it('explains why the review is blocked and lets the screen focus the invalid field', async () => {
    const onReview = vi.fn();
    renderWithProviders(<ChangesBar changeCount={1} blockedReason="Corregí 1 campo para poder revisar" onReview={onReview} onDiscard={vi.fn()} />);
    expect(screen.getByText('Corregí 1 campo para poder revisar')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Revisar cambios' }));
    expect(screen.getByRole('button', { name: 'Revisar cambios' })).toHaveAttribute('aria-disabled', 'true');
    expect(onReview).toHaveBeenCalledTimes(1);
  });

  it('shows the read-only title and keeps both buttons disabled', async () => {
    const onReview = vi.fn();
    const onDiscard = vi.fn();
    renderWithProviders(<ChangesBar readOnly changeCount={1} onReview={onReview} onDiscard={onDiscard} />);
    expect(screen.getByText('Solo lectura')).toBeInTheDocument();
    expect(screen.queryByText('Cambiá un valor para habilitar «Revisar cambios»')).not.toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Revisar cambios' }));
    await userEvent.click(screen.getByRole('button', { name: 'Descartar' }));
    expect(onReview).not.toHaveBeenCalled();
    expect(onDiscard).not.toHaveBeenCalled();
    expect(screen.getByRole('button', { name: 'Descartar' })).toHaveAttribute('aria-disabled', 'true');
  });

  it('offers the review for a saved draft without changes and keeps discard disabled', async () => {
    const onReview = vi.fn();
    const onDiscard = vi.fn();
    renderWithProviders(<ChangesBar changeCount={0} savedDraftLabel="Hay un borrador guardado (v4)" onReview={onReview} onDiscard={onDiscard} />);
    expect(screen.getByText('Hay un borrador guardado (v4)')).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Descartar' }));
    await userEvent.click(screen.getByRole('button', { name: 'Revisar cambios' }));
    expect(onDiscard).not.toHaveBeenCalled();
    expect(onReview).toHaveBeenCalledTimes(1);
    expect(screen.getByRole('button', { name: 'Revisar cambios' })).not.toHaveAttribute('aria-disabled');
  });

  it('shows the pending changes before the saved draft when both exist', () => {
    renderWithProviders(<ChangesBar changeCount={2} savedDraftLabel="Hay un borrador guardado (v4)" onReview={vi.fn()} onDiscard={vi.fn()} />);
    expect(screen.getByText('2 cambios por aplicar')).toBeInTheDocument();
    expect(screen.queryByText('Hay un borrador guardado (v4)')).not.toBeInTheDocument();
  });
});
