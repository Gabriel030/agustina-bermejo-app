import { useState } from 'react';
import { ChevronRight, Plus, Users } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { AddInstituteAdminDialog } from '@/features/platform/components/AddInstituteAdminDialog';
import { InstituteAdminSheet } from '@/features/platform/components/InstituteAdminSheet';
import { useInstituteAdmins } from '@/features/platform/hooks/useInstituteAdmins';
import { COMMAND_STATUS, COMMAND_TYPE_LABEL, rejectionText } from '@/features/platform/lib/instituteAdmins';
import { formatDateTime } from '@/lib/billing';

export function InstituteAdminsTab({ institute }) {
  const query = useInstituteAdmins(institute.id);
  const [adding, setAdding] = useState(false);
  const [selectedEmail, setSelectedEmail] = useState(null);

  if (query.isLoading) return <Skeleton className="h-40 w-full" aria-label="Cargando ADMINs" />;
  if (query.isError) return <LoadErrorState error={query.error} onRetry={query.refetch} resource="los ADMINs" />;

  const { admins, commands } = query.data;
  const pendingEmails = new Set(commands.filter((command) => command.status === 'PENDING').map((command) => command.email.toLowerCase()));
  const selected = admins.find((admin) => admin.email === selectedEmail) ?? null;
  const addLabel = admins.length === 0 ? 'Crear ADMIN' : 'Agregar ADMIN';
  const recent = commands.filter((command) => command.status !== 'APPLIED').slice(0, 8);

  return (
    <div className="flex flex-col gap-4">
      <div className="flex justify-end">
        <Button type="button" className="min-h-11" onClick={() => setAdding(true)}>
          <Plus aria-hidden="true" className="size-4" /> {addLabel}
        </Button>
      </div>
      <Card className="overflow-hidden">
        {admins.length === 0 ? (
          <div className="p-8">
            <EmptyState icon={Users} title="Todavía no hay ADMINs" description="Cuando el instituto se conecte y aplique el alta, aparecen acá." />
          </div>
        ) : (
          <ul className="divide-y divide-border">
            {admins.map((admin) => (
              <li key={admin.email}>
                <Button type="button" variant="ghost" onClick={() => setSelectedEmail(admin.email)} className="h-auto min-h-14 w-full justify-start gap-3 rounded-none px-4 py-3 text-left font-normal">
                  <span className="flex min-w-0 flex-1 flex-col">
                    <span className="truncate text-size-14 font-semibold text-ink">{admin.fullName}</span>
                    <span className="truncate text-size-13 text-ink-soft">{admin.email}</span>
                  </span>
                  {pendingEmails.has(admin.email.toLowerCase()) && <StatusPill tone="warning" dot>Cambio pendiente</StatusPill>}
                  <StatusPill tone={admin.active ? 'success' : 'neutral'} dot>{admin.active ? 'Activo' : 'De baja'}</StatusPill>
                  <ChevronRight aria-hidden="true" className="size-4 shrink-0 text-ink-faint" />
                </Button>
              </li>
            ))}
          </ul>
        )}
      </Card>
      {recent.length > 0 && (
        <Card className="flex flex-col gap-2 p-4">
          <h2 className="text-size-14 font-semibold text-ink">Pedidos al instituto</h2>
          <ul className="flex flex-col gap-2">
            {recent.map((command) => (
              <li key={command.id} className="flex flex-wrap items-center gap-2 text-size-13 text-ink-soft">
                <StatusPill tone={COMMAND_STATUS[command.status].tone} dot>{COMMAND_STATUS[command.status].label}</StatusPill>
                <span>{COMMAND_TYPE_LABEL[command.type]} · {command.fullName ?? command.email}</span>
                <span className="text-ink-faint">{formatDateTime(command.requestedAt)}</span>
                {command.status === 'REJECTED' && <span className="font-semibold text-danger">{rejectionText(command.rejectionCode)}</span>}
              </li>
            ))}
          </ul>
        </Card>
      )}
      <AddInstituteAdminDialog instituteId={institute.id} open={adding} onClose={() => setAdding(false)} />
      <InstituteAdminSheet
        instituteId={institute.id}
        admin={selected}
        hasPending={selected ? pendingEmails.has(selected.email.toLowerCase()) : false}
        onClose={() => setSelectedEmail(null)}
      />
    </div>
  );
}
