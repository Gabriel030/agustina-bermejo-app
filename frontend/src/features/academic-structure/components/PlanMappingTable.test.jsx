import { describe, expect, it, vi } from 'vitest';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { renderWithProviders } from '@/test/renderWithProviders';
import { MAPPING_ITEMS, mappingItemFixture } from '@/test/fixtures/academicResolutions';
import { PlanMappingTable } from './PlanMappingTable';

function mountTable({ items = MAPPING_ITEMS, canEdit = true, canOpenCorrelatives = false, subjects = [], onSave = vi.fn() } = {}) {
  const subjectsById = new Map(subjects.map((subject) => [subject.subjectId, subject]));
  renderWithProviders(
    <PlanMappingTable
      items={items}
      previousSubjectsById={new Map()}
      subjectsById={subjectsById}
      canEdit={canEdit}
      canOpenCorrelatives={canOpenCorrelatives}
      isSaving={false}
      onSave={onSave}
      onOpenCorrelatives={vi.fn()}
    />,
  );
  return onSave;
}

function rowWith(subjectName) {
  return screen.getAllByText(subjectName)[0].closest('li');
}

describe('PlanMappingTable rows', () => {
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

  it('given a row whose new subject exists in the plan, when correlatives are allowed, then the row offers the correlatives action', () => {
    mountTable({ canOpenCorrelatives: true, subjects: [{ id: 91, subjectId: 1, subjectName: 'Matemática I', curricularYear: 1, curricularTerm: 'Anual', credits: 6 }] });

    expect(within(rowWith('Matemática I')).getByRole('button', { name: 'Correlativas' })).toBeInTheDocument();
  });
});

describe('PlanMappingTable merge groups', () => {
  const twoIntoOne = [
    mappingItemFixture({ kind: 'REPLACED', fromSubjectId: 3, fromSubjectName: 'Física', toSubjectId: 4, toSubjectName: 'Física General', approvalTransfer: true, carryRegularity: false }),
    mappingItemFixture({ kind: 'REPLACED', fromSubjectId: 5, fromSubjectName: 'Química', toSubjectId: 4, toSubjectName: 'Física General', approvalTransfer: true, carryRegularity: false }),
    mappingItemFixture({ kind: 'ADDED', fromSubjectId: null, fromSubjectName: null, toSubjectId: 6, toSubjectName: 'Programación', carryRegularity: false }),
  ];

  it('given two rows merging into one subject, when the group rule is chosen once, then every member row is saved with that rule', async () => {
    const user = userEvent.setup();
    const onSave = mountTable({ items: twoIntoOne });

    await user.selectOptions(screen.getByLabelText('Regla de la fusión'), 'ALL');
    await user.click(screen.getByRole('button', { name: 'Guardar cambios' }));

    const [savedItems] = onSave.mock.calls[0];
    expect(savedItems[0].mergeRule).toBe('ALL');
    expect(savedItems[1].mergeRule).toBe('ALL');
    expect(savedItems[2].mergeRule).toBeNull();
  });

  it('given a group with a merge rule, when a member stops transferring approval, then the group drops back to no rule', async () => {
    const user = userEvent.setup();
    const onSave = mountTable({ items: twoIntoOne });
    await user.selectOptions(screen.getByLabelText('Regla de la fusión'), 'ANY');
    await user.selectOptions(within(rowWith('Química')).getByLabelText('Tipo'), 'REMOVED');

    await user.click(screen.getByRole('button', { name: 'Guardar cambios' }));

    const [savedItems] = onSave.mock.calls[0];
    expect(savedItems[0].mergeRule).toBeNull();
    expect(savedItems[1].mergeRule).toBeNull();
  });
});

describe('PlanMappingTable changed filter', () => {
  it('given the view only changed, when toggled on, then unchanged rows are hidden and changed rows stay', async () => {
    const user = userEvent.setup();
    mountTable();
    expect(screen.getAllByText('Matemática I').length).toBeGreaterThan(0);

    await user.click(screen.getByRole('button', { name: 'Ver solo lo que cambió' }));

    expect(screen.getByRole('button', { name: 'Ver solo lo que cambió' })).toHaveAttribute('aria-pressed', 'true');
    expect(screen.queryByText('Matemática I')).not.toBeInTheDocument();
    expect(screen.getAllByText('Física').length).toBeGreaterThan(0);
  });
});
