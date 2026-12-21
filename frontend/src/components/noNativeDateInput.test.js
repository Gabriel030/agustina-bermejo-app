import { readdirSync, readFileSync } from 'node:fs';
import { join, relative, sep } from 'node:path';
import { describe, expect, it } from 'vitest';

const SRC_DIR = join(import.meta.dirname, '..');
const SOURCE_FILE_PATTERN = /\.(jsx?|tsx?)$/;
const TEST_FILE_PATTERN = /\.test\.(jsx?|tsx?)$/;
const NATIVE_DATE_PATTERN = /type\s*=\s*(\{\s*)?(['"])date\2/;

const LEGACY_FILES = [
  'features/academic-structure/components/HolidayPanelContent.jsx',
  'features/academic-structure/components/NuevaCohortDialog.jsx',
  'features/academic-structure/components/PreceptorReplacementCreateDialog.jsx',
  'features/academic-structure/components/YearBillingConfigPage.jsx',
  'features/academic-structure/components/plan-versions/ActivatePlanVersionDialog.jsx',
  'features/academic-structure/components/plan-versions/CreatePlanVersionDialog.jsx',
  'features/academic-structure/components/plan-versions/ExpirePlanVersionDialog.jsx',
  'features/academic-structure/pages/PreceptorPeriodoForm.jsx',
  'features/announcements/components/EnvioYCaducidad.jsx',
  'features/attendance/pages/DocenteTomarAsistencia.jsx',
  'features/billing/components/CashPaymentDialog.jsx',
  'features/billing/discounts/DiscountDefinitionFormPage.jsx',
  'features/billing/payment-reversals/ReversalDialog.jsx',
  'features/billing/pricing/NewPriceVersionPage.jsx',
  'features/billing/refunds/CompleteRefundDialog.jsx',
  'features/billing/reminders/ReminderConfirmStep.jsx',
  'features/crm/components/CollectionPromiseDialog.jsx',
  'features/crm/components/TaskDialog.jsx',
  'features/evaluation/components/GradeStudentSheet.jsx',
  'features/evaluation/pages/DocenteConfiguracionEvaluacion.jsx',
  'features/identity/components/EditStudentPersonalDataForm.jsx',
  'features/identity/components/WithdrawEnrollmentDialog.jsx',
  'features/identity/pages/Registrarse.jsx',
  'features/identity/steps/DatosConfirmacionStep.jsx',
  'features/informative-sessions/components/SessionFormDialog.jsx',
  'features/news/components/NewsItemSheet.jsx',
  'features/platform/components/FeatureChangesHistory.jsx',
  'features/workspace/components/EquivalenceRecordFields.jsx',
];

function sourceFiles(directory) {
  return readdirSync(directory, { withFileTypes: true }).flatMap((entry) => {
    const path = join(directory, entry.name);
    if (entry.isDirectory()) return sourceFiles(path);
    return SOURCE_FILE_PATTERN.test(entry.name) && !TEST_FILE_PATTERN.test(entry.name) ? [path] : [];
  });
}

function filesWithNativeDate() {
  return sourceFiles(SRC_DIR)
    .filter((path) => NATIVE_DATE_PATTERN.test(readFileSync(path, 'utf8')))
    .map((path) => relative(SRC_DIR, path).split(sep).join('/'))
    .sort();
}

describe('native date input', () => {
  it('is not used in files outside the legacy list', () => {
    const offenders = filesWithNativeDate().filter((file) => !LEGACY_FILES.includes(file));
    expect(offenders).toEqual([]);
  });

  it('keeps the legacy list free of files that already migrated', () => {
    const current = filesWithNativeDate();
    expect(LEGACY_FILES.filter((file) => !current.includes(file))).toEqual([]);
  });
});
