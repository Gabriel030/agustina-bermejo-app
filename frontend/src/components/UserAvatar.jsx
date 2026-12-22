import { cn } from '@/lib/utils';
import { usePerfilPropio, useAvatar } from '@/features/identity';

function initialsOf(user) {
  return `${user?.nombre?.[0] ?? ''}${user?.apellido?.[0] ?? ''}`.toUpperCase();
}

export function UserAvatar({ usuario, className }) {
  const { data: perfil } = usePerfilPropio();
  const { data: avatarUrl } = useAvatar(!!perfil && !!perfil.hasAvatar);
  return (
    <span aria-hidden="true" className={cn('flex h-8 w-8 shrink-0 items-center justify-center overflow-hidden rounded-control bg-accent-soft font-heading text-size-13 font-bold text-(--accent)', className)}>
      {avatarUrl ? <img src={avatarUrl} alt="" className="h-full w-full object-cover" /> : initialsOf(usuario)}
    </span>
  );
}
