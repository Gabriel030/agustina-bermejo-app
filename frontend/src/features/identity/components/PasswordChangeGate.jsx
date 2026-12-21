import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '@/context/AuthContext';
import { ForcedPasswordChange } from '@/features/identity/pages/ForcedPasswordChange';

export const PASSWORD_CHANGE_PATH = '/cambiar-contrasena';

export function PasswordChangeGate({ children }) {
  const { usuario } = useAuth();
  const { pathname } = useLocation();
  if (!usuario?.mustChangePassword) return children;
  if (pathname.startsWith(PASSWORD_CHANGE_PATH)) return <ForcedPasswordChange />;
  return <Navigate to={PASSWORD_CHANGE_PATH} replace />;
}
