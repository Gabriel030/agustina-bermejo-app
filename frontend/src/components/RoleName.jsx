import { useRoleCatalog } from '@/hooks/useRoleCatalog';

export function RoleName({ code }) {
  const { labelOf } = useRoleCatalog();
  return labelOf(code);
}
