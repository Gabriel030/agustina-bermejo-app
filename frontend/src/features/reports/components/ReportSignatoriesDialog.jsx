import { Link } from 'react-router-dom';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Sheet, SheetContent, SheetDescription, SheetFooter, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import { Button } from '@/components/ui/button';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { useRoleBasePath } from '@/features/academic-structure';
import { ReportSignatoriesForm } from '@/features/reports/components/ReportSignatoriesForm';
import { ReportSignatoriesReadOnly } from '@/features/reports/components/ReportSignatoriesReadOnly';
import { useReportSignatoriesEditor } from '@/features/reports/hooks/useReportSignatoriesEditor';
import { useMediaQuery } from '@/hooks/useMediaQuery';

function ReportSignatoriesBody({ canConfigure, editor }) {
  const basePath = useRoleBasePath();
  if (editor.signatories.isPending) {
    return (
      <div role="status" aria-label="Cargando firmantes" className="flex flex-col gap-3">
        <Skeleton className="h-16 w-full" />
        <Skeleton className="h-16 w-full" />
      </div>
    );
  }
  if (editor.signatories.isError) {
    return <LoadErrorState bare error={editor.signatories.error} onRetry={editor.signatories.refetch} resource="los firmantes" />;
  }
  if (!canConfigure) return <ReportSignatoriesReadOnly signers={editor.signers} />;
  if (editor.candidates.length === 0) {
    return (
      <EmptyState
        title="Todavía no hay firmantes autorizados para reportes"
        description="Autorizá «Reportes» en la pantalla de Firmantes."
        action={
          <Button asChild variant="outline">
            <Link to={`${basePath}/firmantes`}>Ir a Firmantes</Link>
          </Button>
        }
      />
    );
  }
  return <ReportSignatoriesForm editor={editor} />;
}

function ReportSignatoriesFooter({ canConfigure, editor, onClose }) {
  const formReady = canConfigure && editor.signatories.isSuccess && editor.candidates.length > 0;
  if (!formReady) {
    return (
      <Button type="button" variant="outline" onClick={onClose}>
        Cerrar
      </Button>
    );
  }
  return (
    <>
      <Button type="button" variant="link" disabled={editor.saving} onClick={editor.restoreDefaults}>
        Volver a Representante legal y Director
      </Button>
      <div className="flex flex-wrap justify-end gap-2">
        <Button type="button" variant="outline" onClick={onClose}>
          Cancelar
        </Button>
        <Button type="button" variant="primary" loading={editor.saving} disabled={!editor.canSave} onClick={editor.save}>
          Guardar
        </Button>
      </div>
    </>
  );
}

export function ReportSignatoriesDialog({ canConfigure, onClose }) {
  const compact = useMediaQuery('(max-width: 767px)');
  const editor = useReportSignatoriesEditor({ onSaved: onClose });
  const title = 'Firmantes del reporte';
  const body = <ReportSignatoriesBody canConfigure={canConfigure} editor={editor} />;
  const footer = <ReportSignatoriesFooter canConfigure={canConfigure} editor={editor} onClose={onClose} />;
  const handleOpenChange = (open) => {
    if (!open && !editor.saving) onClose();
  };

  if (compact) {
    return (
      <Sheet open onOpenChange={handleOpenChange}>
        <SheetContent side="bottom" className="max-h-[88dvh] gap-3 rounded-t-control p-4">
          <SheetHeader className="p-0">
            <SheetTitle>{title}</SheetTitle>
            <SheetDescription className="sr-only">{title}</SheetDescription>
          </SheetHeader>
          <div className="flex min-h-0 flex-col gap-4 overflow-y-auto">{body}</div>
          <SheetFooter className="flex-col gap-2 p-0 sm:flex-row sm:justify-between">{footer}</SheetFooter>
        </SheetContent>
      </Sheet>
    );
  }

  return (
    <Dialog open onOpenChange={handleOpenChange}>
      <DialogContent className="flex max-h-[calc(100dvh-2rem)] flex-col sm:max-w-130">
        <DialogHeader>
          <DialogTitle>{title}</DialogTitle>
          <DialogDescription className="sr-only">{title}</DialogDescription>
        </DialogHeader>
        <div className="flex min-h-0 flex-col gap-4 overflow-y-auto">{body}</div>
        <DialogFooter className="flex-wrap sm:justify-between">{footer}</DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
