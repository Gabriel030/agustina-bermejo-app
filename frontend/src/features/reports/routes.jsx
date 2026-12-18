import { lazyPage } from '@/routes/lazyPage';

const ReportCatalogPage = lazyPage(() => import('@/features/reports/pages/ReportCatalogPage'), 'ReportCatalogPage');
const StatusMatrixPage = lazyPage(() => import('@/features/reports/pages/StatusMatrixPage'), 'StatusMatrixPage');

export const routes = {
  public: [],
  shared: [],
  role: [
    { roles: ['administrativo', 'director'], path: 'reportes', trail: [['Reportes']], element: <ReportCatalogPage /> },
    {
      roles: ['administrativo', 'director'],
      path: 'reportes/matriz-de-estados',
      trail: [['Reportes', 'reportes'], ['Matriz de estados por materia']],
      element: <StatusMatrixPage />,
    },
  ],
};
