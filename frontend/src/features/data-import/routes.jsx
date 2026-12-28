import { lazyPage } from '@/routes/lazyPage';
import { PAGE_TRAIL } from '@/routes/trails';
const DataImportListPage = lazyPage(() => import('@/features/data-import/pages/DataImportListPage'), 'DataImportListPage');
const DataImportNewPage = lazyPage(() => import('@/features/data-import/pages/DataImportNewPage'), 'DataImportNewPage');
const DataImportDetailPage = lazyPage(() => import('@/features/data-import/pages/DataImportDetailPage'), 'DataImportDetailPage');
const DataImportRollbackPage = lazyPage(() => import('@/features/data-import/pages/DataImportRollbackPage'), 'DataImportRollbackPage');

export const routes = {
  public: [],
  shared: [],
  role: [
    { roles: ['director'], path: 'importacion-inicial', permission: 'dataimport.read', trail: [['Importación inicial']], element: <DataImportListPage /> },
    { roles: ['director'], path: 'importacion-inicial/nueva', permission: 'dataimport.read', trail: PAGE_TRAIL, element: <DataImportNewPage /> },
    { roles: ['director'], path: 'importacion-inicial/:id', permission: 'dataimport.read', trail: PAGE_TRAIL, element: <DataImportDetailPage /> },
    { roles: ['director'], path: 'importacion-inicial/:id/deshacer', permission: 'dataimport.read', trail: PAGE_TRAIL, element: <DataImportRollbackPage /> },
  ],
};
