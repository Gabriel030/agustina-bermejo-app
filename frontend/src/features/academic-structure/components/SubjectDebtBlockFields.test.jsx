import { describe, expect, it, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { SubjectDebtBlockFields } from './SubjectDebtBlockFields';

const state = (overrides = {}) => ({
  enrollmentDebtMode: 'GENERAL',
  enrollmentDebtCap: '0',
  finalDebtMode: 'GENERAL',
  finalDebtCap: '0',
  ...overrides,
});

describe('SubjectDebtBlockFields', () => {
  it('offersTheThreeOptionsForEnrollingAndForTheFinal', () => {
    render(<SubjectDebtBlockFields state={state()} disabled={false} onChange={() => {}} />);

    expect(screen.getAllByLabelText('Usar la regla general')).toHaveLength(2);
    expect(screen.getAllByLabelText('Bloquear con su propio tope')).toHaveLength(2);
    expect(screen.getAllByLabelText('Nunca bloquear')).toHaveLength(2);
  });

  it('reportsTheChosenModeForTheFinalOnly', async () => {
    const onChange = vi.fn();
    render(<SubjectDebtBlockFields state={state()} disabled={false} onChange={onChange} />);

    await userEvent.click(screen.getAllByLabelText('Nunca bloquear')[1]);

    expect(onChange).toHaveBeenCalledWith('finalDebtMode', 'NEVER');
  });

  it('showsTheCapInputOnlyWhenTheSubjectHasItsOwnCap', async () => {
    const { rerender } = render(<SubjectDebtBlockFields state={state()} disabled={false} onChange={() => {}} />);
    expect(screen.queryByLabelText('Documentos vencidos permitidos')).toBeNull();

    rerender(<SubjectDebtBlockFields state={state({ enrollmentDebtMode: 'OWN_CAP', enrollmentDebtCap: '2' })} disabled={false} onChange={() => {}} />);

    expect(screen.getByLabelText('Documentos vencidos permitidos')).toHaveValue(2);
  });
});
