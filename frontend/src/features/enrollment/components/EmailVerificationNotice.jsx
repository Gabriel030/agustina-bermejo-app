import { useState } from 'react';
import { CircleCheck, MailWarning, Send } from 'lucide-react';
import { RateLimitedError } from '@/api/client';
import { DOMAIN_ERROR_MESSAGES } from '@/api/domainErrorMessages';
import { Notice } from '@/components/Notice';
import { Button } from '@/components/ui/button';
import { useResendOwnEmailVerification } from '@/features/enrollment/hooks/useResendOwnEmailVerification';

const RESEND_FAILED_MESSAGE = 'No pudimos enviar el enlace. Probá de nuevo.';
const RATE_LIMITED_MESSAGE = 'Ya se envió hace poco. Probá de nuevo en unos minutos.';

export function EmailVerificationNotice() {
  const resend = useResendOwnEmailVerification();
  const [sent, setSent] = useState(false);

  if (sent) {
    return (
      <Notice tone="success" icon={CircleCheck} role="status">
        Te enviamos un enlace nuevo. Puede tardar unos minutos; revisá también el correo no deseado.
      </Notice>
    );
  }

  const failure = resend.error && (resend.error instanceof RateLimitedError ? RATE_LIMITED_MESSAGE : RESEND_FAILED_MESSAGE);

  return (
    <Notice tone={failure ? 'danger' : 'warning'} icon={MailWarning} role="alert">
      <span>{failure ?? DOMAIN_ERROR_MESSAGES.EMAIL_NOT_VERIFIED}</span>
      <Button
        type="button"
        variant="outline"
        size="sm"
        className="mt-1.5 w-fit max-md:h-11 max-md:w-full"
        loading={resend.isPending}
        onClick={() => resend.mutate(undefined, { onSuccess: () => setSent(true) })}
      >
        {!resend.isPending && <Send aria-hidden="true" />}
        {resend.isPending ? 'Enviando…' : failure ? 'Reintentar' : 'Reenviar enlace'}
      </Button>
    </Notice>
  );
}
