import { useState } from 'react';
import { CircleCheck, Fingerprint } from 'lucide-react';
import { Notice } from '@/components/Notice';
import { Button } from '@/components/ui/button';
import { PasskeyActivationDialog } from '@/features/identity/components/passkeys/PasskeyActivationDialog';
import { usePasskeyAvailability } from '@/features/identity/hooks/usePasskeys';
import { isPasskeySupported } from '@/features/identity/lib/passkeyBrowser';
import { dismissPasskeyOfferOnThisDevice, shouldOfferPasskey, snoozePasskeyOffer } from '@/lib/passkeyDevice';

function PasskeyOffer() {
  const availability = usePasskeyAvailability();
  const [activating, setActivating] = useState(false);
  const [outcome, setOutcome] = useState(null);

  if (availability.data?.available !== true || outcome === 'dismissed') return null;

  if (outcome === 'activated') {
    return (
      <Notice tone="success" icon={CircleCheck} role="status">
        Ingreso con huella o rostro activado en este equipo.
      </Notice>
    );
  }

  function dismiss(remember) {
    remember();
    setOutcome('dismissed');
  }

  return (
    <section aria-label="Ingreso con huella o rostro" className="flex flex-col gap-3 rounded-card border border-primary/30 bg-surface p-4">
      <div className="flex items-start gap-3">
        <Fingerprint className="mt-0.5 size-5 shrink-0 text-primary" aria-hidden="true" />
        <div>
          <h2 className="text-size-14 font-semibold text-ink">Entrá más rápido</h2>
          <p className="text-size-13 text-ink-soft">Usá tu huella, rostro o PIN la próxima vez en este equipo.</p>
        </div>
      </div>
      <div className="flex flex-col gap-2 sm:flex-row">
        <Button type="button" variant="primary" onClick={() => setActivating(true)} className="max-md:min-h-11">
          Activar
        </Button>
        <Button type="button" variant="outline" onClick={() => dismiss(snoozePasskeyOffer)} className="max-md:min-h-11">
          Ahora no
        </Button>
        <Button type="button" variant="ghost" onClick={() => dismiss(dismissPasskeyOfferOnThisDevice)} className="max-md:min-h-11">
          No en este equipo
        </Button>
      </div>
      {activating && (
        <PasskeyActivationDialog
          open
          onOpenChange={setActivating}
          onActivated={() => {
            setActivating(false);
            setOutcome('activated');
          }}
          onPasswordChangeRequired={() => dismiss(snoozePasskeyOffer)}
        />
      )}
    </section>
  );
}

export function PasskeyOfferBanner() {
  const [eligible] = useState(() => isPasskeySupported() && shouldOfferPasskey());
  return eligible ? (
    <div className="mx-auto w-full max-w-[1248px] pb-3">
      <PasskeyOffer />
    </div>
  ) : null;
}
