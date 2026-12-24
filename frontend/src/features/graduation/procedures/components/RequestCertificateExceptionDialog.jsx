import { useRef } from 'react';
import { describeError } from '@/api/describeError';
import { Notice } from '@/components/Notice';
import { ResponsiveFormDialog } from '@/components/ResponsiveFormDialog';
import { Button } from '@/components/ui/button';
import { OrganismFields } from '@/features/graduation/certificate-exceptions/components/ExceptionFormFields';
import { useExceptionForm } from '@/features/graduation/certificate-exceptions/hooks/useExceptionForm';
import { STUDENT_EXCEPTION_FORM } from '@/features/graduation/certificate-exceptions/lib/certificateExceptions';
import { useRequestOwnCertificateException } from '../hooks/useOwnCertificateException';

export function RequestCertificateExceptionDialog({ enrollmentId, onClose, onRequested }) {
  const form = useExceptionForm();
  const request = useRequestOwnCertificateException(enrollmentId);
  const submittedRef = useRef(false);

  function submit(event) {
    event.preventDefault();
    if (!form.isValid) return;
    request.mutate(
      {
        organismKind: form.values.organismKind,
        organismReference: form.values.organismReference.trim(),
        reason: form.values.reason.trim(),
      },
      {
        onSuccess: () => {
          submittedRef.current = true;
          onRequested();
        },
      },
    );
  }

  function keepFocusOnPendingStatus(event) {
    if (submittedRef.current) event.preventDefault();
  }

  return (
    <ResponsiveFormDialog
      title="Pedir excepción"
      description="Dirección decide si podés generar tu constancia con deuda."
      pending={request.isPending}
      onClose={onClose}
      onCloseAutoFocus={keepFocusOnPendingStatus}
    >
      <form className="flex flex-col gap-3" onSubmit={submit} noValidate>
        <OrganismFields
          values={form.values}
          errors={form.errors}
          onChange={form.onChange}
          onBlur={form.onBlur}
          form={STUDENT_EXCEPTION_FORM}
        />
        {request.isError && (
          <Notice tone="danger" role="alert">
            {describeError(request.error).message}
          </Notice>
        )}
        <div className="flex flex-col-reverse gap-2 sm:flex-row sm:justify-end">
          <Button type="button" variant="outline" className="min-h-11 md:min-h-0" disabled={request.isPending} onClick={onClose}>
            Cancelar
          </Button>
          <Button type="submit" variant="primary" className="min-h-11 md:min-h-0" disabled={!form.isValid || request.isPending}>
            {request.isPending ? 'Enviando…' : 'Enviar pedido'}
          </Button>
        </div>
      </form>
    </ResponsiveFormDialog>
  );
}
