import { createContext, useContext } from 'react';

export const PrimerosPasosContext = createContext({ canOpen: false, open: () => {} });

export function usePrimerosPasos() {
  return useContext(PrimerosPasosContext);
}
