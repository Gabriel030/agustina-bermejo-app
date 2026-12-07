import { lazyPage } from '@/routes/lazyPage';
const DocenteTomarAsistencia = lazyPage(() => import('@/features/attendance/pages/DocenteTomarAsistencia'), 'DocenteTomarAsistencia');
const SolicitudesAsistencia = lazyPage(() => import('@/features/attendance/pages/SolicitudesAsistencia'), 'SolicitudesAsistencia');
const AttendanceRiskListPage = lazyPage(() => import('@/features/attendance/pages/AttendanceRiskListPage'), 'AttendanceRiskListPage');

export const routes = {
  public: [],
  shared: [],
  role: [
    { roles: ['docente'], path: 'tomar-asistencia', element: <DocenteTomarAsistencia /> },
    { roles: ['preceptor', 'administrativo', 'director'], path: 'solicitudes-de-asistencia', element: <SolicitudesAsistencia /> },
    { roles: ['preceptor', 'administrativo', 'director'], path: 'asistencia/en-riesgo', element: <AttendanceRiskListPage /> },
  ],
};
