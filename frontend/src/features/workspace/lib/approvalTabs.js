export const APPROVAL_TABS = [
  { id: 'egresos', label: 'Egresos', countKey: 'graduations' },
  { id: 'excepciones', label: 'Excepciones', countKey: 'exceptions' },
  { id: 'excepciones-por-reclamo', label: 'Excepciones por reclamo' },
  { id: 'configuracion-evaluacion', label: 'Config. de evaluación', countKey: 'evaluationConfigs' },
  { id: 'oferta-academica', label: 'Ciclos de oferta', countKey: 'offerings' },
  { id: 'notas-por-publicar', label: 'Notas por publicar', countKey: 'gradePublications', requires: 'grades' },
  { id: 'facturacion', label: 'Facturación', countKey: 'billingAuthorizations', requires: 'billing' },
  { id: 'materias', label: 'Materias', countKey: 'subjects' },
  { id: 'horarios', label: 'Horarios de comisión' },
];

export function visibleApprovalTabs({ billingEnabled, gradesEnabled }) {
  return APPROVAL_TABS.filter((tab) => (tab.requires === 'billing' ? billingEnabled : tab.requires === 'grades' ? gradesEnabled : true));
}

export function defaultApprovalTab(tabs, counts) {
  const withPending = tabs.find((tab) => tab.countKey && (counts?.[tab.countKey] ?? 0) > 0);
  return (withPending ?? tabs[0]).id;
}
