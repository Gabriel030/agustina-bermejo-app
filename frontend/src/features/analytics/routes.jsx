import { lazyPage } from '@/routes/lazyPage';
const CohortRetentionPage = lazyPage(() => import('@/features/analytics/pages/CohortRetentionPage'), 'CohortRetentionPage');

export const routes = {
  public: [],
  shared: [],
  role: [
    { roles: ['administrativo', 'director'], path: 'analitica/retencion-por-cohorte', trail: [['Retención por cohorte']], element: <CohortRetentionPage /> },
  ],
};
