import { lazyPage } from '@/routes/lazyPage';

const InformativeSessionsManagement = lazyPage(
  () => import('@/features/informative-sessions/pages/InformativeSessionsManagement'),
  'InformativeSessionsManagement',
);

export const routes = {
  public: [],
  shared: [],
  role: [{ roles: ['preceptor', 'director'], path: 'reuniones-informativas', trail: [['Reuniones informativas']], element: <InformativeSessionsManagement /> }],
};
