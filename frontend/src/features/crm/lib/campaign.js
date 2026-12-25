import { formatearFecha } from '@/lib/comisiones';
import { formatPercent } from '@/lib/formatNumber';

export const CAMPAIGN_PAGE_SIZE = 25;
export const CAMPAIGN_SEGMENT_PARAM = 'estado';
export const DEFAULT_CAMPAIGN_SEGMENT = 'all';

export const CAMPAIGN_SEGMENTS = [
  { key: 'all', label: 'Todas', statuses: [] },
  { key: 'DRAFT', label: 'Borradores', statuses: ['DRAFT'] },
  { key: 'ACTIVE', label: 'Vigentes', statuses: ['ACTIVE'] },
  { key: 'ENDED', label: 'Finalizadas', statuses: ['ENDED'] },
];

export const CAMPAIGN_STATUS_LABEL = { DRAFT: 'Borrador', ACTIVE: 'Vigente', ENDED: 'Finalizada' };
export const CAMPAIGN_STATUS_TONE = { DRAFT: 'neutral', ACTIVE: 'success', ENDED: 'neutral' };
export const CAMPAIGN_KIND_LABEL = { COHORT_PROMOTION: 'Promoción de cohorte', COHORT_ENTRY: 'Ingreso de cohorte' };
export const CAMPAIGN_CHANNEL_LABEL = {
  PROSPECT_CARD: 'Ficha del interesado',
  ACADEMIC_OFFER: 'Oferta académica',
  COMMUNICATION: 'Comunicación',
};
export const CAMPAIGN_CHANNELS = Object.keys(CAMPAIGN_CHANNEL_LABEL);
export const CAMPAIGN_DEFINITION_TYPES = Object.keys(CAMPAIGN_KIND_LABEL);

const INVOICE_TYPE_LABEL = {
  MONTHLY_INSTALLMENT: 'Cuota mensual',
  ANNUAL_UPFRONT: 'Pago anual',
  ENROLLMENT_FEE: 'Inscripción',
  EXAM_FEE: 'Examen',
  RETAKEN_SUBJECT_FEE: 'Recursada',
  DEGREE_ISSUANCE_FEE: 'Emisión de título',
  ADMINISTRATIVE_FEE: 'Gastos administrativos',
  LATE_FEE: 'Recargo por mora',
};

export function segmentOf(key) {
  return CAMPAIGN_SEGMENTS.find((segment) => segment.key === key) ?? CAMPAIGN_SEGMENTS[0];
}

export function campaignMoneyText(money) {
  return new Intl.NumberFormat('es-AR', {
    style: 'currency',
    currency: money.currency,
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(Number(money.amount));
}

export function discountValueText(calculation) {
  if (calculation == null) return '—';
  if ('rate' in calculation) return formatPercent(Number(calculation.rate));
  return campaignMoneyText(calculation.amount);
}

export function appliesToText(definition) {
  return INVOICE_TYPE_LABEL[definition.applicableInvoiceType] ?? '—';
}

export function definitionWindowText(definition) {
  const from = definition.enrollmentWindowFrom;
  const to = definition.enrollmentWindowTo;
  if (!from && !to) return 'Sin ventana de inscripción';
  return `${from ? formatearFecha(from) : '…'} al ${to ? formatearFecha(to) : '…'}`;
}

export function isCampaignDefinition(definition) {
  return CAMPAIGN_DEFINITION_TYPES.includes(definition.discountType) && definition.status === 'ACTIVE';
}

export function definitionOptionLabel(definition) {
  return `${CAMPAIGN_KIND_LABEL[definition.discountType]} · ${definition.name}`;
}

export function campaignPeriodText(campaign) {
  return `${formatearFecha(campaign.validFrom)} al ${formatearFecha(campaign.validTo)}`;
}

export function daysUntil(isoDate, today = new Date()) {
  const end = new Date(`${isoDate}T00:00:00`);
  const startOfToday = new Date(today.getFullYear(), today.getMonth(), today.getDate());
  return Math.round((end - startOfToday) / (24 * 60 * 60 * 1000));
}

export function channelsText(channels) {
  return channels.map((channel) => CAMPAIGN_CHANNEL_LABEL[channel]).join(', ');
}

export const WHOLE_CAREER_LABEL = 'Todas las cohortes';

export function cohortLabelOf(campaign, cohortLabels) {
  if (campaign.programCohortId == null) return WHOLE_CAREER_LABEL;
  return cohortLabels.get(campaign.programCohortId) ?? '—';
}
