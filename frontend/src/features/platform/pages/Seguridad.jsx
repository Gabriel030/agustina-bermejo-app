import { useState } from 'react';
import { CircleAlert, ShieldCheck } from 'lucide-react';
import { Card } from '@/components/Card';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { PageContainer } from '@/components/PageContainer';
import { RecoveryCodesPanel } from '@/components/RecoveryCodesPanel';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { useMfaStatus } from '@/features/platform/hooks/useMfaStatus';
import { useRegenerateRecoveryCodes } from '@/features/platform/hooks/useRegenerateRecoveryCodes';
import { instituteErrorMessage } from '@/features/platform/lib/instituteView';

const TITLE = 'Seguridad de la cuenta';
const DESCRIPTION = 'Verificación en dos pasos y códigos de recuperación.';

function remainingText(status) {
  if (status.totalRecoveryCodes === 0) return 'No tenés códigos de recuperación.';
  return `Te quedan ${status.remainingRecoveryCodes} de ${status.totalRecoveryCodes} códigos de recuperación.`;
}

export function Seguridad() {
  const query = useMfaStatus();
  const regenerate = useRegenerateRecoveryCodes();
  const [code, setCode] = useState('');
  const [freshCodes, setFreshCodes] = useState(null);

  async function handleSubmit(event) {
    event.preventDefault();
    if (!code.trim()) return;
    try {
      const result = await regenerate.mutateAsync(code.trim());
      setFreshCodes(result.recoveryCodes);
      setCode('');
    } catch {
      setCode('');
    }
  }

  if (query.isLoading) {
    return (
      <PageContainer title={TITLE} description={DESCRIPTION}>
        <Skeleton className="h-40 w-full" aria-label="Cargando la seguridad de la cuenta" />
      </PageContainer>
    );
  }
  if (query.isError) {
    return (
      <PageContainer title={TITLE} description={DESCRIPTION}>
        <LoadErrorState error={query.error} onRetry={query.refetch} resource="la seguridad de la cuenta" />
      </PageContainer>
    );
  }

  const status = query.data;

  return (
    <PageContainer title={TITLE} description={DESCRIPTION}>
      <Card className="flex flex-col gap-4 p-6">
        <div className="flex items-center gap-2 text-size-14 text-ink">
          <ShieldCheck className="size-5 text-primary" aria-hidden="true" />
          <span>
            Verificación en dos pasos: <b>{status.enabled ? 'activa' : 'no activada'}</b>
          </span>
        </div>
        {!status.enabled && (
          <Notice tone="warning" role="note">
            Esta instalación no exige el segundo factor. Se activa con la configuración del servidor.
          </Notice>
        )}
        {status.enabled && <p className="text-size-13 text-ink-soft">{remainingText(status)}</p>}
      </Card>
      {status.enabled && (
        <Card className="flex flex-col gap-4 p-6">
          <h2 className="text-size-14 font-bold text-ink">Códigos de recuperación</h2>
          {freshCodes ? (
            <>
              <Notice tone="success" role="status">
                Estos son tus códigos nuevos. Los anteriores ya no sirven y estos no se vuelven a mostrar.
              </Notice>
              <RecoveryCodesPanel codes={freshCodes} />
              <div>
                <Button type="button" variant="outline" onClick={() => setFreshCodes(null)}>
                  Listo, ya los guardé
                </Button>
              </div>
            </>
          ) : (
            <form onSubmit={handleSubmit} className="flex max-w-sm flex-col gap-3">
              <div>
                <label htmlFor="regenerate-code" className="mb-1.5 block text-size-12 font-semibold text-ink-soft">
                  Código actual de la aplicación
                </label>
                <Input
                  id="regenerate-code"
                  value={code}
                  onChange={(event) => setCode(event.target.value)}
                  inputMode="numeric"
                  autoComplete="one-time-code"
                  maxLength={6}
                  placeholder="000000"
                  className="tabular-nums tracking-widest"
                  disabled={regenerate.isPending}
                />
                <p className="mt-1.5 text-size-12 text-ink-faint">Generar códigos nuevos invalida los anteriores.</p>
              </div>
              {regenerate.isError && (
                <Notice tone="danger" role="alert" className="flex items-start gap-2">
                  <CircleAlert className="mt-0.5 size-4 shrink-0" aria-hidden="true" />
                  <span>{instituteErrorMessage(regenerate.error)}</span>
                </Notice>
              )}
              <div>
                <Button type="submit" disabled={regenerate.isPending || !code.trim()}>
                  {regenerate.isPending ? 'Generando…' : 'Generar códigos nuevos'}
                </Button>
              </div>
            </form>
          )}
        </Card>
      )}
    </PageContainer>
  );
}
