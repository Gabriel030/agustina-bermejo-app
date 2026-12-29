import { useEffect, useRef } from 'react';
import { CircleAlert, Fingerprint } from 'lucide-react';
import { InstitutionBrand } from '@/components/InstitutionBrand';
import { Notice } from '@/components/Notice';
import { PageTitle } from '@/components/PageTitle';
import { Button } from '@/components/ui/button';
import { toast } from '@/components/ui/toast-store';
import { useAuth } from '@/context/AuthContext';
import { usePasskeyActivationFlow } from '@/features/identity/hooks/usePasskeyActivationFlow';
import { passkeyErrorMessage } from '@/features/identity/lib/passkeyErrors';
import { dismissPasskeyOfferOnThisDevice, snoozePasskeyOffer } from '@/lib/passkeyDevice';

export function LoginPasskeyOffer({ password, onDone }) {
  const { enableRelock } = useAuth();
  const prepared = useRef(false);
  const activation = usePasskeyActivationFlow({
    onPasswordChangeRequired: onDone,
    onActivated: () => {
      enableRelock();
      toast.success('Huella activada en este equipo');
      onDone();
    },
  });
  const { step, deviceName, submitName, mustRestart, error } = activation;
  const busy = activation.isStarting || activation.isSaving || (step === 'waiting' && !error) || (step === 'name' && !error);

  useEffect(() => {
    if (step !== 'name' || prepared.current) return;
    prepared.current = true;
    submitName(deviceName);
  }, [step, deviceName, submitName]);

  function activate() {
    prepared.current = false;
    if (step === 'name' && !mustRestart) submitName(deviceName);
    else if (step === 'waiting' && !mustRestart) activation.retryCredential();
    else {
      activation.restart();
      activation.submitPassword(password);
    }
  }

  function leave(remember) {
    remember();
    onDone();
  }

  return (
    <div className="flex flex-col gap-3.5">
      <InstitutionBrand />
      <PageTitle className="text-center">Activá la huella o el rostro</PageTitle>
      <p className="text-center text-size-13 text-ink-soft">
        Activala solo si este celular es tuyo. Te la vamos a pedir al volver a abrir la app.
      </p>
      {error && (
        <Notice tone="danger" role="alert" className="flex items-start gap-2">
          <CircleAlert className="mt-0.5 size-4 shrink-0" aria-hidden="true" />
          <span>{passkeyErrorMessage(error)}</span>
        </Notice>
      )}
      <Button type="button" variant="primary" disabled={busy} aria-busy={busy || undefined} onClick={activate} className="w-full gap-2 py-6 font-bold">
        <Fingerprint aria-hidden="true" />
        {busy ? 'Activando…' : 'Activar huella'}
      </Button>
      <Button type="button" variant="outline" disabled={busy} onClick={() => leave(snoozePasskeyOffer)}>
        Ahora no
      </Button>
      <Button type="button" variant="link" disabled={busy} onClick={() => leave(dismissPasskeyOfferOnThisDevice)}>
        No volver a preguntar en este equipo
      </Button>
    </div>
  );
}
