import { lazyPage } from '@/routes/lazyPage';
import { HOOK_TRAIL, PAGE_TRAIL } from '@/routes/trails';
const DocenteComisionDetalle = lazyPage(() => import('@/features/announcements/pages/DocenteComisionDetalle'), 'DocenteComisionDetalle');
const AvisoWizard = lazyPage(() => import('@/features/announcements/pages/AvisoWizard'), 'AvisoWizard');
const AvisoEditar = lazyPage(() => import('@/features/announcements/pages/AvisoEditar'), 'AvisoEditar');
const StaffSectionAnnouncements = lazyPage(() => import('@/features/announcements/pages/StaffSectionAnnouncements'), 'StaffSectionAnnouncements');
const StaffAnnouncementReaders = lazyPage(() => import('@/features/announcements/pages/StaffAnnouncementReaders'), 'StaffAnnouncementReaders');

export const routes = {
  public: [],
  shared: [],
  role: [
    { roles: ['docente'], path: 'mis-comisiones/:sectionId', trail: HOOK_TRAIL, element: <DocenteComisionDetalle /> },
    { roles: ['docente'], path: 'mis-comisiones/:sectionId/avisos/nuevo', trail: HOOK_TRAIL, element: <AvisoWizard /> },
    { roles: ['docente'], path: 'mis-comisiones/:sectionId/avisos/:avisoId/editar', trail: HOOK_TRAIL, element: <AvisoEditar /> },
    { roles: ['preceptor', 'director'], path: 'oferta-academica/ciclos/:cycleId/comisiones/:sectionId/avisos', trail: PAGE_TRAIL, element: <StaffSectionAnnouncements /> },
    { roles: ['preceptor', 'director'], path: 'oferta-academica/ciclos/:cycleId/comisiones/:sectionId/avisos/:announcementId', trail: PAGE_TRAIL, element: <StaffAnnouncementReaders /> },
  ],
};
