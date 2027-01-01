import { Card } from '@/components/Card';
import { Button } from '@/components/ui/button';
import { ProgressBar } from '@/components/ProgressBar';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { usePrimerosPasos } from '@/features/onboarding/primerosPasosContext';
import { useSetupStatus } from '@/features/onboarding/hooks/useSetupStatus';
import { autoOpensPrimerosPasos, progressOf } from '@/features/onboarding/lib/setupSteps';

export function PrimerosPasosPrompt({ fallback }) {
  const { permissionCodes } = useMyPermissions();
  const { open } = usePrimerosPasos();
  const guided = autoOpensPrimerosPasos(permissionCodes);
  const status = useSetupStatus({ enabled: guided });
  const progress = status.data ? progressOf(status.data.steps) : null;
  if (!guided || !progress || progress.percent === 100) return fallback;

  return (
    <Card className="flex flex-col gap-3 px-6 py-8">
      <h2 className="font-heading text-size-16 font-semibold text-ink">Primeros pasos</h2>
      <p className="text-size-14 text-ink-faint">
        Tu instituto todavía se está configurando: {progress.done} de {progress.total} pasos hechos.
      </p>
      <ProgressBar value={progress.percent} ariaLabel="Avance de la configuración inicial" showValue={false} />
      <div>
        <Button type="button" onClick={open}>
          Abrir Primeros pasos
        </Button>
      </div>
    </Card>
  );
}
