import { lazyPage } from '@/routes/lazyPage';
import { ApprovalsTypeRedirect } from '@/features/workspace/components/ApprovalsTypeRedirect';
import { HOOK_TRAIL, PAGE_TRAIL } from '@/routes/trails';
const PreceptorMesaExamen = lazyPage(() => import('@/features/evaluation/pages/PreceptorMesaExamen'), 'PreceptorMesaExamen');
const NuevoLlamadoMesa = lazyPage(() => import('@/features/evaluation/pages/NuevoLlamadoMesa'), 'NuevoLlamadoMesa');
const DirectorAprobacionesNotas = lazyPage(() => import('@/features/evaluation/pages/DirectorAprobacionesNotas'), 'DirectorAprobacionesNotas');
const DirectorEsquemasEvaluacion = lazyPage(() => import('@/features/evaluation/pages/DirectorEsquemasEvaluacion'), 'DirectorEsquemasEvaluacion');
const DirectorRevisarConfiguracion = lazyPage(() => import('@/features/evaluation/pages/DirectorRevisarConfiguracion'), 'DirectorRevisarConfiguracion');
const DocenteClosureSheet = lazyPage(() => import('@/features/evaluation/pages/DocenteClosureSheet'), 'DocenteClosureSheet');
const ClosureListPage = lazyPage(() => import('@/features/evaluation/pages/ClosureListPage'), 'ClosureListPage');
const StaffClosureSheet = lazyPage(() => import('@/features/evaluation/pages/StaffClosureSheet'), 'StaffClosureSheet');
const DirectorSectionGrades = lazyPage(() => import('@/features/evaluation/pages/DirectorSectionGrades'), 'DirectorSectionGrades');
const GradingRuleSimulatorPage = lazyPage(() => import('@/features/evaluation/pages/GradingRuleSimulatorPage'), 'GradingRuleSimulatorPage');
const GradingRuleSetListPage = lazyPage(() => import('@/features/evaluation/pages/GradingRuleSetListPage'), 'GradingRuleSetListPage');
const GradingRuleSetNewPage = lazyPage(() => import('@/features/evaluation/pages/GradingRuleSetNewPage'), 'GradingRuleSetNewPage');
const GradingRuleSetEditorPage = lazyPage(() => import('@/features/evaluation/pages/GradingRuleSetEditorPage'), 'GradingRuleSetEditorPage');

export const routes = {
  public: [],
  shared: [],
  role: [
    { roles: ['preceptor'], path: 'mesas-de-examen', permission: 'evaluation.read_exam_boards', trail: [['Mesas de examen']], element: <PreceptorMesaExamen /> },
    { roles: ['administrativo'], path: 'mesas-de-examen', permission: 'evaluation.read_exam_boards', trail: [['Mesas de examen']], element: <PreceptorMesaExamen role="administrativo" /> },
    { roles: ['docente'], path: 'mesas-de-examen', permission: 'evaluation.read_exam_boards', trail: [['Mesas de examen']], element: <PreceptorMesaExamen role="docente" /> },
    { roles: ['director'], path: 'mesas-de-examen', permission: 'evaluation.read_exam_boards', trail: [['Mesas de examen']], element: <PreceptorMesaExamen role="director" /> },
    { roles: ['preceptor'], path: 'mesas-de-examen/nuevo', anyOf: ['evaluation.manage_exam_boards', 'evaluation.read_exam_boards'], trail: PAGE_TRAIL, element: <NuevoLlamadoMesa role="preceptor" /> },
    { roles: ['administrativo'], path: 'mesas-de-examen/nuevo', anyOf: ['evaluation.manage_exam_boards', 'evaluation.read_exam_boards'], trail: PAGE_TRAIL, element: <NuevoLlamadoMesa role="administrativo" /> },
    { roles: ['director'], path: 'mesas-de-examen/nuevo', anyOf: ['evaluation.manage_exam_boards', 'evaluation.read_exam_boards'], trail: PAGE_TRAIL, element: <NuevoLlamadoMesa role="director" /> },
    { roles: ['docente'], path: 'mesas-de-examen/nuevo', anyOf: ['evaluation.manage_exam_boards', 'evaluation.read_exam_boards'], trail: PAGE_TRAIL, element: <NuevoLlamadoMesa role="docente" /> },
    { roles: ['docente'], path: 'mis-comisiones/:sectionId/cierre', permission: 'evaluation.read_closure_sheets', trail: PAGE_TRAIL, element: <DocenteClosureSheet /> },
    { roles: ['preceptor'], path: 'cierre-de-comision/:sectionId', permission: 'evaluation.read_closure_sheets', trail: PAGE_TRAIL, element: <StaffClosureSheet role="preceptor" /> },
    { roles: ['administrativo'], path: 'cierre-de-comision/:sectionId', permission: 'evaluation.read_closure_sheets', trail: PAGE_TRAIL, element: <StaffClosureSheet role="administrativo" /> },
    { roles: ['director'], path: 'cierre-de-comision/:sectionId', permission: 'evaluation.read_closure_sheets', trail: PAGE_TRAIL, element: <StaffClosureSheet role="director" /> },
    { roles: ['administrativo'], path: 'cierres-de-comision', permission: 'evaluation.read_commission_closures', trail: [['Cierres de comisión']], element: <ClosureListPage role="administrativo" /> },
    { roles: ['director'], path: 'cierres-de-comision', permission: 'evaluation.read_commission_closures', trail: [['Cierres de comisión']], element: <ClosureListPage role="director" /> },
    { roles: ['director'], path: 'esquemas-evaluacion', permission: 'evaluation.read_evaluation_settings', trail: [['Esquemas de evaluación']], element: <DirectorEsquemasEvaluacion /> },
    { roles: ['director', 'subdirector'], path: 'reglas-de-aprobacion', permission: 'evaluation.read_evaluation_settings', trail: [['Reglas de aprobación']], element: <GradingRuleSetListPage /> },
    { roles: ['director', 'subdirector'], path: 'reglas-de-aprobacion/probar', permission: 'evaluation.read_evaluation_settings', trail: [['Reglas de aprobación', 'reglas-de-aprobacion'], ['Probar reglas']], element: <GradingRuleSimulatorPage /> },
    { roles: ['director', 'subdirector'], path: 'reglas-de-aprobacion/nuevo', permission: 'evaluation.read_evaluation_settings', trail: [['Reglas de aprobación', 'reglas-de-aprobacion'], ['Nuevo conjunto']], element: <GradingRuleSetNewPage /> },
    { roles: ['director', 'subdirector'], path: 'reglas-de-aprobacion/:id', permission: 'evaluation.read_evaluation_settings', trail: [['Reglas de aprobación', 'reglas-de-aprobacion'], ['Editar conjunto']], element: <GradingRuleSetEditorPage /> },
    { roles: ['director'], path: 'revisar-configuracion/:sectionId', permission: 'evaluation.read_evaluation_settings', trail: HOOK_TRAIL, element: <DirectorRevisarConfiguracion /> },
    { roles: ['director'], path: 'aprobaciones/configuracion-evaluacion', permission: 'evaluation.read_evaluation_settings', trail: [['Aprobaciones', 'aprobaciones'], ['Configuración de evaluación']], element: <ApprovalsTypeRedirect type="configuracion-evaluacion" /> },
    { roles: ['director'], path: 'aprobaciones/notas-por-publicar', permission: 'evaluation.authorize_grade_publication', trail: [['Aprobaciones', 'aprobaciones'], ['Notas por publicar']], element: <ApprovalsTypeRedirect type="notas-por-publicar" /> },
    { roles: ['subdirector'], path: 'aprobaciones/notas-por-publicar', permission: 'evaluation.authorize_grade_publication', trail: [['Aprobaciones', 'aprobaciones'], ['Notas por publicar']], element: <DirectorAprobacionesNotas /> },
    { roles: ['director'], path: 'oferta-academica/ciclos/:cycleId/comisiones/:sectionId/notas', permission: 'evaluation.read_grade_oversight', trail: PAGE_TRAIL, element: <DirectorSectionGrades /> },
  ],
};
