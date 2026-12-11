import { useId } from 'react';
import { StatusPill } from '@/components/StatusPill';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { formatMoney, moneyValue } from '@/lib/utils';
import { discardReasonLabel, discountTypeLabel } from './feeSimulatorLabels';

function DiscountResult({ discount, total }) {
  if (discount.winner) {
    return (
      <div className="flex flex-col items-start gap-1.5">
        <StatusPill tone="success" dot>
          Gana
        </StatusPill>
        <span className="text-xs text-ink-soft">{`Deja el menor importe: ${formatMoney(total)}.`}</span>
      </div>
    );
  }
  return (
    <div className="flex flex-col items-start gap-1.5">
      <StatusPill tone="neutral">Descartado</StatusPill>
      <span className="text-xs text-ink-soft">{discardReasonLabel(discount)}</span>
    </div>
  );
}

export function FeeDiscountsTable({ discounts, total }) {
  const titleId = useId();
  return (
    <div className="flex flex-col gap-2">
      <h4 id={titleId} className="text-sm font-semibold text-ink">
        Descuentos que compiten por esta cuota
      </h4>
      <Table aria-labelledby={titleId} className="table-fixed">
        <TableHeader>
          <TableRow>
            <TableHead scope="col" className="w-[42%]">Descuento</TableHead>
            <TableHead scope="col" className="w-[22%] text-right">Ahorro</TableHead>
            <TableHead scope="col" className="w-[36%]">Resultado</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {discounts.map((discount) => (
            <TableRow key={`${discount.discountType}-${discount.name}`} className={discount.winner ? 'bg-tone-success-bg' : undefined}>
              <TableCell className="whitespace-normal align-top">
                <span className="block font-medium text-ink">{discount.name}</span>
                <span className="block text-xs text-ink-faint">{discountTypeLabel(discount.discountType)}</span>
              </TableCell>
              <TableCell className="whitespace-normal text-right align-top tabular-nums">{moneyValue(discount.saving) > 0 ? formatMoney(discount.saving) : '—'}</TableCell>
              <TableCell className="whitespace-normal align-top">
                <DiscountResult discount={discount} total={total} />
              </TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>
    </div>
  );
}
