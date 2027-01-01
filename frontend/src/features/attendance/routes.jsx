import { lazyPage } from '@/routes/lazyPage';
import { PAGE_TRAIL } from '@/routes/trails';
const DocenteTomarAsistencia = lazyPage(() => import('@/features/attendance/pages/DocenteTomarAsistencia'), 'DocenteTomarAsistencia');
const PreceptorTomarAsistencia = lazyPage(() => import('@/features/attendance/pages/PreceptorTomarAsistencia'), 'PreceptorTomarAsistencia');
const SolicitudesAsistencia = lazyPage(() => import('@/features/attendance/pages/SolicitudesAsistencia'), 'SolicitudesAsistencia');
const AttendanceSettingsPage = lazyPage(() => import('@/features/attendance/pages/AttendanceSettingsPage'), 'AttendanceSettingsPage');
const ClassBookPage = lazyPage(() => import('@/features/attendance/pages/ClassBookPage'), 'ClassBookPage');
const AttendanceRiskListPage = lazyPage(() => import('@/features/attendance/pages/AttendanceRiskListPage'), 'AttendanceRiskListPage');

export const routes = {
  public: [],
  shared: [],
  role: [
    { roles: ['docente'], path: 'tomar-asistencia', permission: 'attendance.record', trail: [['Tomar asistencia']], element: <DocenteTomarAsistencia /> },
    { roles: ['preceptor'], path: 'oferta-academica/ciclos/:cycleId/comisiones/:sectionId/asistencia', permission: 'attendance.cover_absent_teacher', screenName: 'Tomar asistencia de la comisión', trail: PAGE_TRAIL, element: <PreceptorTomarAsistencia /> },
    { roles: ['preceptor', 'administrativo', 'director'], path: 'solicitudes-de-asistencia', anyOf: ['attendance.read_change_requests', 'attendance.read_justifications'], trail: [['Solicitudes de asistencia']], element: <SolicitudesAsistencia /> },
    { roles: ['preceptor', 'administrativo', 'director'], path: 'asistencia/en-riesgo', permission: 'analytics.read_attendance_risk', trail: [['Alumnos en riesgo']], element: <AttendanceRiskListPage /> },
    { roles: ['director'], path: 'configuracion-de-asistencia', permission: 'attendance.manage_absence_types', trail: [['Configuración de asistencia']], element: <AttendanceSettingsPage /> },
    { roles: ['docente', 'preceptor', 'administrativo', 'director'], path: 'libro-de-temas/:sectionId', permission: 'attendance.read_section', trail: [['Libro de temas']], element: <ClassBookPage /> },
  ],
};
