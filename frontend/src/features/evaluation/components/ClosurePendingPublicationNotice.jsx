import { Link } from 'react-router-dom';
import { Notice } from '@/components/Notice';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { useRoleBasePath } from '@/features/academic-structure';

const AUTHORIZE_PERMISSION = 'evaluation.authorize_grade_publication';

export function ClosurePendingPublicationNotice({ evaluations, className }) {
  const basePath = useRoleBasePath();
  const { permissionCodes } = useMyPermissions();
  if (!evaluations) return null;
  const canOpenInbox = permissionCodes?.has(AUTHORIZE_PERMISSION) ?? false;
  return (
    <Notice tone="warning" title="No se puede cerrar: hay notas sin publicar." className={className}>
      <span>Estas evaluaciones esperan la autorización de Dirección: {evaluations.join(', ')}.</span>{' '}
      {canOpenInbox ? (
        <Link to={`${basePath}/aprobaciones/notas-por-publicar`} className="font-semibold text-primary hover:underline">
          Ir a Notas por publicar
        </Link>
      ) : (
        <span>Cuando se publiquen, vas a poder volver a intentarlo.</span>
      )}
    </Notice>
  );
}
