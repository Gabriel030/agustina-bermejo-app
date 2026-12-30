import { Navigate } from 'react-router-dom';
import { lazyPage } from '@/routes/lazyPage';
const Institutos = lazyPage(() => import('@/features/platform/pages/Institutos'), 'Institutos');
const InstitutoDetalle = lazyPage(() => import('@/features/platform/pages/InstitutoDetalle'), 'InstitutoDetalle');
const NuevoInstituto = lazyPage(() => import('@/features/platform/pages/NuevoInstituto'), 'NuevoInstituto');
const PrimerDirector = lazyPage(() => import('@/features/platform/pages/PrimerDirector'), 'PrimerDirector');
const FeedbackInbox = lazyPage(() => import('@/features/platform/pages/FeedbackInbox'), 'FeedbackInbox');
const ModulosPlataforma = lazyPage(() => import('@/features/platform/pages/ModulosPlataforma'), 'ModulosPlataforma');

export const routes = {
  public: [],
  shared: [],
  role: [
    { roles: ['platform_admin'], path: 'inicio', public: true, element: <Navigate to="/platform_admin/institutos" replace /> },
    { roles: ['platform_admin'], path: 'institutos', public: true, trail: [['Institutos']], element: <Institutos /> },
    { roles: ['platform_admin'], path: 'institutos/nuevo', public: true, trail: [['Institutos', 'institutos'], ['Nuevo instituto']], element: <NuevoInstituto /> },
    { roles: ['platform_admin'], path: 'institutos/:instituteId', public: true, trail: [['Institutos', 'institutos'], ['Detalle']], element: <InstitutoDetalle /> },
    { roles: ['platform_admin'], path: 'modulos', public: true, trail: [['Módulos']], element: <ModulosPlataforma /> },
    { roles: ['platform_admin'], path: 'feedback', public: true, trail: [['Feedback']], element: <FeedbackInbox /> },
    { roles: ['platform_admin'], path: 'primer-director', public: true, trail: [['Primer director']], element: <PrimerDirector /> },
  ],
};
