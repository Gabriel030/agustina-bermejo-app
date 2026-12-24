import { describe, expect, it, vi } from 'vitest';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { renderWithProviders } from '@/test/renderWithProviders';
import { MAPPING_ITEMS } from '@/test/fixtures/academicResolutions';
import { PlanMappingTable } from './PlanMappingTable';

function mountTable({ items = MAPPING_ITEMS, canEdit = true, onSave = vi.fn() } = {}) {
  renderWithProviders(<PlanMappingTable items={items} canEdit={canEdit} isSaving={false} onSave={onSave} />);
  return onSave;
}

function rowWith(subjectName) {
  return screen.getAllByText(subjectName)[0].closest('li');
}

describe('PlanMappingTable', () => {
  it('given a same-subject row, when its kind becomes replaced, then the approval switch turns on and the saved row carries the transfer', async () => {
    const user = userEvent.setup();
    const onSave = mountTable();
    const row = rowWith('Matemática I');
    await user.selectOptions(within(row).getByLabelText('Tipo'), 'REPLACED');
    expect(within(row).getByRole('switch', { name: 'Pasa la aprobación, fila 1' })).toHaveAttribute('aria-checked', 'true');

    await user.click(screen.getByRole('button', { name: 'Guardar cambios' }));

    expect(onSave).toHaveBeenCalledTimes(1);
    const [savedItems] = onSave.mock.calls[0];
    expect(savedItems[0]).toEqual(expect.objectContaining({ kind: 'REPLACED', approvalTransfer: true, carryRegularity: false }));
  });

  it('given a row without changes, when shown, then saving stays disabled', () => {
    mountTable();

    expect(screen.getByRole('button', { name: 'Guardar cambios' })).toBeDisabled();
  });

  it('given a read-only table, when shown, then no row control or save button is offered', () => {
    mountTable({ canEdit: false });

    expect(screen.queryByRole('button', { name: 'Guardar cambios' })).not.toBeInTheDocument();
    expect(within(rowWith('Física')).getByLabelText('Tipo')).toBeDisabled();
  });

  it('given a row that is not a replacement, when shown, then its approval switch is disabled', () => {
    mountTable();

    expect(screen.getByRole('switch', { name: 'Pasa la aprobación, fila 1' })).toBeDisabled();
  });
});
