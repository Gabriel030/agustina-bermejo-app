import { lazyPage } from '@/routes/lazyPage';
const DocenteTomarAsistencia = lazyPage(() => import('@/features/attendance/pages/DocenteTomarAsistencia'), 'DocenteTomarAsistencia');
const SolicitudesAsistencia = lazyPage(() => import('@/features/attendance/pages/SolicitudesAsistencia'), 'SolicitudesAsistencia');
const AttendanceSettingsPage = lazyPage(() => import('@/features/attendance/pages/AttendanceSettingsPage'), 'AttendanceSettingsPage');
const ClassBookPage = lazyPage(() => import('@/features/attendance/pages/ClassBookPage'), 'ClassBookPage');
const AttendanceRiskListPage = lazyPage(() => import('@/features/attendance/pages/AttendanceRiskListPage'), 'AttendanceRiskListPage');

export const routes = {
  public: [],
  shared: [],
  role: [
    { roles: ['docente'], path: 'tomar-asistencia', trail: [['Tomar asistencia']], element: <DocenteTomarAsistencia /> },
    { roles: ['preceptor', 'administrativo', 'director'], path: 'solicitudes-de-asistencia', trail: [['Solicitudes de asistencia']], element: <SolicitudesAsistencia /> },
    { roles: ['preceptor', 'administrativo', 'director'], path: 'asistencia/en-riesgo', trail: [['Alumnos en riesgo']], element: <AttendanceRiskListPage /> },
    { roles: ['director'], path: 'configuracion-de-asistencia', trail: [['Configuración de asistencia']], element: <AttendanceSettingsPage /> },
    { roles: ['docente', 'preceptor', 'administrativo', 'director'], path: 'libro-de-temas/:sectionId', trail: [['Libro de temas']], element: <ClassBookPage /> },
  ],
};
