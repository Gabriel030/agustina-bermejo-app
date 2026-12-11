import { lazyPage } from '@/routes/lazyPage';
import { HOOK_TRAIL, PAGE_TRAIL } from '@/routes/trails';
const DirectorAprobacionesEgresos = lazyPage(() => import('@/features/graduation/pages/DirectorAprobacionesEgresos'), 'DirectorAprobacionesEgresos');
const DirectorEgresoDetalle = lazyPage(() => import('@/features/graduation/pages/DirectorEgresoDetalle'), 'DirectorEgresoDetalle');
const AdministrativoEgresosPorVerificar = lazyPage(() => import('@/features/graduation/pages/AdministrativoEgresosPorVerificar'), 'AdministrativoEgresosPorVerificar');
const AdministrativoEgresoDetalle = lazyPage(() => import('@/features/graduation/pages/AdministrativoEgresoDetalle'), 'AdministrativoEgresoDetalle');

const DirectorCertificateExceptions = lazyPage(() => import('@/features/graduation/certificate-exceptions/pages/DirectorCertificateExceptions'), 'DirectorCertificateExceptions');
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
    { roles: ['alumno'], path: 'mis-certificados', trail: [['Mis certificados']], element: <MyCertificates /> },
    { roles: ['director'], path: 'aprobaciones/egresos', trail: [['Aprobaciones', 'aprobaciones'], ['Egresos']], element: <DirectorAprobacionesEgresos /> },
    { roles: ['director'], path: 'aprobaciones/egresos/:id', trail: PAGE_TRAIL, element: <DirectorEgresoDetalle /> },
    { roles: ['director'], path: 'aprobaciones/excepciones-por-reclamo', trail: HOOK_TRAIL, element: <DirectorCertificateExceptions /> },
    { roles: ['director'], path: 'aprobaciones/excepciones-por-reclamo/:id', trail: HOOK_TRAIL, element: <CertificateExceptionDetail /> },
    { roles: ['administrativo', 'director'], path: 'constancias', trail: [['Constancias']], element: <StaffRegularCertificates /> },
    { roles: ['administrativo'], path: 'constancias/excepciones/:id', trail: HOOK_TRAIL, excludeSubdirector: true, element: <CertificateExceptionDetail /> },
    { roles: ['administrativo', 'director'], path: 'constancias-por-excepcion', trail: [['Constancias', 'constancias'], ['Emitir por excepción']], excludeSubdirector: true, element: <EmitDebtException /> },
    { roles: ['administrativo', 'director'], path: 'egresos', trail: [['Egresos']], element: <StaffGraduationCertificates /> },
    { roles: ['administrativo', 'director'], path: 'plantilla-de-certificados', trail: [['Plantilla de certificados']], element: <CertificateTemplateEditor /> },
    { roles: ['administrativo', 'director'], path: 'firmantes', trail: [['Firmantes']], element: <CertificateSignatories /> },
    { roles: ['administrativo'], path: 'egresos-por-verificar', trail: [['Egresos por verificar']], element: <AdministrativoEgresosPorVerificar /> },
    { roles: ['administrativo'], path: 'egresos-por-verificar/:id', trail: PAGE_TRAIL, element: <AdministrativoEgresoDetalle /> },
  ],
};
