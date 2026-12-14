import { lazyPage } from '@/routes/lazyPage';

const Resumen = lazyPage(() => import('@/features/crm/pages/Resumen'), 'Resumen');
const Tablero = lazyPage(() => import('@/features/crm/pages/Tablero'), 'Tablero');
const Interesados = lazyPage(() => import('@/features/crm/pages/Interesados'), 'Interesados');
const MisTareas = lazyPage(() => import('@/features/crm/pages/MisTareas'), 'MisTareas');

const CRM_ROLES = ['preceptor', 'administrativo', 'director', 'subdirector'];

export const routes = {
  public: [],
  shared: [],
  role: [
    { roles: CRM_ROLES, path: 'crm/resumen', trail: [['CRM'], ['Resumen']], element: <Resumen /> },
    { roles: CRM_ROLES, path: 'crm/tablero', trail: [['CRM'], ['Tablero']], element: <Tablero /> },
    { roles: CRM_ROLES, path: 'crm/interesados', trail: [['CRM'], ['Interesados']], element: <Interesados /> },
    { roles: CRM_ROLES, path: 'crm/mis-tareas', trail: [['CRM'], ['Mis tareas']], element: <MisTareas /> },
  ],
};
