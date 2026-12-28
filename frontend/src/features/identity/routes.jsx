import { Navigate } from 'react-router-dom';
import { Login } from '@/features/identity/pages/Login';
import { Registrarse } from '@/features/identity/pages/Registrarse';
import { ForgotPassword } from '@/features/identity/pages/ForgotPassword';
import { ForcedPasswordChange } from '@/features/identity/pages/ForcedPasswordChange';
import { ActivateAccount } from '@/features/identity/pages/ActivateAccount';
import { VerificacionEmail } from '@/features/identity/pages/VerificacionEmail';
import { ReviewEmailChangePage } from '@/features/identity/pages/ReviewEmailChangePage';
import { BajaComunicaciones } from '@/features/identity/pages/BajaComunicaciones';
import { ConfirmarResponsable } from '@/features/identity/pages/ConfirmarResponsable';
import { PrivacyPage, TermsPage } from '@/features/identity/legal/LegalDocumentPage';
import { NoAutorizado } from '@/pages/NoAutorizado';
import { lazyPage } from '@/routes/lazyPage';
import { HOOK_TRAIL } from '@/routes/trails';
const MiPerfil = lazyPage(() => import('@/features/identity/pages/MiPerfil'), 'MiPerfil');
const LegajoAlumno = lazyPage(() => import('@/features/identity/pages/LegajoAlumno'), 'LegajoAlumno');
const NuevoAlumno = lazyPage(() => import('@/features/identity/pages/NuevoAlumno'), 'NuevoAlumno');
const GestionPersonal = lazyPage(() => import('@/features/identity/pages/GestionPersonal'), 'GestionPersonal');
const LegajoPersonal = lazyPage(() => import('@/features/identity/pages/LegajoPersonal'), 'LegajoPersonal');

export const routes = {
  public: [
    { path: '/login', element: <Login /> },
    { path: '/registrarse', element: <Registrarse /> },
    { path: '/olvide-mi-contrasena', element: <ForgotPassword /> },
    { path: '/cambiar-contrasena', element: <ForcedPasswordChange /> },
    { path: '/activar', element: <ActivateAccount /> },
    { path: '/verificar-email', element: <VerificacionEmail /> },
    { path: '/revisar-cambio-email', element: <ReviewEmailChangePage /> },
    { path: '/cancelar-cambio-email', element: <ReviewEmailChangePage mode="cancel" /> },
    { path: '/baja', element: <BajaComunicaciones /> },
    { path: '/no-autorizado', element: <NoAutorizado /> },
    { path: '/legal/terminos', element: <TermsPage /> },
    { path: '/legal/privacidad', element: <PrivacyPage /> },
    { path: '/confirmar-responsable', element: <ConfirmarResponsable /> },
  ],
  shared: [{ path: '/perfil', trail: [['Mi perfil']], element: <MiPerfil /> }],
  role: [
    { roles: ['administrativo', 'director'], path: 'personal', permission: 'identity.read_staff', trail: [['Personal']], element: <GestionPersonal /> },
    { roles: ['administrativo', 'director'], path: 'personal/:id', permission: 'identity.read_staff', trail: HOOK_TRAIL, element: <LegajoPersonal /> },
    { roles: ['preceptor', 'administrativo', 'director'], path: 'alumnos/:id', permission: 'identity.read_students', trail: HOOK_TRAIL, element: <LegajoAlumno /> },
    { roles: ['preceptor', 'administrativo', 'director'], path: 'alumnos/nuevo', permission: 'identity.read_students', trail: [['Alumnos', 'alumnos'], ['Nuevo alumno']], element: <NuevoAlumno /> },
    { roles: ['alumno'], path: 'opciones', public: true, element: <Navigate to="/perfil" replace /> },
  ],
};
