import { useState } from 'react';
import { AuthCardTitle } from '@/components/AuthCardTitle';
import { Notice } from '@/components/Notice';
import { RecoveryCodesPanel } from '@/components/RecoveryCodesPanel';
import { Button } from '@/components/ui/button';

export function MfaCodesStep({ title, subtitle, codes, notice, continueLabel = 'Continuar', onContinue }) {
  const [saved, setSaved] = useState(false);
  const [busy, setBusy] = useState(false);

  async function handleContinue() {
    setBusy(true);
    try {
      await onContinue();
    } finally {
      setBusy(false);
    }
  }

  return (
    <>
      <AuthCardTitle title={title} subtitle={subtitle} />
      <div className="flex flex-col gap-4">
        {notice && (
          <Notice tone="warning" role="note">
            {notice}
          </Notice>
        )}
        {codes && <RecoveryCodesPanel codes={codes} />}
        {codes && (
          <label className="flex items-start gap-2 text-size-13 text-ink">
            <input type="checkbox" className="mt-0.5 size-4" checked={saved} onChange={(event) => setSaved(event.target.checked)} />
            Guardé mis códigos en un lugar seguro
          </label>
        )}
        <Button type="button" variant="primary" className="w-full rounded-control py-6 text-size-14-5 font-bold" disabled={(codes && !saved) || busy} onClick={handleContinue}>
          {continueLabel}
        </Button>
      </div>
    </>
  );
}
