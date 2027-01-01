import { afterEach, describe, expect, it, vi } from 'vitest';
import { render, screen, within } from '@testing-library/react';
import { ReviewChangesDialog } from '@/features/permissions/components/ReviewChangesDialog';
import { restoreViewport, useCompactViewport } from '@/test/compactViewport';

const catalogIndex = new Map([['announcement.create', { description: 'Crear avisos', module: 'announcement', sensitive: false }]]);
const changes = [{ role: 'PRECEPTOR', permissionCode: 'announcement.create', granted: false }];

function renderDialog(overrides = {}) {
  return render(
    <ReviewChangesDialog
      open
      onClose={vi.fn()}
      changes={changes}
      catalogIndex={catalogIndex}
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
    expect(within(screen.getByRole('table')).getByText('Crear avisos')).toBeInTheDocument();
  });

  it('showsTheChangesAsCardsOnCompactScreens', () => {
    useCompactViewport();
    renderDialog();
    expect(screen.queryByRole('table')).not.toBeInTheDocument();
    const card = screen.getByText('Crear avisos').closest('li');
    expect(within(card).getByText('Crear avisos')).toBeInTheDocument();
    expect(within(card).getByText('Con permiso')).toBeInTheDocument();
  });

  it('announcesTheSaveFailureAsAnAlert', () => {
    renderDialog({ error: { title: 'No se pudo guardar.', message: 'Probá de nuevo.' } });
    expect(screen.getByRole('alert')).toHaveTextContent('No se pudo guardar. Probá de nuevo.');
  });

  it('warnsHowManyPersonalPermissionsWillBeArchived', () => {
    renderDialog({ redundantExtensionCount: 2 });
    expect(screen.getByText('Al guardar se archivan 2 permisos propios de personas, porque dejan de tener efecto.')).toBeInTheDocument();
  });
});
