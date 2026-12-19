import { lazyPage } from '@/routes/lazyPage';
const CohortRetentionPage = lazyPage(() => import('@/features/analytics/pages/CohortRetentionPage'), 'CohortRetentionPage');
const CombinedRiskPage = lazyPage(() => import('@/features/analytics/pages/CombinedRiskPage'), 'CombinedRiskPage');

export const routes = {
  public: [],
  shared: [],
  role: [
    { roles: ['administrativo', 'director'], path: 'analitica/retencion-por-cohorte', trail: [['Retención por cohorte']], element: <CohortRetentionPage /> },
    { roles: ['subdirector', 'director'], path: 'analitica/riesgo-combinado', trail: [['Riesgo combinado']], element: <CombinedRiskPage /> },
  ],
};
