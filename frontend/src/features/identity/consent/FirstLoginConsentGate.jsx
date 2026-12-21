import { useRef, useState } from 'react';
import { useLocation } from 'react-router-dom';
import { describeError } from '@/api/describeError';
import { Card } from '@/components/Card';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { useAuth } from '@/context/AuthContext';
import { useContactConsents, useUpdateContactConsent } from '@/features/identity/hooks/useContactConsents';
import { useAcceptLegalDocuments, usePendingLegalAcceptances } from '@/features/identity/hooks/useLegal';
import { InstitutionalNoticesCheckbox, LegalLink } from '@/features/identity/consent/InstitutionalNoticesCheckbox';

const OPEN_PATH_PREFIXES = ['/legal/', '/confirmar-responsable', '/login', '/registrarse'];
const GENERIC_SAVE_ERROR = 'No pudimos guardar tu aceptación. Intentá de nuevo.';

export function FirstLoginConsentGate({ children }) {
  const { usuario, logout } = useAuth();
  const { pathname } = useLocation();
  const { data, isPending } = useContactConsents({ enabled: Boolean(usuario), retry: false });
  const { data: pending, isPending: isPendingLegal } = usePendingLegalAcceptances(Boolean(usuario));
  const [accepted, setAccepted] = useState(false);
  const [saveError, setSaveError] = useState('');
  const [saving, setSaving] = useState(false);
  const errorRef = useRef(null);
  const update = useUpdateContactConsent();
  const acceptLegal = useAcceptLegalDocuments();
  const isOpenPath = OPEN_PATH_PREFIXES.some((prefix) => pathname.startsWith(prefix));
  const hasNoRecord =
    Array.isArray(data) &&
    data.some((entry) => entry.channel === 'EMAIL' && entry.category === 'INSTITUTIONAL' && entry.hasRecord === false);
  const pendingTypes =
    pending && !pending.guardianConfirmationRequired ? pending.documents.map((document) => document.type) : [];
  const alreadyAccepted = pending && !pending.guardianConfirmationRequired
    ? ['TERMS', 'PRIVACY'].filter((type) => !pendingTypes.includes(type))
    : [];

  if (usuario && !isOpenPath && (isPending || (isPendingLegal && hasNoRecord))) {
    return (
      <div className="flex min-h-screen items-center justify-center px-4 py-8" role="status" aria-label="Cargando">
        <Card className="flex w-full max-w-[480px] flex-col gap-4 p-6 sm:p-10">
          <Skeleton className="h-6 w-4/5" />
          <Skeleton className="h-4 w-3/5" />
          <Skeleton className="h-20" />
          <Skeleton className="h-10" />
        </Card>
      </div>
    );
  }
  if (!usuario || isOpenPath || !hasNoRecord) return children;

  async function submit() {
    setSaveError('');
    setSaving(true);
    try {
      if (pendingTypes.length > 0) {
        try {
          await acceptLegal.mutateAsync();
        } catch (error) {
          setSaveError(describeError(error, { fallback: GENERIC_SAVE_ERROR }).message);
          return;
        }
      }
      try {
        await update.mutateAsync({ channel: 'EMAIL', category: 'INSTITUTIONAL', granted: true });
      } catch {
        setSaveError(GENERIC_SAVE_ERROR);
      }
    } finally {
      setSaving(false);
      requestAnimationFrame(() => errorRef.current?.focus());
    }
  }

  const withTerms = pendingTypes.length > 0;

  return (
    <div className="flex min-h-screen items-center justify-center px-4 py-8">
      <Card className="flex w-full max-w-[480px] flex-col gap-4 p-6 sm:p-10">
        <h1 className="font-heading text-lg font-bold text-ink">
          {withTerms
            ? 'Antes de seguir, aceptá los avisos y los términos de uso'
            : 'Antes de seguir, aceptá los avisos de la institución'}
        </h1>
        <p className="text-size-13 text-ink-soft">
          {withTerms ? 'Leé los documentos antes de aceptar.' : 'Para continuar, aceptá recibir los avisos institucionales.'}
        </p>
        <InstitutionalNoticesCheckbox
          id="first-login-notices"
          checked={accepted}
          onCheckedChange={setAccepted}
          disabled={saving}
          documents={pendingTypes}
          termsVersion={pendingTypes.length === 1 ? pending.documents[0].version : undefined}
        />
        {alreadyAccepted.length > 0 && (
          <p className="text-size-12 text-ink-soft">
            {withTerms ? (
              <>
                La <LegalLink type={alreadyAccepted[0]} /> no cambió: ya la aceptaste.
              </>
            ) : (
              <>
                Ya aceptaste los <LegalLink type="TERMS" /> y la <LegalLink type="PRIVACY" />.
              </>
            )}
          </p>
        )}
        {saveError && (
          <p ref={errorRef} tabIndex={-1} role="alert" className="rounded-control bg-danger-bg px-3 py-2 text-xs font-medium text-danger">
            {saveError}
          </p>
        )}
        <p id="first-login-hint" className="text-size-12 text-ink-soft">
          {accepted ? '' : 'Marcá la casilla para poder continuar.'}
        </p>
        <Button variant="primary" aria-describedby="first-login-hint" disabled={!accepted} loading={saving} onClick={submit}>
          Continuar
        </Button>
        <Button variant="ghost" onClick={logout}>
          Cerrar sesión
        </Button>
      </Card>
    </div>
  );
}
