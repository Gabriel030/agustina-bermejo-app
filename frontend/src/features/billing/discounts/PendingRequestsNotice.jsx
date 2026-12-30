import { Link } from 'react-router-dom';
import { CheckCircle2, Clock } from 'lucide-react';
import { Card } from '@/components/Card';
import { Button } from '@/components/ui/button';
import { useAuthorizationRequests } from '../hooks/useAuthorizationRequests';
import { PENDING_STATUSES, inboxPath } from '../authorization/authorizationRequests';
import { useCan } from '@/hooks/useCan';

const PENDING_COUNT_SEARCH = { statuses: PENDING_STATUSES, sort: 'EXPIRES_ON', descending: false, page: 0, size: 1 };

function pluralize(count, singular, plural) {
  return count === 1 ? singular : plural;
}

export function PendingRequestsNotice({ roleBase }) {
  const { data } = useAuthorizationRequests(PENDING_COUNT_SEARCH);
  const decides = useCan('billing.decide_authorization_request');
  const total = data?.totalElements ?? 0;
  if (!total) return null;
  const Icon = decides ? CheckCircle2 : Clock;

  return (
    <Card className="flex flex-wrap items-center gap-3 px-4 py-3">
      <span className="flex size-9 shrink-0 items-center justify-center rounded-card bg-neutral-bg text-ink-soft">
        <Icon className="size-4" aria-hidden="true" />
      </span>
      <div className="min-w-0 flex-1 text-sm">
        <p className="font-semibold text-ink">
          {decides
            ? `${total} ${pluralize(total, 'pedido espera', 'pedidos esperan')} tu decisión`
            : `Tenés ${total} ${pluralize(total, 'pedido esperando', 'pedidos esperando')} al ADMIN`}
        </p>
        <p className="text-ink-faint">
          {decides
            ? 'Descuentos, promociones y otras operaciones de facturación propuestas.'
            : 'Aparecen en la lista cuando el ADMIN los aprueba.'}
        </p>
      </div>
      <Button asChild variant="outline" size="sm">
        <Link to={inboxPath(roleBase)}>{decides ? 'Ver en Aprobaciones' : 'Ver mis pedidos'}</Link>
      </Button>
    </Card>
  );
}
