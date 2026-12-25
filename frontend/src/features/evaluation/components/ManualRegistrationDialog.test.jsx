import { describe, expect, it, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { ManualRegistrationDialog } from './ManualRegistrationDialog';

function renderDialog(props = {}) {
  const onSubmit = vi.fn().mockResolvedValue(true);
  const user = userEvent.setup();
  render(<ManualRegistrationDialog open onClose={() => {}} onSubmit={onSubmit} submitting={false} error={null} {...props} />);
  return { user, onSubmit };
}

describe('ManualRegistrationDialog', () => {
  it('given no reason, when submitting, then it asks for the reason and does not submit', async () => {
    const { user, onSubmit } = renderDialog();

    await user.type(screen.getByLabelText(/N\.º de inscripción/), '900');
    await user.click(screen.getByRole('button', { name: 'Inscribir' }));

    expect(await screen.findByText('Escribí el motivo para poder inscribir.')).toBeInTheDocument();
    expect(onSubmit).not.toHaveBeenCalled();
  });

  it('given a blank reason made of spaces, when submitting, then it is still required', async () => {
    const { user, onSubmit } = renderDialog();

    await user.type(screen.getByLabelText(/N\.º de inscripción/), '900');
    await user.type(screen.getByLabelText(/Motivo/), '   ');
    await user.click(screen.getByRole('button', { name: 'Inscribir' }));

    expect(await screen.findByText('Escribí el motivo para poder inscribir.')).toBeInTheDocument();
    expect(onSubmit).not.toHaveBeenCalled();
  });

  it('given no enrollment number, when submitting, then it asks for it', async () => {
    const { user, onSubmit } = renderDialog();

    await user.type(screen.getByLabelText(/Motivo/), 'Fuera de término');
    await user.click(screen.getByRole('button', { name: 'Inscribir' }));

    expect(await screen.findByText('Indicá el número de la inscripción a la cursada.')).toBeInTheDocument();
    expect(onSubmit).not.toHaveBeenCalled();
  });

  it('given a reason and skipped checks, when submitting, then the payload lists the skipped checks', async () => {
    const { user, onSubmit } = renderDialog();

    await user.type(screen.getByLabelText(/N\.º de inscripción/), '900');
    await user.click(screen.getByRole('checkbox', { name: /Correlativas/ }));
    expect(screen.getByText('Se omitirán: Correlativas.')).toBeInTheDocument();
    await user.click(screen.getByRole('checkbox', { name: /Ventana de inscripción/ }));
    await user.type(screen.getByLabelText(/Motivo/), '  Presentó la constancia fuera de término ');
    await user.click(screen.getByRole('button', { name: 'Inscribir' }));

    expect(onSubmit).toHaveBeenCalledWith({
      programSectionEnrollmentId: 900,
      reason: 'Presentó la constancia fuera de término',
      skippedChecks: ['PREREQUISITES', 'REGISTRATION_WINDOW'],
    });
  });

  it('given a course enrollment, when submitting, then the course field is used', async () => {
    const { user, onSubmit } = renderDialog();

    await user.selectOptions(screen.getByLabelText('Tipo de cursada'), 'COURSE');
    await user.type(screen.getByLabelText(/N\.º de inscripción/), '7');
    await user.type(screen.getByLabelText(/Motivo/), 'Motivo');
    await user.click(screen.getByRole('button', { name: 'Inscribir' }));

    expect(onSubmit).toHaveBeenCalledWith({ courseSectionEnrollmentId: 7, reason: 'Motivo', skippedChecks: [] });
  });

  it('given debt and attempts, then they are always controlled and cannot be skipped', () => {
    renderDialog();

    expect(screen.getAllByText('Siempre se controla.')).toHaveLength(2);
    expect(screen.queryByRole('checkbox', { name: /Deuda/ })).not.toBeInTheDocument();
  });

  it('given a server error, then the translated message is shown', () => {
    renderDialog({ error: Object.assign(new Error('x'), { code: 'EXAM_BOARD_REGISTRATION_WINDOW_CLOSED', status: 409 }) });

    expect(screen.getByRole('alert')).toHaveTextContent('Ya no se puede inscribir a esta mesa de examen.');
  });
});
