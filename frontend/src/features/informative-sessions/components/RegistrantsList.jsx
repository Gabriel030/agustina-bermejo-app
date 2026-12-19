import { useMemo, useState } from 'react';
import { Clock, Send } from 'lucide-react';
import { RateLimitedError } from '@/api/client';
import { DataTable } from '@/components/table/DataTable';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { toast } from '@/components/ui/toast-store';
import { useResendRegistrantEmailVerification } from '@/features/informative-sessions/hooks/useResendRegistrantEmailVerification';
import { describeMutationFailure } from '@/features/informative-sessions/lib/sessionErrors';
import { toTimeField } from '@/features/informative-sessions/lib/sessionSchedule';
import { formatDateTime } from '@/lib/billing';

const EMAIL_STATUS_OPTIONS = [
  { value: 'VERIFIED', label: 'Verificado' },
  { value: 'UNVERIFIED', label: 'Sin verificar' },
];
const RESEND_FAILED_MESSAGE = 'No pudimos enviar el enlace. Probá de nuevo.';

function isWaiting(registrant) {
  return Boolean(registrant.nextResendAt) && new Date(registrant.nextResendAt).getTime() > Date.now();
}

function ResendCell({ sessionId, registrant }) {
  const resend = useResendRegistrantEmailVerification(sessionId);
  const [justSent, setJustSent] = useState(false);
  if (registrant.emailVerified) return <span className="sr-only">Sin acción</span>;

  function send() {
    resend.mutate(registrant.id, {
      onSuccess: () => {
        setJustSent(true);
        toast.success(`Enviamos el enlace a ${registrant.displayName}.`);
      },
      onError: (error) => {
        if (error instanceof RateLimitedError) {
          const retryAt = error.retryAfterSeconds ? new Date(Date.now() + error.retryAfterSeconds * 1000).toISOString() : null;
          toast.warning(retryAt ? `Ya se envió hace poco. Podés reenviarlo a las ${toTimeField(retryAt)}.` : 'Ya se envió hace poco. Probá de nuevo en unos minutos.');
          return;
        }
        toast.error(describeMutationFailure(error, RESEND_FAILED_MESSAGE));
      },
    });
  }

  if (isWaiting(registrant)) {
    return (
      <div className="flex flex-col items-end gap-0.5">
        <Button type="button" variant="outline" size="sm" className="max-md:h-11" disabled aria-label={`Reenviar enlace a ${registrant.displayName}, disponible a las ${toTimeField(registrant.nextResendAt)}`}>
          <Clock aria-hidden="true" />
          Disponible a las {toTimeField(registrant.nextResendAt)}
        </Button>
        {justSent && <span className="text-size-12 text-ink-soft">Enviado hace un momento</span>}
      </div>
    );
  }
  return (
    <div className="flex justify-end">
      <Button
        type="button"
        variant="outline"
        size="sm"
        className="max-md:h-11"
        loading={resend.isPending}
        aria-label={`Reenviar enlace de verificación a ${registrant.displayName}`}
        onClick={send}
      >
        {!resend.isPending && <Send aria-hidden="true" />}
        {resend.isPending ? 'Enviando…' : 'Reenviar enlace'}
      </Button>
    </div>
  );
}

function buildColumns(sessionId, canResend) {
  const columns = [
    {
      id: 'name',
      header: 'Nombre',
      accessorFn: (registrant) => registrant.displayName,
      meta: { cardTitle: true, filterable: true, filterType: 'text', filterTitle: 'nombre', headerClassName: 'min-w-[200px]' },
      cell: ({ row }) => <span className="font-bold text-ink">{row.original.displayName}</span>,
    },
    {
      id: 'email',
      header: 'Correo',
      accessorFn: (registrant) => registrant.email,
      meta: { filterable: true, filterType: 'text', filterTitle: 'correo' },
      cell: ({ row }) => <span className="text-ink-soft [overflow-wrap:anywhere]">{row.original.email}</span>,
    },
    {
      id: 'emailStatus',
      header: 'Estado del correo',
      accessorFn: (registrant) => (registrant.emailVerified ? 'VERIFIED' : 'UNVERIFIED'),
      enableSorting: false,
      meta: { filterable: true, filterOptions: EMAIL_STATUS_OPTIONS, filterTitle: 'estado del correo' },
      cell: ({ row }) =>
        row.original.emailVerified ? (
          <StatusPill tone="success">Verificado</StatusPill>
        ) : (
          <StatusPill tone="warning">Sin verificar</StatusPill>
        ),
    },
    {
      id: 'registeredAt',
      header: 'Inscripto el',
      accessorFn: (registrant) => registrant.registeredAt.slice(0, 10),
      sortingFn: (a, b) => a.original.registeredAt.localeCompare(b.original.registeredAt),
      meta: { filterable: true, filterType: 'range', rangeKind: 'date', filterTitle: 'fecha' },
      cell: ({ row }) => <span className="tabular-nums text-ink-soft">{formatDateTime(row.original.registeredAt)}</span>,
    },
  ];
  if (canResend) {
    columns.push({
      id: 'actions',
      header: '',
      enableSorting: false,
      meta: { align: 'right' },
      cell: ({ row }) => <ResendCell sessionId={sessionId} registrant={row.original} />,
    });
  }
  return columns;
}

export function RegistrantsList({ sessionId, registrants, canResend = false, emptyState }) {
  const columns = useMemo(() => buildColumns(sessionId, canResend), [sessionId, canResend]);
  return (
    <DataTable
      columns={columns}
      data={registrants}
      getRowId={(registrant) => String(registrant.id)}
      initialSorting={[{ id: 'registeredAt', desc: false }]}
      minWidth={760}
      caption="Inscriptos de la reunión"
      emptyState={emptyState}
      filteredEmptyState={emptyState}
    />
  );
}
