import { formatPeriod } from '@/lib/billing';
import { formatMoney } from '@/lib/utils';

function InstallmentList({ title, installments }) {
  return (
    <div>
      <div className="text-size-12 text-ink-faint">{title}</div>
      <ul aria-label={title} className="mt-1 flex flex-col gap-1">
        {installments.map((installment) => (
          <li key={installment.period} className="flex justify-between gap-3 text-size-13 text-ink">
            <span>{formatPeriod(installment.period)}</span>
            <span>{formatMoney(installment.amount)}</span>
          </li>
        ))}
      </ul>
    </div>
  );
}

export function CourseEntryAmounts({ preview }) {
  if (!preview?.installments?.length) return null;
  return (
    <div className="flex flex-col gap-3 rounded-card bg-muted px-4 py-3">
      <InstallmentList title="Para entrar" installments={preview.installments} />
      <div className="flex justify-between gap-3 border-t border-border pt-2 font-semibold text-ink">
        <span>Total para entrar</span>
        <span>{formatMoney(preview.amount)}</span>
      </div>
      {preview.remainingInstallments?.length > 0 && (
        <InstallmentList title="Después, cuota por mes" installments={preview.remainingInstallments} />
      )}
    </div>
  );
}
