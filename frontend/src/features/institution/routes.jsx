import { lazyPage } from '@/routes/lazyPage';
const DirectorInstitutionSettings = lazyPage(() => import('@/features/institution/pages/DirectorInstitutionSettings'), 'DirectorInstitutionSettings');
const WhatsAppApiPage = lazyPage(() => import('@/features/institution/whatsapp/WhatsAppApiPage'), 'WhatsAppApiPage');

export const routes = {
  public: [],
  shared: [],
  role: [
    { roles: ['director'], path: 'ajustes-del-instituto', trail: [['Ajustes del instituto']], element: <DirectorInstitutionSettings /> },
    { roles: ['director'], path: 'whatsapp', trail: [['WhatsApp']], element: <WhatsAppApiPage /> },
  ],
};
