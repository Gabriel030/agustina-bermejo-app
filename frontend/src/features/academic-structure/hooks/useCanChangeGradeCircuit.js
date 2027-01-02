import { useCanDoAction } from '@/hooks/useCanDoAction';

export function useCanChangeGradeCircuit() {
  return useCanDoAction('changeGradeCircuit');
}
