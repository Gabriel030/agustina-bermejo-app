import { createContext, useContext } from 'react';

export const SyllabusReadOnlyContext = createContext(false);

export function useSyllabusReadOnly() {
  return useContext(SyllabusReadOnlyContext);
}
