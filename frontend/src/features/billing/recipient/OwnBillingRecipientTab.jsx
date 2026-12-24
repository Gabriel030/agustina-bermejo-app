import { useState } from 'react';
import { Info, Lock, Receipt, TriangleAlert } from 'lucide-react';
import { describeError } from '@/api/describeError';
import { toast } from '@/components/ui/toast-store';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Card } from '@/components/Card';
import { ChangesBar } from '@/components/ChangesBar';
import { ChangesTable } from '@/components/ChangesTable';
import { DescriptionList } from '@/components/DescriptionList';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { Skeleton } from '@/components/Skeleton';
import { useActiveRole } from '@/hooks/useActiveRole';
import { BillingRecipientEditor } from './BillingRecipientEditor';
import { buildRecipientChangeRows, describeRecipient, selfIdentityOf, toChangeRequest, VAT_CONDITION_LABELS, formatBillingDocument } from './billingRecipient';
import { useChangeOwnBillingRecipient, useOwnBillingRecipient } from './useBillingRecipient';
import { useBillingRecipientDraft } from './useBillingRecipientDraft';

const MINOR_ERROR_CODE = 'BILLING_RECIPIENT_MINOR_NOT_ALLOWED';

function MinorReadOnlyView({ recipient, identity }) {
  const isThirdParty = recipient.mode === 'THIRD_PARTY';
  const name = isThirdParty ? recipient.legalName : identity?.legalName ?? recipient.legalName;
  const documentType = isThirdParty ? recipient.documentType : identity?.documentType ?? recipient.documentType;
  const documentNumber = isThirdParty ? recipient.documentNumber : identity?.documentNumber ?? recipient.documentNumber;
  const vat = isThirdParty ? VAT_CONDITION_LABELS[recipient.vatCondition] : VAT_CONDITION_LABELS.CONSUMIDOR_FINAL;
  return (
    <div className="flex flex-col gap-4">
      <Notice tone="neutral" icon={Lock} title="Los datos de facturación los carga la administración">
        Como sos menor de edad, los datos de a quién se factura los completa el instituto con un adulto responsable. Si necesitás cambiarlos, consultá en Secretaría.
      </Notice>
      <DescriptionList
        labelWidth="13rem"
        items={[
          { label: 'Se factura a', value: <b>{name ?? '—'}</b> },
          { label: 'Documento', value: <b>{formatBillingDocument(documentType, documentNumber)}</b> },
          { label: 'Condición frente al IVA', value: <b>{vat ?? '—'}</b> },
        ]}
      />
    </div>
  );
}

function ReviewDialog({ rows, backToSelf, pending, serverError, onBack, onConfirm }) {
  return (
    <Dialog open onOpenChange={(open) => !open && !pending && onBack()}>
      <DialogContent className="sm:max-w-xl">
        <DialogHeader>
          <DialogTitle>Revisá antes de guardar</DialogTitle>
          <DialogDescription>Datos de facturación</DialogDescription>
        </DialogHeader>
        <ChangesTable rows={rows} />
        {backToSelf ? (
          <Notice tone="neutral" icon={Info}>
            Los datos de la empresa dejan de usarse, pero quedan en el historial que ve la administración.
          </Notice>
        ) : (
          <Notice tone="warning" icon={TriangleAlert}>
            Confirmás que tenés autorización de esa persona o empresa para cargar sus datos.
          </Notice>
        )}
        {serverError && (
          <p role="alert" className="text-size-13 font-semibold text-danger">
            {serverError}
          </p>
        )}
        <DialogFooter>
          <Button type="button" variant="outline" className="min-h-11 md:min-h-0" disabled={pending} onClick={onBack}>
            Volver a editar
          </Button>
          <Button type="button" variant="primary" className="min-h-11 md:min-h-0" loading={pending} onClick={onConfirm}>
            Confirmar y guardar
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}

export function OwnBillingRecipientTab({ person }) {
  const { data: recipient, isLoading, isError, error, refetch } = useOwnBillingRecipient();
  const { roleBase } = useActiveRole();
  const change = useChangeOwnBillingRecipient();
  const form = useBillingRecipientDraft(recipient);
  const [reviewing, setReviewing] = useState(false);
  const [serverError, setServerError] = useState(null);
  const [lockedAsMinor, setLockedAsMinor] = useState(false);

  if (isLoading) {
    return (
      <Card className="flex flex-col gap-3 p-5" aria-busy="true" aria-label="Cargando tus datos de facturación">
        <Skeleton className="h-11 w-full" />
        <Skeleton className="h-11 w-full" />
        <Skeleton className="h-11 w-full" />
      </Card>
    );
  }
  if (isError) {
    return <LoadErrorState error={error} onRetry={refetch} resource="tus datos de facturación" />;
  }

  const identity = selfIdentityOf(person);
  if (lockedAsMinor) {
    return (
      <Card className="p-5">
        <MinorReadOnlyView recipient={recipient} identity={identity} />
      </Card>
    );
  }

  const editable = roleBase === 'alumno';
  const backToSelf = form.draft.mode === 'SELF';
  const rows = buildRecipientChangeRows(recipient, form.draft, identity, { onlyChanged: true });

  function handleReview() {
    if (!form.isValid) {
      form.revealErrors();
      return;
    }
    setServerError(null);
    setReviewing(true);
  }

  function closeReview() {
    setReviewing(false);
    setServerError(null);
  }

  async function handleConfirm() {
    try {
      await change.mutateAsync(toChangeRequest(form.draft));
    } catch (failure) {
      if (failure?.code === MINOR_ERROR_CODE) {
        closeReview();
        setLockedAsMinor(true);
        return;
      }
      setServerError(describeError(failure).message);
      return;
    }
    form.discard();
    closeReview();
    toast.success('Datos de facturación guardados. Se aplican a tus próximos pagos.');
  }

  return (
    <div className="flex flex-col gap-4">
      <Card className="flex flex-col gap-4 p-5">
        <div>
          <h2 className="font-heading text-size-16 font-bold text-ink">¿A nombre de quién se factura?</h2>
          <p className="text-size-14 text-ink-soft">Elegí quién figura en los comprobantes de tus pagos.</p>
        </div>

        {recipient.mode === 'THIRD_PARTY' && form.changeCount === 0 && (
          <Notice tone="neutral" icon={Receipt}>
            Tus próximos pagos se facturan a <b>{recipient.legalName}</b>. Los pagos ya registrados conservan los datos que tenían.
          </Notice>
        )}

        <fieldset disabled={!editable} className="min-w-0">
          <BillingRecipientEditor
            idPrefix="own-billing"
            groupLabel="A nombre de quién se factura"
            draft={form.draft}
            errors={form.errors}
            showRequiredErrors={form.showRequiredErrors}
            onChange={form.change}
            authorizationNotice
            emailHint="Los avisos de deuda siguen llegando solo a vos."
            selfOption={{ title: 'Yo, con mi DNI', description: describeRecipient({ mode: 'SELF' }, identity ?? recipient) }}
            thirdPartyOption={{ title: 'Otra persona o empresa', description: 'Un familiar o una empresa que paga por vos.' }}
          />
        </fieldset>
      </Card>

      <ChangesBar
        changeCount={form.changeCount}
        readOnly={!editable}
        onDiscard={form.discard}
        onReview={handleReview}
      />

      {reviewing && (
        <ReviewDialog
          rows={rows}
          backToSelf={backToSelf}
          pending={change.isPending}
          serverError={serverError}
          onBack={closeReview}
          onConfirm={handleConfirm}
        />
      )}
    </div>
  );
}
