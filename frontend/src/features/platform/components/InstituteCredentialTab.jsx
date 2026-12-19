import { useState } from 'react';
import { KeyRound } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/Card';
import { Notice } from '@/components/Notice';
import { CredentialDialog } from '@/features/platform/components/CredentialDialog';
import { InstituteCredentialRegenerateDialog } from '@/features/platform/components/InstituteCredentialRegenerateDialog';

export function InstituteCredentialTab({ institute }) {
  const [confirming, setConfirming] = useState(false);
  const [regenerated, setRegenerated] = useState(null);

  function handleRegenerated(result) {
    setConfirming(false);
    setRegenerated({ credential: result.credential, institute });
  }

  return (
    <div className="flex flex-col gap-4">
      <Card className="flex flex-col gap-4 p-5">
        <div className="flex items-start gap-3">
          <KeyRound aria-hidden="true" className="mt-0.5 size-5 shrink-0 text-ink-soft" />
          <div className="flex flex-col gap-1">
            <h2 className="text-size-16 font-semibold text-ink">Credencial del instituto</h2>
            <p className="text-size-14 text-ink-soft">
              Es la clave con la que la instalación de {institute.name} se identifica ante la plataforma. Por seguridad no se puede volver a ver: solo se muestra una vez, al generarla.
            </p>
          </div>
        </div>
        <Notice tone="warning" role="note">
          <strong>Qué se invalida.</strong> Al revocar, la credencial actual deja de servir de inmediato: el instituto no podrá enviar su estado ni recibir cambios de módulos hasta que cargues la nueva en la variable <strong>PLATFORM_PANEL_CREDENTIAL</strong> de su instalación.
        </Notice>
        <div>
          <Button type="button" variant="destructive" className="min-h-11" onClick={() => setConfirming(true)}>
            Revocar y generar otra
          </Button>
        </div>
      </Card>
      <InstituteCredentialRegenerateDialog
        instituteId={institute.id}
        instituteName={institute.name}
        open={confirming}
        onClose={() => setConfirming(false)}
        onRegenerated={handleRegenerated}
      />
      <CredentialDialog
        registered={regenerated}
        title="Credencial nueva"
        warning="La anterior ya no funciona. Este cuadro no se cierra hasta que copies la nueva y no se vuelve a mostrar: si se pierde, hay que generar otra."
        onClose={() => setRegenerated(null)}
      />
    </div>
  );
}
