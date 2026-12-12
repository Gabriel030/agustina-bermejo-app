import { lazyPage } from '@/routes/lazyPage';

const Interesados = lazyPage(() => import('@/features/crm/pages/Interesados'), 'Interesados');
const MisTareas = lazyPage(() => import('@/features/crm/pages/MisTareas'), 'MisTareas');

const CRM_ROLES = ['preceptor', 'administrativo', 'director', 'subdirector'];

export const routes = {
  public: [],
  shared: [],
  role: [
    { roles: CRM_ROLES, path: 'crm/interesados', trail: [['CRM'], ['Interesados']], element: <Interesados /> },
    { roles: CRM_ROLES, path: 'crm/mis-tareas', trail: [['CRM'], ['Mis tareas']], element: <MisTareas /> },
  ],
};
