import { readdirSync, readFileSync, statSync } from 'node:fs';
import { join, relative } from 'node:path';
import { describe, expect, it } from 'vitest';

const ROLE_NAMES = ['DIRECTOR', 'SUBDIRECTOR', 'ADMINISTRATIVO', 'PRECEPTOR', 'DOCENTE', 'ALUMNO', 'PLATFORM_ADMIN'];
const ROLE_LITERAL = new RegExp(`['"\`](?:${ROLE_NAMES.join('|')})['"\`]`, 'g');
const SOURCE_FILE = /\.(jsx?|tsx?)$/;
const TEST_FILE = /(\.test\.[jt]sx?$)|(^src\/test\/)/;
const SOURCE_ROOT = join(import.meta.dirname, '..');
const PROJECT_ROOT = join(import.meta.dirname, '../..');
const THIS_FILE = 'src/routes/roleStringBaseline.test.js';

const FROZEN_BASELINE = {
  'src/features/academic-structure/hooks/useCanChangeGradeCircuit.js': 2,
  'src/features/academic-structure/pages/AdministrativoSubjectWizard.jsx': 1,
  'src/features/billing/account-statements/StudentAccount.jsx': 3,
  'src/features/billing/advance-enrollment-fee/AdvanceEnrollmentFeeStaffSection.jsx': 3,
  'src/features/billing/annual-upfront/AnnualUpfrontStaffSection.jsx': 3,
  'src/features/billing/authorization/authorizationFixtures.js': 2,
  'src/features/billing/authorization/authorizationRequests.js': 1,
  'src/features/billing/components/CashPaymentDialog.jsx': 1,
  'src/features/billing/monthly-run/MonthlyRunPage.jsx': 1,
  'src/features/billing/payment-methods/PaymentMethodsPage.jsx': 1,
  'src/features/billing/payment-reversals/StudentPaymentsCard.jsx': 1,
  'src/features/enrollment/hooks/useCatalogHero.js': 1,
  'src/features/enrollment/hooks/useCatalogViewer.js': 1,
  'src/features/enrollment/pages/ListaDeEsperaDetalle.jsx': 1,
  'src/features/graduation/certificate-exceptions/pages/CertificateExceptionDetail.jsx': 1,
  'src/features/graduation/certificates/components/IssuedCertificatesTable.jsx': 1,
  'src/features/graduation/certificates/pages/CertificateTemplateEditor.jsx': 1,
  'src/features/graduation/certificates/pages/StaffGraduationCertificates.jsx': 1,
  'src/features/graduation/certificates/pages/StaffRegularCertificates.jsx': 2,
  'src/features/graduation/signatories/pages/CertificateSignatories.jsx': 1,
  'src/features/identity/components/NotificationMatrix.jsx': 2,
  'src/features/identity/pages/LegajoPersonal.jsx': 1,
  'src/features/identity/pages/tabs/AcademicoTab.jsx': 3,
  'src/features/identity/staffRoles.js': 6,
  'src/features/institution/whatsapp/WhatsAppApiPage.jsx': 1,
  'src/features/news/lib/newsItems.js': 4,
  'src/features/permissions/lib/permissionGrid.js': 6,
  'src/layouts/RoleShell.jsx': 1,
  'src/lib/activeRole.js': 7,
  'src/mocks/mockRoles.js': 7,
  'src/mocks/newsItemBrowserHandlers.js': 1,
  'src/routes/ProtectedRoute.jsx': 2,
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
    .filter((path) => SOURCE_FILE.test(path) && !TEST_FILE.test(path) && path !== THIS_FILE)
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
