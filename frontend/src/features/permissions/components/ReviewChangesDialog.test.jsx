import { afterEach, describe, expect, it, vi } from 'vitest';
import { render, screen, within } from '@testing-library/react';
import { ReviewChangesDialog } from '@/features/permissions/components/ReviewChangesDialog';
import { restoreViewport, useCompactViewport } from '@/test/compactViewport';

const catalogIndex = new Map([['announcement.create', { description: 'Crear avisos', module: 'announcement', sensitive: false }]]);
const grid = { modes: [{ role: 'PRECEPTOR', module: 'announcement', mode: 'ENFORCE' }] };
const changes = [{ role: 'PRECEPTOR', permissionCode: 'announcement.create', granted: false }];

function renderDialog(overrides = {}) {
  return render(
    <ReviewChangesDialog
      open
      onClose={vi.fn()}
      changes={changes}
      catalogIndex={catalogIndex}
      grid={grid}
      peopleByRole={new Map()}
      saving={false}
      error={null}
      onConfirm={vi.fn()}
      {...overrides}
    />,
  );
}

describe('ReviewChangesDialog', () => {
  afterEach(() => restoreViewport());

  it('showsTheChangesAsATableOnWideScreens', () => {
    renderDialog();
    expect(screen.getByRole('table')).toBeInTheDocument();
    expect(screen.getByRole('note')).toHaveTextContent('Hay cambios en módulos en modo Activo');
  });

  it('showsTheChangesAsCardsOnCompactScreens', () => {
    useCompactViewport();
    renderDialog();
    expect(screen.queryByRole('table')).not.toBeInTheDocument();
    const card = screen.getByText('Crear avisos').closest('li');
    expect(within(card).getByText('Crear avisos')).toBeInTheDocument();
    expect(within(card).getByText('Se aplica ya')).toBeInTheDocument();
  });

  it('announcesTheSaveFailureAsAnAlert', () => {
    renderDialog({ error: { title: 'No se pudo guardar.', message: 'Probá de nuevo.' } });
    expect(screen.getByRole('alert')).toHaveTextContent('No se pudo guardar. Probá de nuevo.');
  });
});
