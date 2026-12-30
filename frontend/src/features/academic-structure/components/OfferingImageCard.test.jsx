import { render, screen } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { OfferingImageCard } from './OfferingImageCard';
import { useMyPermissions } from '@/hooks/useMyPermissions';

vi.mock('@/hooks/useMyPermissions', () => ({ useMyPermissions: vi.fn() }));

const PERMISSION = 'academicstructure.manage_courses';

function renderCard(imageUrl) {
  return render(
    <QueryClientProvider client={new QueryClient()}>
      <OfferingImageCard resource="courses" id="1" imageUrl={imageUrl} permission={PERMISSION} />
    </QueryClientProvider>,
  );
}

describe('OfferingImageCard', () => {
  beforeEach(() => {
    useMyPermissions.mockReturnValue({ permissionCodes: new Set([PERMISSION]) });
  });

  it('offersToUploadWhenThereIsNoImage', () => {
    renderCard(null);
    expect(screen.getByRole('button', { name: /subir imagen/i })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /quitar/i })).not.toBeInTheDocument();
  });

  it('offersToChangeAndRemoveAnExistingImage', () => {
    renderCard('/public/offering-images/a.jpg');
    expect(screen.getByRole('button', { name: /cambiar imagen/i })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /quitar/i })).toBeInTheDocument();
  });

  it('hidesTheCardWithoutPermissionAndWithoutImage', () => {
    useMyPermissions.mockReturnValue({ permissionCodes: new Set() });
    const { container } = renderCard(null);
    expect(container).toBeEmptyDOMElement();
  });
});
