import { lazyPage } from '@/routes/lazyPage';
const DirectorInstitutionSettings = lazyPage(() => import('@/features/institution/pages/DirectorInstitutionSettings'), 'DirectorInstitutionSettings');
const WhatsAppApiPage = lazyPage(() => import('@/features/institution/whatsapp/WhatsAppApiPage'), 'WhatsAppApiPage');

export const routes = {
  public: [],
  shared: [],
  role: [
    { roles: ['director'], path: 'ajustes-del-instituto', permission: 'identity.read_academic_settings', trail: [['Ajustes del instituto']], element: <DirectorInstitutionSettings /> },
    { roles: ['director'], path: 'whatsapp', permission: 'platform.read_whatsapp_settings', trail: [['WhatsApp']], element: <WhatsAppApiPage /> },
  ],
};
