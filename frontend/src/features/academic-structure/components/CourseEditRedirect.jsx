import { Navigate, useParams } from 'react-router-dom';
import { useRoleBasePath } from '@/features/academic-structure/hooks/useRoleBasePath';

export function CourseEditRedirect() {
  const { id } = useParams();
  return <Navigate to={`${useRoleBasePath()}/gestion-academica/cursos/${id}`} replace />;
}
