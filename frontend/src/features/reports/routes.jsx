import { lazyPage } from '@/routes/lazyPage';

const ReportCatalogPage = lazyPage(() => import('@/features/reports/pages/ReportCatalogPage'), 'ReportCatalogPage');
const StatusMatrixPage = lazyPage(() => import('@/features/reports/pages/StatusMatrixPage'), 'StatusMatrixPage');
const StudentRosterPage = lazyPage(() => import('@/features/reports/pages/StudentRosterPage'), 'StudentRosterPage');
const RegularNotAttendingPage = lazyPage(() => import('@/features/reports/pages/RegularNotAttendingPage'), 'RegularNotAttendingPage');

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
    {
      roles: ['administrativo', 'director'],
      path: 'reportes/nomina-de-alumnos',
      trail: [['Reportes', 'reportes'], ['Nómina de alumnos']],
      element: <StudentRosterPage />,
    },
    {
      roles: ['administrativo', 'director'],
      path: 'reportes/regulares-sin-cursar',
      trail: [['Reportes', 'reportes'], ['Alumnos regulares sin materias en curso']],
      element: <RegularNotAttendingPage />,
    },
  ],
};
