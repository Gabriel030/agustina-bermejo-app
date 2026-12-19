import { useLocation } from 'react-router-dom';

export function useRegistrantsPath() {
  const { pathname } = useLocation();
  const base = pathname.replace(/\/+$/, '');
  return (sessionId) => `${base}/${sessionId}/inscriptos`;
}
