import { lazyPage } from '@/routes/lazyPage';

const InformativeSessionsManagement = lazyPage(
  () => import('@/features/informative-sessions/pages/InformativeSessionsManagement'),
  'InformativeSessionsManagement',
);

const InformativeSessionRegistrants = lazyPage(
  () => import('@/features/informative-sessions/pages/InformativeSessionRegistrants'),
  'InformativeSessionRegistrants',
);

export const routes = {
  public: [],
  shared: [],
  role: [{ roles: ['preceptor', 'director'], path: 'reuniones-informativas', trail: [['Reuniones informativas']], element: <InformativeSessionsManagement /> },
    {
      roles: ['preceptor', 'director'],
      path: 'reuniones-informativas/:sessionId/inscriptos',
      trail: [['Reuniones informativas', 'reuniones-informativas'], ['Inscriptos']],
      element: <InformativeSessionRegistrants />,
    },
  ],
};
