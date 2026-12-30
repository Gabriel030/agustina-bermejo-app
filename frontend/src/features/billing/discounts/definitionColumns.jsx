import { Button } from '@/components/ui/button';
import { StatusPill } from '@/components/StatusPill';
import { scopeLabel } from '../hooks/useOfferNames';
import { DefinitionNameCell } from './DefinitionNameCell';
import { DiscountStatusPill, PromotionStatusPill } from './StatusPills';
import {
  COHORT_PROMOTION_STATUS,
  DEFINITION_STATUS,
  appliesToLabel,
  definitionStatusKey,
  formatCalculation,
  formatCalculationWithInstallments,
  formatQuota,
  formatRange,
  typeLabel,
} from './discountLabels';

const TYPE_TONE = { SCHOLARSHIP: 'accent', ANNUAL_UPFRONT: 'neutral', EARLY_PAYMENT: 'accent' };

function closeActionColumn({ appliesDirectly, onClose }) {
  return {
    id: 'action',
    header: '',
    enableSorting: false,
    meta: { cardAction: true },
    cell: ({ row }) =>
      row.original.status === 'CLOSED' ? null : (
        <Button type="button" variant="outline" size="sm" className="pointer-coarse:min-h-11" onClick={() => onClose(row.original)}>
          {appliesDirectly ? 'Cerrar' : 'Proponer cierre'}
        </Button>
      ),
  };
}

export function buildCatalogColumns({ basePath, appliesDirectly, onClose }) {
  return [
    {
      id: 'name',
      header: 'Descuento',
      accessorFn: (entry) => entry.name,
      meta: { filterable: true, filterType: 'text', filterTitle: 'descuento' },
      cell: ({ row }) => <DefinitionNameCell entry={row.original} basePath={basePath} />,
    },
    {
      id: 'type',
      header: 'Tipo',
      accessorFn: (entry) => entry.discountType,
      meta: { filterable: true, filterTitle: 'tipo', filterLabel: typeLabel },
      cell: ({ row }) => <StatusPill tone={TYPE_TONE[row.original.discountType]}>{typeLabel(row.original.discountType)}</StatusPill>,
    },
    {
      id: 'value',
      header: 'Valor',
      accessorFn: (entry) => formatCalculation(entry.calculation),
      meta: { filterable: true, filterTitle: 'valor' },
      cell: ({ row }) => formatCalculation(row.original.calculation),
    },
    {
      id: 'appliesTo',
      header: 'Aplica a',
      accessorFn: (entry) => entry.applicableInvoiceType,
      meta: { filterable: true, filterTitle: 'aplica a', filterLabel: appliesToLabel },
      cell: ({ row }) => appliesToLabel(row.original.applicableInvoiceType),
    },
    {
      id: 'validity',
      header: 'Vigencia',
      accessorFn: (entry) => entry.availableFrom,
      meta: { filterable: true, filterType: 'range', rangeKind: 'date', filterTitle: 'vigencia' },
      cell: ({ row }) => formatRange(row.original.availableFrom, row.original.availableUntil),
    },
    {
      id: 'status',
      header: 'Estado',
      accessorFn: (entry) => definitionStatusKey(entry),
      meta: { filterable: true, filterTitle: 'estado', filterLabel: (key) => DEFINITION_STATUS[key]?.label ?? key },
      cell: ({ row }) => <DiscountStatusPill entry={row.original} />,
    },
    closeActionColumn({ appliesDirectly, onClose }),
  ];
}

export function buildPromotionColumns({ basePath, names, appliesDirectly, onClose }) {
  return [
    {
      id: 'name',
      header: 'Promoción',
      accessorFn: (entry) => entry.name,
      meta: { filterable: true, filterType: 'text', filterTitle: 'promoción' },
      cell: ({ row }) => <DefinitionNameCell entry={row.original} basePath={basePath} subtitle={scopeLabel(row.original, names)} />,
    },
    {
      id: 'appliesTo',
      header: 'Aplica a',
      enableSorting: false,
      accessorFn: (entry) => entry.applicableInvoiceType,
      cell: ({ row }) => appliesToLabel(row.original.applicableInvoiceType),
      meta: { filterable: true, filterTitle: 'aplica a', filterLabel: appliesToLabel },
    },
    {
      id: 'calculation',
      header: 'Cálculo',
      enableSorting: false,
      accessorFn: (entry) => formatCalculationWithInstallments(entry),
      cell: ({ row }) => formatCalculationWithInstallments(row.original),
    },
    {
      id: 'window',
      header: 'Inscripción',
      enableSorting: false,
      accessorFn: (entry) => entry.enrollmentWindowFrom,
      cell: ({ row }) => formatRange(row.original.enrollmentWindowFrom, row.original.enrollmentWindowTo),
    },
    {
      id: 'quota',
      header: 'Cupo',
      enableSorting: false,
      accessorFn: (entry) => formatQuota(entry) ?? '',
      cell: ({ row }) => formatQuota(row.original) ?? 'Sin cupo',
      meta: { align: 'right' },
    },
    {
      id: 'status',
      header: 'Estado',
      enableSorting: false,
      accessorFn: (entry) => entry.cohortPromotionStatus,
      cell: ({ row }) => <PromotionStatusPill status={row.original.cohortPromotionStatus} />,
      meta: { filterable: true, filterTitle: 'estado', filterLabel: (key) => COHORT_PROMOTION_STATUS[key]?.label ?? key },
    },
    closeActionColumn({ appliesDirectly, onClose }),
  ];
}
