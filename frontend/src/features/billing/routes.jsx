import { lazyPage } from '@/routes/lazyPage';
import { ApprovalsTypeRedirect } from '@/features/workspace/components/ApprovalsTypeRedirect';
import { RequiresConnection } from '@/components/offline/RequiresConnection';
import { HOOK_TRAIL, PAGE_TRAIL } from '@/routes/trails';
const AlumnoPagos = lazyPage(() => import('@/features/billing/pages/AlumnoPagos'), 'AlumnoPagos');
const AlumnoPagoDetalle = lazyPage(() => import('@/features/billing/pages/AlumnoPagoDetalle'), 'AlumnoPagoDetalle');
const AdvanceEnrollmentFeePage = lazyPage(() => import('@/features/billing/advance-enrollment-fee/AdvanceEnrollmentFeePage'), 'AdvanceEnrollmentFeePage');
const AlumnoPagarSeleccion = lazyPage(() => import('@/features/billing/pages/AlumnoPagarSeleccion'), 'AlumnoPagarSeleccion');
const AlumnoPagarTransferencia = lazyPage(() => import('@/features/billing/pages/AlumnoPagarTransferencia'), 'AlumnoPagarTransferencia');
const AlumnoPagarOnline = lazyPage(() => import('@/features/billing/pages/AlumnoPagarOnline'), 'AlumnoPagarOnline');
const AlumnoPagoEstado = lazyPage(() => import('@/features/billing/pages/AlumnoPagoEstado'), 'AlumnoPagoEstado');
const AdministrativoFacturacion = lazyPage(() => import('@/features/billing/pages/AdministrativoFacturacion'), 'AdministrativoFacturacion');
const AdministrativoCargarComprobante = lazyPage(() => import('@/features/billing/pages/AdministrativoCargarComprobante'), 'AdministrativoCargarComprobante');
const AdHocChargePage = lazyPage(() => import('@/features/billing/ad-hoc-charge/AdHocChargePage'), 'AdHocChargePage');
const RequestRefundPage = lazyPage(() => import('@/features/billing/refunds/RequestRefundPage'), 'RequestRefundPage');
const AuthorizationInboxPage = lazyPage(() => import('@/features/billing/authorization/AuthorizationInboxPage'), 'AuthorizationInboxPage');
const AuthorizationRequestDetailPage = lazyPage(() => import('@/features/billing/authorization/AuthorizationRequestDetailPage'), 'AuthorizationRequestDetailPage');
const CreateCreditNotePage = lazyPage(() => import('@/features/billing/credit-notes/CreateCreditNotePage'), 'CreateCreditNotePage');
const MyCreditNotesPage = lazyPage(() => import('@/features/billing/credit-notes/MyCreditNotesPage'), 'MyCreditNotesPage');
const FinancialDashboardPage = lazyPage(() => import('@/features/billing/dashboard/FinancialDashboardPage'), 'FinancialDashboardPage');
const DiscountsPage = lazyPage(() => import('@/features/billing/discounts/DiscountsPage'), 'DiscountsPage');
const DiscountDefinitionFormPage = lazyPage(() => import('@/features/billing/discounts/DiscountDefinitionFormPage'), 'DiscountDefinitionFormPage');
const DiscountDefinitionDetailPage = lazyPage(() => import('@/features/billing/discounts/DiscountDefinitionDetailPage'), 'DiscountDefinitionDetailPage');
const GrantDiscountPage = lazyPage(() => import('@/features/billing/discounts/GrantDiscountPage'), 'GrantDiscountPage');
const DebtBlockRulesPage = lazyPage(() => import('@/features/billing/debt-block/DebtBlockRulesPage'), 'DebtBlockRulesPage');
const FeeSimulatorPage = lazyPage(() => import('@/features/billing/fee-simulator/FeeSimulatorPage'), 'FeeSimulatorPage');

const PricesPage = lazyPage(() => import('@/features/billing/pricing/PricesPage'), 'PricesPage');
const PriceDetailPage = lazyPage(() => import('@/features/billing/pricing/PriceDetailPage'), 'PriceDetailPage');
const NewPriceVersionPage = lazyPage(() => import('@/features/billing/pricing/NewPriceVersionPage'), 'NewPriceVersionPage');
const MonthlyRunPage = lazyPage(() => import('@/features/billing/monthly-run/MonthlyRunPage'), 'MonthlyRunPage');
const DraftInvoicesPage = lazyPage(() => import('@/features/billing/monthly-run/DraftInvoicesPage'), 'DraftInvoicesPage');
const BillingRunsPage =lazyPage(() => import('@/features/billing/runs/BillingRunsPage'), 'BillingRunsPage');
const BillingRunDetailPage = lazyPage(() => import('@/features/billing/runs/BillingRunDetailPage'), 'BillingRunDetailPage');
const SimulatedMailsPage = lazyPage(() => import('@/features/billing/reminders/SimulatedMailsPage'), 'SimulatedMailsPage');
const ReminderSettingsPage = lazyPage(() => import('@/features/billing/reminders/ReminderSettingsPage'), 'ReminderSettingsPage');
const PaymentMethodsPage = lazyPage(() => import('@/features/billing/payment-methods/PaymentMethodsPage'), 'PaymentMethodsPage');

const AnnualTermsPage = lazyPage(() => import('@/features/billing/annual-upfront/terms/AnnualTermsPage'), 'AnnualTermsPage');
const AnnualTermsAdminPage = lazyPage(() => import('@/features/billing/annual-upfront/terms/AnnualTermsAdminPage'), 'AnnualTermsAdminPage');

export const routes = {
  public: [],
  shared: [
    { path: '/terminos-pago-anual', trail: [['Términos del pago anual']], element: <AnnualTermsPage /> },
    { path: '/terminos-pago-anual/:versionNumber', trail: [['Términos del pago anual', '/terminos-pago-anual'], ['Versión']], element: <AnnualTermsPage /> },
  ],
  role: [
    { roles: ['alumno'], path: 'pagos', public: true, trail: HOOK_TRAIL, element: <RequiresConnection><AlumnoPagos /></RequiresConnection> },
    { roles: ['alumno'], path: 'pagos/estado', public: true, trail: [['Mis pagos', 'pagos'], ['Estado del pago']], element: <RequiresConnection><AlumnoPagoEstado /></RequiresConnection> },
    { roles: ['alumno'], path: 'pagos/notas-de-credito', public: true, trail: HOOK_TRAIL, element: <RequiresConnection><MyCreditNotesPage /></RequiresConnection> },
    { roles: ['alumno'], path: 'pagos/curso/:enrollmentId', public: true, trail: HOOK_TRAIL, element: <RequiresConnection><AlumnoPagoDetalle /></RequiresConnection> },
    { roles: ['alumno'], path: 'pagos/carrera/:enrollmentId', public: true, trail: HOOK_TRAIL, element: <RequiresConnection><AlumnoPagoDetalle /></RequiresConnection> },
    { roles: ['alumno'], path: 'pagos/carrera/:enrollmentId/matricula-anticipada', public: true, trail: HOOK_TRAIL, element: <RequiresConnection><AdvanceEnrollmentFeePage /></RequiresConnection> },
    { roles: ['alumno'], path: 'pagos/:invoiceId/seleccion', public: true, trail: [['Mis pagos', 'pagos'], ['Medio de pago']], element: <RequiresConnection><AlumnoPagarSeleccion /></RequiresConnection> },
    { roles: ['alumno'], path: 'pagos/:invoiceId/transferencia', public: true, trail: [['Mis pagos', 'pagos'], ['Transferencia']], element: <RequiresConnection><AlumnoPagarTransferencia /></RequiresConnection> },
    { roles: ['alumno'], path: 'pagos/:invoiceId/online', public: true, trail: [['Mis pagos', 'pagos'], ['Pago online']], element: <RequiresConnection><AlumnoPagarOnline /></RequiresConnection> },
    { roles: ['administrativo', 'director'], path: 'facturacion', anyOf: ['billing.read_student_billing_overview', 'billing.read_bank_transfer_receipts', 'billing.read_overdue_contacts'], trail: [['Estados de cuenta']], element: <AdministrativoFacturacion /> },
    { roles: ['administrativo', 'director'], path: 'simulador-de-cuota', permission: 'billing.read_student_billing', trail: [['Estados de cuenta', 'facturacion'], ['Simulador de cuota']], element: <FeeSimulatorPage /> },
    { roles: ['administrativo', 'director'], path: 'facturacion/alumnos/:studentId/cargar-comprobante', permission: 'billing.read_bank_transfer_receipts', trail: PAGE_TRAIL, element: <AdministrativoCargarComprobante /> },
    { roles: ['administrativo', 'director'], path: 'facturacion/alumnos/:studentId/nuevo-cargo', permission: 'enrollment.create_ad_hoc_invoice', trail: [['Estados de cuenta', 'facturacion'], ['Nuevo cargo']], element: <AdHocChargePage /> },
    { roles: ['administrativo', 'director'], path: 'facturacion/cuotas/:invoiceId/nota-de-credito', permission: 'billing.issue_credit_note', trail: HOOK_TRAIL, element: <CreateCreditNotePage /> },
    { roles: ['administrativo', 'director'], path: 'alumnos/:id/reembolsos/nuevo', permission: 'billing.read_student_billing', trail: HOOK_TRAIL, element: <RequestRefundPage /> },
    { roles: ['administrativo', 'director'], path: 'alumnos/:id/descuentos/nuevo', permission: 'billing.read_discounts', trail: PAGE_TRAIL, element: <GrantDiscountPage /> },
    { roles: ['administrativo', 'director'], path: 'descuentos', permission: 'billing.read_discounts', trail: [['Descuentos']], element: <DiscountsPage /> },
    { roles: ['administrativo', 'director'], path: 'descuentos/nuevo', permission: 'billing.read_discounts', trail: PAGE_TRAIL, element: <DiscountDefinitionFormPage mode="discount" /> },
    { roles: ['administrativo', 'director'], path: 'descuentos/promociones/nueva', permission: 'billing.read_discounts', trail: PAGE_TRAIL, element: <DiscountDefinitionFormPage mode="promotion" /> },
    { roles: ['administrativo', 'director'], path: 'descuentos/:id', permission: 'billing.read_discounts', trail: PAGE_TRAIL, element: <DiscountDefinitionDetailPage /> },
    { roles: ['administrativo', 'director'], path: 'precios', permission: 'billing.read_prices', trail: [['Precios']], element: <PricesPage /> },
    { roles: ['administrativo', 'director'], path: 'precios/:priceId', permission: 'billing.read_prices', trail: PAGE_TRAIL, element: <PriceDetailPage /> },
    { roles: ['administrativo', 'director'], path: 'precios/:priceId/nueva-version', permission: 'billing.read_prices', trail: [['Precios', 'precios'], ['Nueva versión']], element: <NewPriceVersionPage /> },
    { roles: ['administrativo', 'director'], path: 'corridas-de-facturacion', permission: 'billing.read_billing_runs', trail: [['Facturación', 'facturacion'], ['Estados de cuenta', 'facturacion'], ['Corridas de facturación']], element: <BillingRunsPage /> },
    { roles: ['administrativo', 'director'], path: 'corridas-de-facturacion/:nightlyRunId', permission: 'billing.read_billing_runs', trail: [['Facturación', 'facturacion'], ['Estados de cuenta', 'facturacion'], ['Corridas de facturación', 'corridas-de-facturacion'], ['Detalle de la corrida']], element: <BillingRunDetailPage /> },
    { roles: ['administrativo', 'director'], path: 'emision-mensual', permission: 'billing.read_billing_runs', trail: [['Facturación', 'facturacion'], ['Emisión mensual']], element: <MonthlyRunPage /> },
    { roles: ['administrativo', 'director'], path: 'emision-mensual/:runId/borradores', permission: 'billing.read_billing_runs', trail: PAGE_TRAIL, element: <DraftInvoicesPage /> },
    { roles: ['administrativo', 'director'], path: 'recordatorios-de-pago', permission: 'billing.read_reminder_config', trail: [['Recordatorios de pago']], element: <ReminderSettingsPage /> },
    { roles: ['administrativo', 'director'], path: 'recordatorios-de-pago/mails-simulados', permission: 'billing.read_reminder_config', trail: [['Recordatorios de pago', 'recordatorios-de-pago'], ['Mails simulados']], element: <SimulatedMailsPage /> },
    { roles: ['administrativo', 'director'], path: 'medios-de-pago', permission: 'platform.read_institute_settings', trail: [['Medios de pago']], element: <PaymentMethodsPage /> },
    { roles: ['director'], path: 'bloqueo-por-deuda', permission: 'billing.read_debt_block_rules', trail: [['Bloqueo por deuda']], element: <DebtBlockRulesPage /> },
    { roles: ['director'], path: 'terminos-del-pago-anual', permission: 'billing.read_annual_upfront_terms_versions', trail: [['Términos del pago anual']], element: <AnnualTermsAdminPage /> },
    { roles: ['director'], path: 'aprobaciones/facturacion', permission: 'billing.read_authorization_requests', trail: HOOK_TRAIL, element: <ApprovalsTypeRedirect type="facturacion" /> },
    { roles: ['director'], path: 'aprobaciones/facturacion/:id', permission: 'billing.read_authorization_requests', trail: HOOK_TRAIL, element: <AuthorizationRequestDetailPage /> },
    { roles: ['administrativo'], path: 'aprobaciones', permission: 'billing.read_authorization_requests', trail: [['Aprobaciones']], element: <AuthorizationInboxPage /> },
    { roles: ['administrativo'], path: 'aprobaciones/:id', permission: 'billing.read_authorization_requests', trail: HOOK_TRAIL, element: <AuthorizationRequestDetailPage /> },
    { roles: ['administrativo', 'director'], path: 'financiero', permission: 'billing.read_financial_dashboard', trail: [['Financiero']], element: <FinancialDashboardPage /> },
  ],
};
