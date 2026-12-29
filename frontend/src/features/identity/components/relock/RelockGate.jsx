import { Dialog } from 'radix-ui';
import { PageTitle } from '@/components/PageTitle';
import { useAuth } from '@/context/AuthContext';
import { RelockScreen } from '@/features/identity/components/relock/RelockScreen';

const keep = (event) => event.preventDefault();

export function RelockGate({ children }) {
  const { lock } = useAuth();

  if (lock === 'cold') {
    return (
      <main className="min-h-screen bg-background">
        <PageTitle className="sr-only">Sesión bloqueada</PageTitle>
        <RelockScreen />
      </main>
    );
  }

  return (
    <>
      {children}
      <Dialog.Root open={lock === 'warm'}>
        <Dialog.Portal>
          <Dialog.Content
            className="pointer-events-auto fixed inset-0 z-[100] overflow-y-auto bg-background"
            onEscapeKeyDown={keep}
            onPointerDownOutside={keep}
            onInteractOutside={keep}
            aria-describedby={undefined}
          >
            <Dialog.Title className="sr-only">Sesión bloqueada</Dialog.Title>
            <RelockScreen />
          </Dialog.Content>
        </Dialog.Portal>
      </Dialog.Root>
    </>
  );
}
