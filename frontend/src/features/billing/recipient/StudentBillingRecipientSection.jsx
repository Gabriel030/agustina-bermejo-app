import { useState } from 'react';
import { Info, Pencil } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/Card';
import { DescriptionList } from '@/components/DescriptionList';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { useMyModules } from '@/hooks/useMyModules';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { BillingRecipientHistory } from './BillingRecipientHistory';
import { StudentBillingRecipientSheet } from './StudentBillingRecipientSheet';
import { formatBillingDocument, formatChangeMoment, selfIdentityOf, VAT_CONDITION_LABELS } from './billingRecipient';
import { useStudentBillingRecipient, useStudentBillingRecipientHistory } from './useBillingRecipient';

const MANAGE_PERMISSION = 'billing.manage_any_billing_recipient';
const SECTION_TITLE = 'text-size-11 font-bold uppercase tracking-widest text-ink-faint';

function recipientItems(recipient, identity, lastChange) {
  const isThirdParty = recipient.mode === 'THIRD_PARTY';
  const name = isThirdParty ? recipient.legalName : identity?.legalName ?? recipient.legalName;
  const documentType = isThirdParty ? recipient.documentType : identity?.documentType ?? recipient.documentType;
  const documentNumber = isThirdParty ? recipient.documentNumber : identity?.documentNumber ?? recipient.documentNumber;
  const vat = isThirdParty ? VAT_CONDITION_LABELS[recipient.vatCondition] : VAT_CONDITION_LABELS.CONSUMIDOR_FINAL;
  const items = [
    {
      label: 'Se factura a',
      className: 'font-semibold',
      value: (
        <span className="inline-flex flex-wrap items-center gap-2">
          {name ?? '—'}
          <StatusPill tone={isThirdParty ? 'accent' : 'neutral'}>{isThirdParty ? 'Tercero' : 'Por defecto'}</StatusPill>
        </span>
      ),
    },
    { label: 'Documento', className: 'font-semibold', value: formatBillingDocument(documentType, documentNumber) },
    { label: 'Condición frente al IVA', className: 'font-semibold', value: vat ?? '—' },
  ];
  if (isThirdParty) {
    items.push({ label: 'Domicilio fiscal', className: 'font-semibold', value: recipient.fiscalAddress ?? '—' });
    items.push({ label: 'Correo del comprobante', className: 'font-semibold', value: recipient.email ?? '—' });
  }
  items.push(
    lastChange
      ? { label: 'Última modificación', className: 'font-semibold', value: `${formatChangeMoment(lastChange.changedAt).slice(0, 10)} · ${lastChange.changedByName ?? 'Usuario'}` }
      : { label: 'Última modificación', className: 'text-ink-faint', value: 'Sin cambios: se usan los datos del legajo.' },
  );
  return items;
}

export function StudentBillingRecipientSection({ studentId, student }) {
  const { billingEnabled } = useMyModules();
  const { permissionCodes } = useMyPermissions();
  const allowed = billingEnabled && (permissionCodes?.has(MANAGE_PERMISSION) ?? false);
  const recipient = useStudentBillingRecipient(studentId, { enabled: allowed });
  const history = useStudentBillingRecipientHistory(studentId, { enabled: allowed });
  const [editing, setEditing] = useState(false);

  if (!allowed) return null;

  const identity = selfIdentityOf(student);
  const lastChange = history.data?.[0];

  return (
    <div className="flex flex-col gap-6">
      <section aria-label="Datos de facturación" className="flex flex-col gap-2.5">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <h3 className={SECTION_TITLE}>Datos de facturación</h3>
          {recipient.data && (
            <Button type="button" variant="outline" size="sm" className="max-md:min-h-11" onClick={() => setEditing(true)}>
              <Pencil aria-hidden="true" />
              Editar datos
            </Button>
          )}
        </div>
        {recipient.isLoading && (
          <Card className="flex flex-col gap-3 p-4" aria-busy="true" aria-label="Cargando los datos de facturación">
            <Skeleton className="h-6 w-full" />
            <Skeleton className="h-6 w-full" />
            <Skeleton className="h-6 w-full" />
          </Card>
        )}
        {recipient.isError && (
          <Card className="p-4">
            <LoadErrorState bare error={recipient.error} onRetry={() => recipient.refetch()} resource="los datos de facturación" />
          </Card>
        )}
        {recipient.data && (
          <Card className="flex flex-col gap-3 p-4">
            {student?.minor && (
              <Notice tone="accent" icon={Info} title="Alumno menor de edad">
                Estos datos los carga solo la administración, con un adulto responsable.
              </Notice>
            )}
            <DescriptionList labelWidth="13rem" items={recipientItems(recipient.data, identity, lastChange)} />
          </Card>
        )}
      </section>

      <section aria-label="Historial de cambios de facturación" className="flex flex-col gap-2.5">
        <h3 className={SECTION_TITLE}>Historial de cambios de facturación</h3>
        <BillingRecipientHistory history={history} identity={identity} studentPersonId={student?.id} />
      </section>

      {editing && recipient.data && (
        <StudentBillingRecipientSheet
          studentId={studentId}
          recipient={recipient.data}
          identity={identity}
          subtitle={identity ? `${identity.legalName} · DNI ${identity.documentNumber}` : 'Alumno'}
          onClose={() => setEditing(false)}
        />
      )}
    </div>
  );
}
