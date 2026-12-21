import { Lock, ReceiptText, TriangleAlert, Wallet } from 'lucide-react';
import { InfoTip } from '@/components/InfoTip';
import { Skeleton } from '@/components/Skeleton';
import { StatCard } from '@/components/StatCard';
import { formatPeriod } from '@/lib/billing';
import { useRoleBasePath } from '@/features/academic-structure';
import { useAccountStatementsSummary } from '@/features/billing/hooks/useAccountStatements';
import { formatMoneyList, monthLongName, pluralize } from './accountStatements';

const VALUE_CLASS = 'font-heading text-size-26 leading-tight font-bold';

function Value({ loading, failed, tone = 'text-ink', children }) {
  if (loading) return <Skeleton className="h-8 w-28" />;
  return <span className={`${VALUE_CLASS} ${failed ? 'text-ink-faint' : tone}`}>{failed ? '–' : children}</span>;
}

export function AccountStatementsSummary() {
  const { data, isLoading, isError } = useAccountStatementsSummary();
  const accountBase = useRoleBasePath();
  const failed = isError && !data;
  const collectedPayments = (data?.collected ?? []).reduce((total, entry) => total + entry.payments, 0);
  const failedHint = 'No pudimos cargar este dato';

  return (
    <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4">
      <StatCard
        label="Cobrado en el mes"
        icon={Wallet}
        to={`${accountBase}/financiero`}
        hint={failed ? failedHint : data && `${pluralize(collectedPayments, 'pago', 'pagos')} · ${formatPeriod(data.month)}`}
      >
        <Value loading={isLoading} failed={failed}>
          {data && formatMoneyList((data.collected ?? []).map((entry) => entry.amount))}
        </Value>
      </StatCard>
      <StatCard
        label="Deuda vencida"
        icon={TriangleAlert}
        to={`${accountBase}/facturacion?estado=con-cuota-vencida`}
        hint={failed ? failedHint : data && `${pluralize(data.studentsWithOverdue, 'alumno', 'alumnos')} con cuota vencida`}
      >
        <Value loading={isLoading} failed={failed} tone="text-danger">
          {data && formatMoneyList(data.overdueDebt)}
        </Value>
      </StatCard>
      <StatCard
        label={
          <span className="inline-flex items-center gap-1">
            Bloqueados por deuda
            <InfoTip label="Qué significa bloqueado por deuda">
              Alumnos con más cuotas vencidas de las que permite la regla de bloqueo por deuda y sin una excepción vigente. No pueden anotarse a materias ni a mesas de examen.
            </InfoTip>
          </span>
        }
        icon={Lock}
        hint={failed ? failedHint : 'No pueden anotarse a materias'}
      >
        <Value loading={isLoading} failed={failed}>
          {data?.blockedStudents}
        </Value>
      </StatCard>
      <StatCard
        label="Comprobantes emitidos"
        icon={ReceiptText}
        to="?tab=comprobantes"
        hint={failed ? failedHint : data && `Emisión de ${monthLongName(data.month)}`}
      >
        <Value loading={isLoading} failed={failed}>
          {data?.issuedInvoices}
        </Value>
      </StatCard>
    </div>
  );
}
