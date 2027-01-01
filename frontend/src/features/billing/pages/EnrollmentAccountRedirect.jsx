import { Navigate, useLocation, useParams } from 'react-router-dom';

export function EnrollmentAccountRedirect({ type }) {
  const { enrollmentId } = useParams();
  const { search, state } = useLocation();
  const params = new URLSearchParams(search);
  params.set('carrera', `${type}:${enrollmentId}`);
  return <Navigate to={{ pathname: '/alumno/pagos', search: `?${params}` }} state={state} replace />;
}
