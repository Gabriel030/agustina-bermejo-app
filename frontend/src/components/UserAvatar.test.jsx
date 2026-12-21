import { render, screen } from '@testing-library/react';
import { describe, expect, it, vi } from 'vitest';
import { UserAvatar } from '@/components/UserAvatar';

const mocks = vi.hoisted(() => ({ perfil: { hasAvatar: false }, url: undefined }));

vi.mock('@/features/identity', () => ({
  usePerfilPropio: () => ({ data: mocks.perfil }),
  useAvatar: () => ({ data: mocks.url }),
}));

describe('UserAvatar', () => {
  it('shows initials when the user has no photo', () => {
    mocks.url = undefined;
    render(<UserAvatar usuario={{ nombre: 'Ana', apellido: 'Paz' }} />);
    expect(screen.getByText('AP')).toBeInTheDocument();
  });

  it('shows the uploaded photo instead of initials', () => {
    mocks.perfil = { hasAvatar: true };
    mocks.url = 'blob:photo';
    const { container } = render(<UserAvatar usuario={{ nombre: 'Ana', apellido: 'Paz' }} />);
    expect(container.querySelector('img')).toHaveAttribute('src', 'blob:photo');
    expect(screen.queryByText('AP')).toBeNull();
  });
});
