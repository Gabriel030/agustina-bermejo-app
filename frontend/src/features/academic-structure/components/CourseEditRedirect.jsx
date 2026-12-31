import { Navigate, useParams } from 'react-router-dom';

export function CourseEditRedirect() {
  const { id } = useParams();
  return <Navigate to={`/gestion-academica/cursos/${id}`} replace />;
}
