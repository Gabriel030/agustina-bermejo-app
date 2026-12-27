import { useSearchParams } from 'react-router-dom';
import { PageContainer } from '@/components/PageContainer';
import { TabCount } from '@/components/TabCount';
import { Tabs, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { useGradePublicationSummary } from '@/features/evaluation';
import { SectionScheduleApprovalsPanel, useSubjects } from '@/features/academic-structure';
import { useMyModules } from '@/hooks/useMyModules';
import { lazyPage } from '@/routes/lazyPage';
import { usePendingApprovals } from '@/features/workspace/hooks/usePendingApprovalsCount';
import { defaultApprovalTab, visibleApprovalTabs } from '@/features/workspace/lib/approvalTabs';

const DirectorAprobacionesEgresos = lazyPage(() => import('@/features/graduation/pages/DirectorAprobacionesEgresos'), 'DirectorAprobacionesEgresos');
const DirectorAprobacionesExcepciones = lazyPage(() => import('@/features/enrollment/pages/DirectorAprobacionesExcepciones'), 'DirectorAprobacionesExcepciones');
const DirectorCertificateExceptions = lazyPage(() => import('@/features/graduation/certificate-exceptions/pages/DirectorCertificateExceptions'), 'DirectorCertificateExceptions');
const DirectorAprobacionesConfigEvaluacion = lazyPage(() => import('@/features/evaluation/pages/DirectorAprobacionesConfigEvaluacion'), 'DirectorAprobacionesConfigEvaluacion');
const DirectorOfertaPorAprobar = lazyPage(() => import('@/features/academic-structure/pages/DirectorOfertaPorAprobar'), 'DirectorOfertaPorAprobar');
const DirectorAprobacionesNotas = lazyPage(() => import('@/features/evaluation/pages/DirectorAprobacionesNotas'), 'DirectorAprobacionesNotas');
const DirectorMateriasPorAprobar = lazyPage(() => import('@/features/academic-structure/pages/DirectorMateriasPorAprobar'), 'DirectorMateriasPorAprobar');
const AuthorizationInboxPage = lazyPage(() => import('@/features/billing/authorization/AuthorizationInboxPage'), 'AuthorizationInboxPage');

const BODIES = {
  egresos: <DirectorAprobacionesEgresos embedded />,
  excepciones: <DirectorAprobacionesExcepciones embedded />,
  'excepciones-por-reclamo': <DirectorCertificateExceptions embedded />,
  'configuracion-evaluacion': <DirectorAprobacionesConfigEvaluacion embedded />,
  'oferta-academica': <DirectorOfertaPorAprobar embedded />,
  'notas-por-publicar': <DirectorAprobacionesNotas embedded />,
  facturacion: <AuthorizationInboxPage embedded />,
  materias: <DirectorMateriasPorAprobar embedded />,
  horarios: <SectionScheduleApprovalsPanel />,
};

export function DirectorAprobaciones() {
  const [searchParams, setSearchParams] = useSearchParams();
  const { billingEnabled } = useMyModules();
  const grades = useGradePublicationSummary();
  const approvals = usePendingApprovals();
  const pendingSubjects = useSubjects('PENDING_APPROVAL');
  const counts = { ...approvals.data, subjects: pendingSubjects.data?.length };
  const tabs = visibleApprovalTabs({ billingEnabled, gradesEnabled: grades.data?.enabled === true });
  const requested = searchParams.get('tipo');
  const active = tabs.some((tab) => tab.id === requested) ? requested : defaultApprovalTab(tabs, counts);

  function selectTab(id) {
    setSearchParams({ tipo: id }, { replace: true });
  }

  return (
    <PageContainer title="Aprobaciones" description="Trámites que esperan tu decisión, por tipo.">
      <Tabs value={active} onValueChange={selectTab} className="gap-4">
        <TabsList variant="line" aria-label="Tipo de trámite" className="self-start">
          {tabs.map((tab) => (
            <TabsTrigger key={tab.id} value={tab.id}>
              {tab.label}
              <TabCount count={tab.countKey ? counts[tab.countKey] : undefined} />
            </TabsTrigger>
          ))}
        </TabsList>
        <div role="tabpanel" aria-label={tabs.find((tab) => tab.id === active)?.label} key={active}>
          {BODIES[active]}
        </div>
      </Tabs>
    </PageContainer>
  );
}
