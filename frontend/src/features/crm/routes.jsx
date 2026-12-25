import { lazyPage } from '@/routes/lazyPage';

const Resumen = lazyPage(() => import('@/features/crm/pages/Resumen'), 'Resumen');
const Tablero = lazyPage(() => import('@/features/crm/pages/Tablero'), 'Tablero');
const Interesados = lazyPage(() => import('@/features/crm/pages/Interesados'), 'Interesados');
const MisTareas = lazyPage(() => import('@/features/crm/pages/MisTareas'), 'MisTareas');
const Contactos = lazyPage(() => import('@/features/crm/pages/Contactos'), 'Contactos');
const Ofertas = lazyPage(() => import('@/features/crm/pages/Ofertas'), 'Ofertas');
const Presupuesto = lazyPage(() => import('@/features/crm/pages/Presupuesto'), 'Presupuesto');
const PresupuestoDetalle = lazyPage(() => import('@/features/crm/pages/PresupuestoDetalle'), 'PresupuestoDetalle');
const Cobranza = lazyPage(() => import('@/features/crm/pages/Cobranza'), 'Cobranza');
const Campaigns = lazyPage(() => import('@/features/crm/pages/Campaigns'), 'Campaigns');
const CampaignCreate = lazyPage(() => import('@/features/crm/pages/CampaignCreate'), 'CampaignCreate');
const CampaignDetail = lazyPage(() => import('@/features/crm/pages/CampaignDetail'), 'CampaignDetail');

const CRM_ROLES = ['preceptor', 'administrativo', 'director', 'subdirector'];

export const routes = {
  public: [],
  shared: [],
  role: [
    { roles: CRM_ROLES, path: 'crm/resumen', trail: [['Resumen']], element: <Resumen /> },
    { roles: CRM_ROLES, path: 'crm/tablero', trail: [['Tablero']], element: <Tablero /> },
    { roles: CRM_ROLES, path: 'crm/interesados', trail: [['Interesados']], element: <Interesados /> },
    { roles: CRM_ROLES, path: 'crm/mis-tareas', trail: [['Mis tareas']], element: <MisTareas /> },
    { roles: CRM_ROLES, path: 'crm/contactos', trail: [['Contactos']], element: <Contactos /> },
    { roles: CRM_ROLES, path: 'crm/ofertas', trail: [['Ofertas']], element: <Ofertas /> },
    { roles: CRM_ROLES, path: 'crm/presupuesto', trail: [['Presupuesto']], element: <Presupuesto /> },
    { roles: CRM_ROLES, path: 'crm/presupuesto/:budgetId', trail: [['Presupuesto', 'crm/presupuesto'], ['Movimientos']], element: <PresupuestoDetalle /> },
    { roles: CRM_ROLES, path: 'crm/cobranza', trail: [['Cobranza']], element: <Cobranza /> },
    { roles: CRM_ROLES, path: 'crm/campanias', trail: [['Campañas']], element: <Campaigns /> },
    { roles: CRM_ROLES, path: 'crm/campanias/nueva', trail: [['Campañas', 'crm/campanias'], ['Nueva campaña']], element: <CampaignCreate /> },
    { roles: CRM_ROLES, path: 'crm/campanias/:campaignId', trail: [['Campañas', 'crm/campanias'], ['Detalle']], element: <CampaignDetail /> },
  ],
};
