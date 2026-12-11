import { useState } from 'react';
import { describe, expect, it } from 'vitest';
import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { ClassroomModuleSelector } from './ClassroomModuleSelector';
import { SHIFTS, buildModules } from '@/features/academic-structure/lib/classroomModules';

const MORNING = SHIFTS.find((shift) => shift.id === 'MORNING');

function Harness({ initial = [] }) {
  const [selection, setSelection] = useState(initial);
  return <ClassroomModuleSelector shift={MORNING} selection={selection} onChange={setSelection} />;
}

describe('ClassroomModuleSelector', () => {
  it('shows every module of the shift with its number and time range', () => {
    render(<Harness />);

    const group = screen.getByRole('group', { name: 'Módulos del turno' });
    const modules = buildModules(MORNING);

    expect(within(group).getAllByRole('button')).toHaveLength(modules.length);
    modules.forEach((module) => {
      const button = within(group).getByRole('button', {
        name: `Módulo ${module.index + 1}, ${module.startTime} a ${module.endTime}`,
      });
      expect(button).toHaveTextContent(`Módulo ${module.index + 1}`);
      expect(button).toHaveTextContent(`${module.startTime}–${module.endTime}`);
    });
  });

  it('sizes its columns by the width of its container and not by the window', () => {
    const { container } = render(<Harness />);

    const group = screen.getByRole('group', { name: 'Módulos del turno' });

    expect(container.firstChild).toHaveClass('@container');
    expect(group.className).not.toMatch(/(^|\s)(sm|md|lg|xl|2xl):/);
    expect(group).toHaveClass('grid-cols-2', '@sm:grid-cols-3', '@2xl:grid-cols-6');
  });

  it('marks the chosen modules and reports the selected range', async () => {
    const user = userEvent.setup();
    render(<Harness />);

    await user.click(screen.getByRole('button', { name: /^Módulo 1,/ }));
    await user.click(screen.getByRole('button', { name: /^Módulo 2,/ }));

    expect(screen.getByRole('button', { name: /^Módulo 1,/ })).toHaveAttribute('aria-pressed', 'true');
    expect(screen.getByRole('button', { name: /^Módulo 2,/ })).toHaveAttribute('aria-pressed', 'true');
    expect(screen.getByRole('button', { name: /^Módulo 3,/ })).toHaveAttribute('aria-pressed', 'false');
    expect(screen.getByText(/2 de 3 módulos mínimos/)).toBeInTheDocument();
  });

  it('clears the selection', async () => {
    const user = userEvent.setup();
    render(<Harness initial={[0, 1, 2]} />);

    await user.click(screen.getByRole('button', { name: 'Limpiar selección' }));

    expect(screen.queryByRole('button', { name: 'Limpiar selección' })).not.toBeInTheDocument();
    expect(screen.getByRole('button', { name: /^Módulo 1,/ })).toHaveAttribute('aria-pressed', 'false');
  });
});
