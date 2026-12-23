import { readdirSync, readFileSync, statSync } from 'node:fs';
import { join, relative } from 'node:path';
import { describe, expect, it } from 'vitest';

const ROLE_NAMES = ['DIRECTOR', 'SUBDIRECTOR', 'ADMINISTRATIVO', 'PRECEPTOR', 'DOCENTE', 'ALUMNO', 'PLATFORM_ADMIN'];
const ROLE_LITERAL = new RegExp(`['"\`](?:${ROLE_NAMES.join('|')})['"\`]`, 'g');
const SOURCE_FILE = /\.(jsx?|tsx?)$/;
const SOURCE_ROOT = join(import.meta.dirname, '..');
const PROJECT_ROOT = join(import.meta.dirname, '../..');
const THIS_FILE = 'src/routes/roleStringBaseline.test.js';

const FROZEN_BASELINE = {
  'src/components/MobileHelpButton.test.jsx': 2,
  'src/components/MobileMenu.test.jsx': 5,
  'src/components/PublicTopBar.test.jsx': 2,
  'src/components/RoleSwitcher.test.jsx': 13,
  'src/components/TopHeader.test.jsx': 2,
  'src/components/TopNav.test.jsx': 14,
  'src/components/TopNavGridPanel.test.jsx': 2,
  'src/context/AuthContext.test.jsx': 6,
  'src/features/academic-structure/pages/AdministrativoSubjectWizard.guard.test.jsx': 1,
  'src/features/academic-structure/pages/AdministrativoSubjectWizard.jsx': 3,
  'src/features/academic-structure/pages/AdministrativoSubjectWizard.test.jsx': 3,
  'src/features/audit/components/AuditDetailSheet.test.jsx': 1,
  'src/features/audit/lib/auditLabels.test.js': 1,
  'src/features/audit/lib/auditPayload.test.js': 6,
  'src/features/audit/pages/AuditLogPage.test.jsx': 10,
  'src/features/billing/account-statements/StudentAccount.jsx': 3,
  'src/features/billing/advance-enrollment-fee/AdvanceEnrollmentFeeStaffSection.jsx': 3,
  'src/features/billing/advance-enrollment-fee/AdvanceEnrollmentFeeStaffSection.test.jsx': 3,
  'src/features/billing/annual-upfront/AnnualUpfrontStaffSection.jsx': 3,
  'src/features/billing/annual-upfront/AnnualUpfrontStaffSection.test.jsx': 3,
  'src/features/billing/authorization/AuthorizationInboxPage.test.jsx': 3,
  'src/features/billing/authorization/AuthorizationRequestDetailPage.test.jsx': 4,
  'src/features/billing/authorization/authorizationFixtures.js': 2,
  'src/features/billing/authorization/authorizationRequests.js': 1,
  'src/features/billing/authorization/authorizationRequests.test.js': 7,
  'src/features/billing/components/CashPaymentDialog.jsx': 1,
  'src/features/billing/credit-notes/CancelInvoiceFlow.test.jsx': 6,
  'src/features/billing/credit-notes/CreateCreditNotePage.test.jsx': 3,
  'src/features/billing/discounts/DiscountDefinitionDetailPage.test.jsx': 3,
  'src/features/billing/discounts/DiscountDefinitionFormPage.test.jsx': 4,
  'src/features/billing/discounts/DiscountsPage.requests.test.jsx': 3,
  'src/features/billing/discounts/DiscountsPage.test.jsx': 5,
  'src/features/billing/discounts/GrantDiscountPage.test.jsx': 3,
  'src/features/billing/fee-simulator/FeeSimulatorPage.test.jsx': 1,
  'src/features/billing/monthly-run/DraftInvoicesPage.test.jsx': 2,
  'src/features/billing/monthly-run/ManualIssuance.test.jsx': 3,
  'src/features/billing/monthly-run/MonthlyRunPage.jsx': 1,
  'src/features/billing/monthly-run/MonthlyRunPage.test.jsx': 2,
  'src/features/billing/pages/AdministrativoCargarComprobante.test.jsx': 1,
  'src/features/billing/pages/AdministrativoFacturacion.test.jsx': 8,
  'src/features/billing/pages/AlumnoPagos.requests.test.jsx': 1,
  'src/features/billing/payment-methods/PaymentMethodsPage.jsx': 1,
  'src/features/billing/payment-methods/PaymentMethodsPage.test.jsx': 3,
  'src/features/billing/payment-reversals/StudentPaymentsCard.jsx': 1,
  'src/features/billing/payment-reversals/StudentPaymentsCard.test.jsx': 7,
  'src/features/billing/pricing/NewPriceVersionPage.loadError.test.jsx': 1,
  'src/features/billing/pricing/PricingPages.test.jsx': 1,
  'src/features/billing/refunds/RequestRefundPage.test.jsx': 4,
  'src/features/billing/reminders/ContactListTab.test.jsx': 1,
  'src/features/billing/reminders/ReminderSettingsPage.test.jsx': 3,
  'src/features/broadcasts/pages/BroadcastWizard.a11y.test.jsx': 1,
  'src/features/broadcasts/pages/BroadcastWizard.test.jsx': 5,
  'src/features/enrollment/components/TopNavCatalogPanel.test.jsx': 2,
  'src/features/enrollment/hooks/useCatalogHero.js': 1,
  'src/features/enrollment/hooks/useCatalogViewer.js': 1,
  'src/features/enrollment/pages/Catalogo.hero.test.jsx': 3,
  'src/features/enrollment/pages/Catalogo.test.jsx': 1,
  'src/features/enrollment/pages/DetalleCarrera.a11y.test.jsx': 1,
  'src/features/enrollment/pages/DetalleCarrera.access.test.jsx': 5,
  'src/features/enrollment/pages/DetalleCurso.a11y.test.jsx': 1,
  'src/features/enrollment/pages/DetalleCurso.access.test.jsx': 4,
  'src/features/enrollment/pages/InscribirAlumno.test.jsx': 1,
  'src/features/enrollment/pages/ListaDeEsperaDetalle.jsx': 1,
  'src/features/graduation/certificate-exceptions/pages/CertificateExceptionDetail.jsx': 1,
  'src/features/graduation/certificate-exceptions/pages/CertificateExceptionDetail.test.jsx': 3,
  'src/features/graduation/certificate-exceptions/pages/DirectorExceptions.test.jsx': 1,
  'src/features/graduation/certificate-exceptions/pages/StaffRegularCertificates.exceptions.test.jsx': 5,
  'src/features/graduation/certificates/components/IssuedCertificatesTable.jsx': 1,
  'src/features/graduation/certificates/pages/CertificateTemplateDocuments.test.jsx': 3,
  'src/features/graduation/certificates/pages/CertificateTemplateEditor.jsx': 1,
  'src/features/graduation/certificates/pages/CertificateTemplateEditor.test.jsx': 3,
  'src/features/graduation/certificates/pages/CertificateTemplateVersions.test.jsx': 3,
  'src/features/graduation/certificates/pages/ImportedReview.test.jsx': 3,
  'src/features/graduation/certificates/pages/StaffGraduationCertificates.jsx': 1,
  'src/features/graduation/certificates/pages/StaffGraduationCertificates.test.jsx': 1,
  'src/features/graduation/certificates/pages/StaffGraduationIssued.test.jsx': 3,
  'src/features/graduation/certificates/pages/StaffRegularCertificates.jsx': 2,
  'src/features/graduation/certificates/pages/StaffRegularCertificates.test.jsx': 3,
  'src/features/graduation/signatories/pages/CertificateSignatories.jsx': 1,
  'src/features/graduation/signatories/pages/CertificateSignatories.test.jsx': 6,
  'src/features/help/pages/HelpPage.test.jsx': 19,
  'src/features/identity/components/ContactConsentMatrix.test.jsx': 1,
  'src/features/identity/components/NotificationMatrix.jsx': 2,
  'src/features/identity/components/NotificationMatrix.test.jsx': 4,
  'src/features/identity/pages/ForcedPasswordChange.test.jsx': 2,
  'src/features/identity/pages/GestionPersonal.director.test.jsx': 3,
  'src/features/identity/pages/GestionPersonal.loadError.test.jsx': 1,
  'src/features/identity/pages/GestionPersonal.table.test.jsx': 4,
  'src/features/identity/pages/GestionPersonal.test.jsx': 4,
  'src/features/identity/pages/LegajoAlumno.editStudent.test.jsx': 2,
  'src/features/identity/pages/LegajoAlumno.test.jsx': 4,
  'src/features/identity/pages/LegajoAlumnoAbsences.test.jsx': 3,
  'src/features/identity/pages/LegajoAlumnoAcademicEvaluation.test.jsx': 12,
  'src/features/identity/pages/LegajoAlumnoStudyPlan.test.jsx': 10,
  'src/features/identity/pages/LegajoPersonal.jsx': 1,
  'src/features/identity/pages/LegajoPersonal.test.jsx': 25,
  'src/features/identity/pages/MiPerfil.student.test.jsx': 5,
  'src/features/identity/pages/MiPerfil.test.jsx': 1,
  'src/features/identity/pages/NuevoAlumno.test.jsx': 3,
  'src/features/identity/pages/PadronAlumnos.careerSort.test.jsx': 1,
  'src/features/identity/pages/PadronAlumnos.cohort.test.jsx': 8,
  'src/features/identity/pages/PadronAlumnos.table.test.jsx': 1,
  'src/features/identity/pages/PadronAlumnos.test.jsx': 12,
  'src/features/identity/pages/ReviewEmailChangePage.test.jsx': 4,
  'src/features/identity/pages/tabs/AcademicoTab.enrollmentChanges.test.jsx': 5,
  'src/features/identity/pages/tabs/AcademicoTab.jsx': 3,
  'src/features/identity/staffRoles.js': 6,
  'src/features/institution/whatsapp/WhatsAppApiPage.jsx': 1,
  'src/features/institution/whatsapp/WhatsAppApiPage.test.jsx': 4,
  'src/features/news/lib/newsItems.js': 4,
  'src/features/news/pages/NewsManagement.test.jsx': 3,
  'src/features/notifications/lib/notificationDestination.test.js': 104,
  'src/features/onboarding/PrimerosPasosProvider.test.jsx': 5,
  'src/features/onboarding/components/PrimerosPasosDialog.test.jsx': 2,
  'src/features/onboarding/components/PrimerosPasosPrompt.test.jsx': 3,
  'src/features/people-search/components/PeopleSearch.test.jsx': 4,
  'src/features/permissions/components/PermissionCell.test.jsx': 5,
  'src/features/permissions/components/ReviewChangesDialog.test.jsx': 1,
  'src/features/permissions/lib/permissionGrid.js': 6,
  'src/features/permissions/pages/PermissionsByPerson.test.jsx': 6,
  'src/features/permissions/pages/PermissionsPage.test.jsx': 3,
  'src/features/workspace/components/EquivalenceRecord.test.jsx': 7,
  'src/features/workspace/components/EquivalencesSection.a11y.test.jsx': 3,
  'src/features/workspace/pages/AlumnoMisCarreras.requests.test.jsx': 1,
  'src/features/workspace/pages/DirectorAprobaciones.test.jsx': 1,
  'src/features/workspace/pages/DirectorHome.test.jsx': 1,
  'src/features/workspace/pages/PreceptorTeacherHome.test.jsx': 1,
  'src/features/workspace/pages/StaffHome.test.jsx': 1,
  'src/features/workspace/pages/pilotScreens.a11y.test.jsx': 2,
  'src/hooks/useActiveRole.test.jsx': 18,
  'src/layouts/AdministrativoLayout.test.jsx': 2,
  'src/layouts/DirectorLayout.test.jsx': 2,
  'src/layouts/RoleShell.a11y.test.jsx': 2,
  'src/layouts/RoleShell.errorBoundary.test.jsx': 2,
  'src/layouts/RoleShell.jsx': 1,
  'src/layouts/RoleShell.test.jsx': 3,
  'src/layouts/ShortRoleLayouts.test.jsx': 10,
  'src/layouts/SubdirectorLayout.test.jsx': 2,
  'src/lib/activeRole.js': 7,
  'src/lib/activeRole.test.js': 41,
  'src/mocks/mockRoles.js': 7,
  'src/mocks/mockRoles.test.js': 7,
  'src/mocks/newsItemBrowserHandlers.js': 1,
  'src/pages/RolePicker.test.jsx': 7,
  'src/routes/AppRouter.test.jsx': 13,
  'src/routes/ProtectedRoute.jsx': 2,
  'src/routes/ProtectedRoute.test.jsx': 16,
  'src/routes/crmModule.test.jsx': 4,
  'src/routes/financialAccess.test.jsx': 3,
  'src/routes/menuAccess.test.jsx': 1,
  'src/routes/moduleMenu.test.jsx': 4,
  'src/routes/subdirectorRole.test.jsx': 14,
  'src/test/activeRoleFromUrl.js': 7,
  'src/test/contract/contractValidation.test.js': 1,
  'src/test/fixtures/permissions.js': 9,
  'src/test/fixtures/profile.js': 2,
  'src/test/fixtures/receipts.js': 1,
  'src/test/fixtures/staffRoleChange.js': 3,
  'src/test/flows/directorScreenRequests.integration.test.jsx': 1,
  'src/test/flows/login.integration.test.jsx': 1,
  'src/test/mocks/handlers.js': 9,
  'src/test/mocks/newsItemHandlers.js': 1,
};

function sourceFiles(directory) {
  return readdirSync(directory).flatMap((name) => {
    const path = join(directory, name);
    return statSync(path).isDirectory() ? sourceFiles(path) : [path];
  });
}

function actualCounts() {
  const counts = {};
  sourceFiles(SOURCE_ROOT)
    .map((path) => relative(PROJECT_ROOT, path))
    .filter((path) => SOURCE_FILE.test(path) && path !== THIS_FILE)
    .forEach((path) => {
      const occurrences = readFileSync(path, 'utf8').match(ROLE_LITERAL)?.length ?? 0;
      if (occurrences > 0) counts[path] = occurrences;
    });
  return counts;
}

describe('role name string baseline', () => {
  it('given the frontend sources, when role name literals are counted, then no file exceeds its frozen count', () => {
    const counts = actualCounts();
    const grown = Object.entries(counts)
      .filter(([path, count]) => count > (FROZEN_BASELINE[path] ?? 0))
      .map(([path, count]) => `${path}: ${FROZEN_BASELINE[path] ?? 0} -> ${count}`);
    expect(grown).toEqual([]);
  });

  it('given the frontend sources, when role name literals are counted, then every lowered count is removed from the frozen baseline', () => {
    const counts = actualCounts();
    const stale = Object.entries(FROZEN_BASELINE)
      .filter(([path, frozen]) => (counts[path] ?? 0) < frozen)
      .map(([path, frozen]) => `${path}: ${frozen} -> ${counts[path] ?? 0}`);
    expect(stale).toEqual([]);
  });
});
