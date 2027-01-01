import { Link } from 'react-router-dom';
import { Card } from '@/components/Card';
import { InfoTip } from '@/components/charts/InfoTip';
import { Button } from '@/components/ui/button';
import { formatMoney } from '@/lib/billing';
import { cn, moneyValue } from '@/lib/utils';
import { MY_CREDIT_NOTES_PATH } from '../credit-notes/paths';
import { useMyCreditBalance } from '../hooks/useCreditNotes';

function Figure({ label, value, tone, help }) {
  return (
    <div className="flex flex-col">
      <span className="flex items-center gap-1 text-xs text-ink-faint">
        {label}
        {help && <InfoTip>{help}</InfoTip>}
      </span>
      <span className={cn('text-xl font-semibold tabular-nums text-ink', tone)}>{value}</span>
    </div>
  );
}

function amounts(list) {
  return list.map(formatMoney).join(' + ');
}

function hasAmount(list) {
  return list.some((money) => moneyValue(money) > 0);
}

export function AccountSummaryCard({ totals }) {
  const { data } = useMyCreditBalance();
  const available = data?.availableCredit;

  return (
    <Card className="flex flex-col gap-4 p-4 sm:flex-row sm:items-center sm:justify-between">
      <div className="flex flex-wrap gap-x-8 gap-y-3">
        {totals && (
          <Figure label="Total impago" value={totals.unpaid.length ? amounts(totals.unpaid) : formatMoney({ amount: '0.00', currency: 'ARS' })} />
        )}
        {totals && hasAmount(totals.overdue) && <Figure label="Vencido" value={amounts(totals.overdue)} tone="text-danger" />}
        {totals && hasAmount(totals.underReview) && <Figure label="En revisión" value={amounts(totals.underReview)} />}
        {moneyValue(available) > 0 && (
          <Figure
            label="Saldo a favor"
            value={formatMoney(available)}
            help="Importe a tu favor en la cuenta. Para usarlo o pedir su devolución, consultá en administración."
          />
        )}
      </div>
      <Button asChild variant="outline" className="min-h-11">
        <Link to={MY_CREDIT_NOTES_PATH}>Mis notas de crédito</Link>
      </Button>
    </Card>
  );
}
