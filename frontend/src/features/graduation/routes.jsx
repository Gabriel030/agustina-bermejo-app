import { lazyPage } from '@/routes/lazyPage';
import { ApprovalsTypeRedirect } from '@/features/workspace/components/ApprovalsTypeRedirect';
import { HOOK_TRAIL, PAGE_TRAIL } from '@/routes/trails';
const DirectorEgresoDetalle = lazyPage(() => import('@/features/graduation/pages/DirectorEgresoDetalle'), 'DirectorEgresoDetalle');
const AdministrativoEgresosPorVerificar = lazyPage(() => import('@/features/graduation/pages/AdministrativoEgresosPorVerificar'), 'AdministrativoEgresosPorVerificar');
const AdministrativoEgresoDetalle = lazyPage(() => import('@/features/graduation/pages/AdministrativoEgresoDetalle'), 'AdministrativoEgresoDetalle');

const CertificateExceptionDetail = lazyPage(() => import('@/features/graduation/certificate-exceptions/pages/CertificateExceptionDetail'), 'CertificateExceptionDetail');
const StaffRegularCertificates = lazyPage(() => import('@/features/graduation/certificates/pages/StaffRegularCertificates'), 'StaffRegularCertificates');
const StaffGraduationCertificates = lazyPage(() => import('@/features/graduation/certificates/pages/StaffGraduationCertificates'), 'StaffGraduationCertificates');
const CertificateTemplateEditor = lazyPage(() => import('@/features/graduation/certificates/pages/CertificateTemplateEditor'), 'CertificateTemplateEditor');
const EmitDebtException = lazyPage(() => import('@/features/graduation/debt-exceptions/pages/EmitDebtException'), 'EmitDebtException');
const CertificateSignatories = lazyPage(() => import('@/features/graduation/signatories/pages/CertificateSignatories'), 'CertificateSignatories');
const MyCertificates = lazyPage(() => import('@/features/graduation/certificates/pages/MyCertificates'), 'MyCertificates');
const VerifyCertificate = lazyPage(() => import('@/features/graduation/certificates/pages/VerifyCertificate'), 'VerifyCertificate');

export const routes = {
  public: [{ path: '/verificar/:code', element: <VerifyCertificate /> }],
  shared: [],
  role: [
    { roles: ['alumno'], path: 'mis-certificados', public: true, trail: [['Mis certificados']], element: <MyCertificates /> },
    { roles: ['director'], path: 'aprobaciones/egresos', permission: 'graduation.approve_request', trail: [['Aprobaciones', 'aprobaciones'], ['Egresos']], element: <ApprovalsTypeRedirect type="egresos" /> },
    { roles: ['director'], path: 'aprobaciones/egresos/:id', permission: 'graduation.approve_request', trail: PAGE_TRAIL, element: <DirectorEgresoDetalle /> },
    { roles: ['director'], path: 'aprobaciones/excepciones-por-reclamo', permission: 'certificate.exceptions_approve', trail: HOOK_TRAIL, element: <ApprovalsTypeRedirect type="excepciones-por-reclamo" /> },
    { roles: ['director'], path: 'aprobaciones/excepciones-por-reclamo/:id', permission: 'certificate.exceptions_approve', trail: HOOK_TRAIL, element: <CertificateExceptionDetail /> },
    { roles: ['administrativo', 'director'], path: 'constancias', anyOf: ['certificate.regular_requests_view', 'certificate.regular_view'], trail: [['Constancias']], element: <StaffRegularCertificates /> },
    { roles: ['administrativo'], path: 'constancias/excepciones/:id', permission: 'certificate.exceptions_view', trail: HOOK_TRAIL, excludeSubdirector: true, element: <CertificateExceptionDetail /> },
    { roles: ['administrativo', 'director'], path: 'constancias-por-excepcion', permission: 'document.debt-exception.issue', trail: [['Constancias', 'constancias'], ['Emitir por excepción']], excludeSubdirector: true, element: <EmitDebtException /> },
    { roles: ['administrativo', 'director'], path: 'egresos', anyOf: ['certificate.issue', 'graduation.read_certificates'], trail: [['Egresos']], element: <StaffGraduationCertificates /> },
    { roles: ['administrativo', 'director'], path: 'plantilla-de-certificados', permission: 'certificate.templates_view', trail: [['Plantilla de certificados']], element: <CertificateTemplateEditor /> },
    { roles: ['administrativo', 'director'], path: 'firmantes', permission: 'certificate.signers_view', trail: [['Firmantes']], element: <CertificateSignatories /> },
    { roles: ['administrativo'], path: 'egresos-por-verificar', permission: 'graduation.read_requests', trail: [['Egresos por verificar']], element: <AdministrativoEgresosPorVerificar /> },
    { roles: ['administrativo'], path: 'egresos-por-verificar/:id', permission: 'graduation.read_requests', trail: PAGE_TRAIL, element: <AdministrativoEgresoDetalle /> },
  ],
};
