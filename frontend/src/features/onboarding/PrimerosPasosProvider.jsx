import { useCallback, useEffect, useMemo, useState } from 'react';
import { useActiveRole } from '@/hooks/useActiveRole';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { needsPermissions } from '@/routes/permissionGating';
import { PrimerosPasosContext } from '@/features/onboarding/primerosPasosContext';
import { PrimerosPasosDialog } from '@/features/onboarding/components/PrimerosPasosDialog';
import { usePrimerosPasosState } from '@/features/onboarding/hooks/usePrimerosPasosState';
import { useSetupStatus } from '@/features/onboarding/hooks/useSetupStatus';
import { autoOpensPrimerosPasos, canSeePrimerosPasos, progressOf } from '@/features/onboarding/lib/setupSteps';

const SESSION_FLAG = 'primeros-pasos.shown';

function wasShownThisSession() {
  return sessionStorage.getItem(SESSION_FLAG) === '1';
}

function useAutoOpen(permissionCodes, openDialog) {
  const autoOpens = autoOpensPrimerosPasos(permissionCodes) && !wasShownThisSession();
  const status = useSetupStatus({ enabled: autoOpens });
  const saved = usePrimerosPasosState({ enabled: autoOpens });
  const hasPendingSteps = status.data ? progressOf(status.data.steps).percent < 100 : false;
  const dismissed = saved.data?.dismissed === true;
  const ready = autoOpens && status.isSuccess && saved.isSuccess;

  useEffect(() => {
    if (!ready || dismissed || !hasPendingSteps) return;
    sessionStorage.setItem(SESSION_FLAG, '1');
    openDialog();
  }, [ready, dismissed, hasPendingSteps, openDialog]);
}

export function PrimerosPasosProvider({ children }) {
  const { roleBase } = useActiveRole();
  const [isOpen, setIsOpen] = useState(false);
  const openDialog = useCallback(() => setIsOpen(true), []);
  const { permissionCodes } = useMyPermissions({ enabled: needsPermissions(roleBase) });
  const canOpen = canSeePrimerosPasos(permissionCodes);
  useAutoOpen(permissionCodes, openDialog);
  const value = useMemo(() => ({ canOpen, isOpen, open: openDialog }), [canOpen, isOpen, openDialog]);

  return (
    <PrimerosPasosContext.Provider value={value}>
      {children}
      {canOpen && <PrimerosPasosDialog open={isOpen} onOpenChange={setIsOpen} />}
    </PrimerosPasosContext.Provider>
  );
}
