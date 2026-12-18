import { Navigate, useSearchParams } from 'react-router-dom';

export function ApprovalsTypeRedirect({ type }) {
  const [searchParams] = useSearchParams();
  const next = new URLSearchParams(searchParams);
  next.set('tipo', type);
  return <Navigate replace to={{ pathname: '/director/aprobaciones', search: next.toString() }} />;
}
