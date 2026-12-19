import { useState } from 'react';
import { AuthCardTitle } from '@/components/AuthCardTitle';
import { Button } from '@/components/ui/button';
import { MfaCodeForm } from '@/features/identity/components/mfa/MfaCodeForm';

export function MfaVerifyStep({ onSubmit, onExpired, onCancel }) {
  const [recovery, setRecovery] = useState(false);

  return (
    <>
      <AuthCardTitle
        title={recovery ? 'Código de recuperación' : 'Verificá que sos vos'}
        subtitle={recovery ? 'Ingresá uno de los códigos que guardaste. Cada uno se usa una sola vez.' : 'Ingresá el código de 6 dígitos de tu aplicación.'}
      />
      <MfaCodeForm
        key={recovery ? 'recovery' : 'totp'}
        label="Código"
        submitLabel={recovery ? 'Ingresar' : 'Verificar'}
        busyLabel="Verificando…"
        recovery={recovery}
        onSubmit={onSubmit}
        onExpired={onExpired}
      />
      <div className="mt-5 flex flex-col items-center gap-2">
        <Button type="button" variant="link" className="h-auto p-0 text-size-12 font-semibold" onClick={() => setRecovery(!recovery)}>
          {recovery ? 'Volver al código de la aplicación' : 'No tengo mi aplicación: usar un código de recuperación'}
        </Button>
        <Button type="button" variant="ghost" onClick={onCancel}>
          Cerrar sesión
        </Button>
      </div>
      {recovery && (
        <p className="mt-4 text-center text-size-12 text-ink-faint">
          Sin aplicación ni códigos no hay recuperación por correo: se restablece desde el servidor.
        </p>
      )}
    </>
  );
}
