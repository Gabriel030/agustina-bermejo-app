import { useAuth } from '@/context/AuthContext';

export function useCanChangeGradeCircuit() {
  const { usuario } = useAuth();
  const roles = usuario?.roles ?? [];
  return roles.includes('DIRECTOR') || roles.includes('SUBDIRECTOR');
}
