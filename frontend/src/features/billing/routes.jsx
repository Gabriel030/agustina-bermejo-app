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
    { roles: ['alumno'], path: 'pagos', trail: HOOK_TRAIL, element: <RequiresConnection><AlumnoPagos /></RequiresConnection> },
    { roles: ['alumno'], path: 'pagos/estado', trail: [['Mis pagos', 'pagos'], ['Estado del pago']], element: <RequiresConnection><AlumnoPagoEstado /></RequiresConnection> },
    { roles: ['alumno'], path: 'pagos/notas-de-credito', trail: HOOK_TRAIL, element: <RequiresConnection><MyCreditNotesPage /></RequiresConnection> },
    { roles: ['alumno'], path: 'pagos/curso/:enrollmentId', trail: HOOK_TRAIL, element: <RequiresConnection><AlumnoPagoDetalle /></RequiresConnection> },
    { roles: ['alumno'], path: 'pagos/carrera/:enrollmentId', trail: HOOK_TRAIL, element: <RequiresConnection><AlumnoPagoDetalle /></RequiresConnection> },
    { roles: ['alumno'], path: 'pagos/carrera/:enrollmentId/matricula-anticipada', trail: HOOK_TRAIL, element: <RequiresConnection><AdvanceEnrollmentFeePage /></RequiresConnection> },
    { roles: ['alumno'], path: 'pagos/:invoiceId/seleccion', trail: [['Mis pagos', 'pagos'], ['Medio de pago']], element: <RequiresConnection><AlumnoPagarSeleccion /></RequiresConnection> },
    { roles: ['alumno'], path: 'pagos/:invoiceId/transferencia', trail: [['Mis pagos', 'pagos'], ['Transferencia']], element: <RequiresConnection><AlumnoPagarTransferencia /></RequiresConnection> },
    { roles: ['alumno'], path: 'pagos/:invoiceId/online', trail: [['Mis pagos', 'pagos'], ['Pago online']], element: <RequiresConnection><AlumnoPagarOnline /></RequiresConnection> },
    { roles: ['administrativo', 'director'], path: 'facturacion', trail: [['Estados de cuenta']], element: <AdministrativoFacturacion /> },
    { roles: ['administrativo', 'director'], path: 'simulador-de-cuota', trail: [['Estados de cuenta', 'facturacion'], ['Simulador de cuota']], element: <FeeSimulatorPage /> },
    { roles: ['administrativo', 'director'], path: 'facturacion/alumnos/:studentId/cargar-comprobante', trail: PAGE_TRAIL, element: <AdministrativoCargarComprobante /> },
    { roles: ['administrativo', 'director'], path: 'facturacion/cuotas/:invoiceId/nota-de-credito', trail: HOOK_TRAIL, element: <CreateCreditNotePage /> },
    { roles: ['administrativo', 'director'], path: 'alumnos/:id/reembolsos/nuevo', trail: HOOK_TRAIL, element: <RequestRefundPage /> },
    { roles: ['administrativo', 'director'], path: 'alumnos/:id/descuentos/nuevo', trail: PAGE_TRAIL, element: <GrantDiscountPage /> },
    { roles: ['administrativo', 'director'], path: 'descuentos', trail: [['Descuentos']], element: <DiscountsPage /> },
    { roles: ['administrativo', 'director'], path: 'descuentos/nuevo', trail: PAGE_TRAIL, element: <DiscountDefinitionFormPage mode="discount" /> },
    { roles: ['administrativo', 'director'], path: 'descuentos/promociones/nueva', trail: PAGE_TRAIL, element: <DiscountDefinitionFormPage mode="promotion" /> },
    { roles: ['administrativo', 'director'], path: 'descuentos/:id', trail: PAGE_TRAIL, element: <DiscountDefinitionDetailPage /> },
    { roles: ['administrativo', 'director'], path: 'precios', trail: [['Precios']], element: <PricesPage /> },
    { roles: ['administrativo', 'director'], path: 'precios/:priceId', trail: PAGE_TRAIL, element: <PriceDetailPage /> },
    { roles: ['administrativo', 'director'], path: 'precios/:priceId/nueva-version', trail: [['Precios', 'precios'], ['Nueva versión']], element: <NewPriceVersionPage /> },
    { roles: ['administrativo', 'director'], path: 'corridas-de-facturacion', trail: [['Facturación', 'facturacion'], ['Estados de cuenta', 'facturacion'], ['Corridas de facturación']], element: <BillingRunsPage /> },
    { roles: ['administrativo', 'director'], path: 'corridas-de-facturacion/:nightlyRunId', trail: [['Facturación', 'facturacion'], ['Estados de cuenta', 'facturacion'], ['Corridas de facturación', 'corridas-de-facturacion'], ['Detalle de la corrida']], element: <BillingRunDetailPage /> },
    { roles: ['administrativo', 'director'], path: 'emision-mensual', trail: [['Facturación', 'facturacion'], ['Emisión mensual']], element: <MonthlyRunPage /> },
    { roles: ['administrativo', 'director'], path: 'emision-mensual/:runId/borradores', trail: PAGE_TRAIL, element: <DraftInvoicesPage /> },
    { roles: ['administrativo', 'director'], path: 'recordatorios-de-pago', trail: [['Recordatorios de pago']], element: <ReminderSettingsPage /> },
    { roles: ['administrativo', 'director'], path: 'recordatorios-de-pago/mails-simulados', trail: [['Recordatorios de pago', 'recordatorios-de-pago'], ['Mails simulados']], element: <SimulatedMailsPage /> },
    { roles: ['administrativo', 'director'], path: 'medios-de-pago', trail: [['Medios de pago']], element: <PaymentMethodsPage /> },
    { roles: ['director'], path: 'bloqueo-por-deuda', trail: [['Bloqueo por deuda']], element: <DebtBlockRulesPage /> },
    { roles: ['director'], path: 'terminos-del-pago-anual', trail: [['Términos del pago anual']], element: <AnnualTermsAdminPage /> },
    { roles: ['director'], path: 'aprobaciones/facturacion', trail: HOOK_TRAIL, element: <ApprovalsTypeRedirect type="facturacion" /> },
    { roles: ['director'], path: 'aprobaciones/facturacion/:id', trail: HOOK_TRAIL, element: <AuthorizationRequestDetailPage /> },
    { roles: ['administrativo'], path: 'aprobaciones', trail: [['Aprobaciones']], element: <AuthorizationInboxPage /> },
    { roles: ['administrativo'], path: 'aprobaciones/:id', trail: HOOK_TRAIL, element: <AuthorizationRequestDetailPage /> },
    { roles: ['administrativo', 'director'], path: 'financiero', trail: [['Financiero']], element: <FinancialDashboardPage /> },
  ],
};
