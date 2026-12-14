import { lazyPage } from '@/routes/lazyPage';

const ReportCatalogPage = lazyPage(() => import('@/features/reports/pages/ReportCatalogPage'), 'ReportCatalogPage');

export const routes = {
  public: [],
  shared: [],
  role: [{ roles: ['administrativo', 'director'], path: 'reportes', trail: [['Reportes']], element: <ReportCatalogPage /> }],
};
