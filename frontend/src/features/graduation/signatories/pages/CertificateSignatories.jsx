import { useCallback, useState } from 'react';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { Plus, Lock, PenLine } from 'lucide-react';
import { ReadOnlyNotice } from '@/components/ReadOnlyNotice';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { Buscador } from '@/components/Buscador';
import { Sheet, SheetContent, SheetDescription, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import { Button } from '@/components/ui/button';
import { SignatoriesTable } from '@/features/graduation/signatories/components/SignatoriesTable';
import { SignatoryForm } from '@/features/graduation/signatories/components/SignatoryForm';
import { useCertificateSignatories } from '@/features/graduation/signatories/hooks/useCertificateSignatories';

export function CertificateSignatories() {
  const { permissionCodes } = useMyPermissions();
  const canManage = permissionCodes?.has('certificate.signers_manage') ?? false;
  const [editing, setEditing] = useState(null);
  const [creating, setCreating] = useState(false);
  const [search, setSearch] = useState('');
  const signatories = useCertificateSignatories();

  const rows = signatories.data?.content ?? [];
  const forbidden = signatories.error?.status === 403;

  const needle = search.trim().toLowerCase();
  const visibleRows = rows.filter((row) => !needle || `${row.name} ${row.role}`.toLowerCase().includes(needle));
  const openSignatory = useCallback((signatory) => setEditing(signatory), []);

  function startCreating() {
    setEditing(null);
    setCreating(true);
  }

  const action = canManage && !signatories.isError && (
    <Button type="button" variant="primary" onClick={startCreating}>
      <Plus aria-hidden="true" className="size-4" />
      Nuevo firmante
    </Button>
  );

  function renderBody() {
    if (signatories.isPending) {
      return (
        <div role="status" aria-label="Cargando firmantes" className="flex flex-col gap-3">
          <Skeleton className="h-14 w-full" />
          <Skeleton className="h-14 w-full" />
          <Skeleton className="h-14 w-full" />
        </div>
      );
    }
    if (forbidden) {
      return (
        <Card className="flex flex-1 flex-col p-12" role="alert">
          <EmptyState icon={Lock} title="No tenés permiso para ver los firmantes" description="Pedile acceso al ADMIN del instituto." />
        </Card>
      );
    }
    if (signatories.isError) {
      return <LoadErrorState error={signatories.error} onRetry={signatories.refetch} resource="los firmantes" />;
    }
    if (rows.length === 0) {
      return (
        <Card className="flex flex-1 flex-col p-8">
          <EmptyState
            icon={PenLine}
            title="Todavía no hay firmantes cargados"
            description={
              canManage
                ? 'Sin firmantes no se pueden emitir certificados ni constancias. Cargá al primero con su rol, su firma escaneada y los documentos que puede firmar.'
                : 'Sin firmantes no se pueden emitir certificados ni constancias. Pedile al ADMIN que cargue los firmantes.'
            }
            action={
              canManage && (
                <Button type="button" variant="primary" onClick={startCreating}>
                  Crear el primer firmante
                </Button>
              )
            }
          />
        </Card>
      );
    }
    return (
      <div className="flex flex-col gap-3">
        <Buscador ariaLabel="Buscar por nombre o cargo" placeholder="Buscar por nombre o cargo" value={search} onChange={setSearch} />
        <SignatoriesTable rows={visibleRows} canEdit={canManage} searching={needle !== ''} onOpen={openSignatory} />
      </div>
    );
  }

  return (
    <PageContainer
      title="Firmantes"
      description="Quiénes firman los certificados y constancias y qué documentos puede firmar cada uno."
      action={action || undefined}
    >
      {permissionCodes != null && !canManage && !signatories.isError && <ReadOnlyNotice>Los firmantes los administra el ADMIN.</ReadOnlyNotice>}
      {renderBody()}
      <Sheet
        open={creating || editing !== null}
        onOpenChange={(open) => {
          if (!open) {
            setCreating(false);
            setEditing(null);
          }
        }}
      >
        <SheetContent className="overflow-y-auto p-4 sm:max-w-xl">
          <SheetHeader>
            <SheetTitle>{creating ? 'Nuevo firmante' : (editing?.name ?? 'Firmante')}</SheetTitle>
            <SheetDescription>{creating ? 'Cargá su cargo, su firma escaneada y los documentos que puede firmar.' : editing?.role}</SheetDescription>
          </SheetHeader>
          {(creating || editing) && (
            <SignatoryForm
              key={creating ? 'new' : editing.id}
              signatory={creating ? null : editing}
              canEdit={canManage}
              onClose={() => {
                setCreating(false);
                setEditing(null);
              }}
            />
          )}
        </SheetContent>
      </Sheet>
    </PageContainer>
  );
}
