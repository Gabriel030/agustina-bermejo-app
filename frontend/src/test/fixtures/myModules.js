export function myModulesFixture(billingMode) {
  return {
    billing: { mode: billingMode },
    fiscalInvoicing: { enabled: false },
    analytics: { enabled: false },
    paymentMethods: [{ code: 'CASH', available: true }],
    billingNotifications: { enabled: false },
    externalBilling: { enabled: false },
    crm: { enabled: true },
    chat: { enabled: true },
  };
}
