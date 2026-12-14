import { ChevronDown, Download } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuTrigger } from '@/components/ui/dropdown-menu';
import { EXPORT_FORMAT_LABELS } from '@/features/reports/lib/statusMatrix';

export function StatusMatrixExportMenu({ canExport, canReadPersonalData, exporting, pendingFormat, onExport }) {
  return (
    <div className="flex flex-col items-end gap-1">
      <DropdownMenu>
        <DropdownMenuTrigger asChild>
          <Button type="button" variant="primary" loading={exporting} disabled={!canExport || exporting}>
            <Download className="size-4" aria-hidden="true" />
            {exporting ? EXPORT_FORMAT_LABELS[pendingFormat].busy : 'Exportar'}
            <ChevronDown className="size-4" aria-hidden="true" />
          </Button>
        </DropdownMenuTrigger>
        <DropdownMenuContent align="end" className="w-72 bg-dialog-bg">
          {Object.entries(EXPORT_FORMAT_LABELS).map(([format, label]) => (
            <DropdownMenuItem key={format} onSelect={() => onExport(format)} className="flex-col items-start gap-0.5 py-2.5">
              <span className="font-semibold text-ink">{label.option}</span>
              <span className="text-size-13 text-ink-soft">{label.description}</span>
            </DropdownMenuItem>
          ))}
          {canReadPersonalData && (
            <p className="border-t border-border px-2 pt-2 pb-1 text-size-13 text-ink-soft">
              Incluye el DNI de los alumnos. Solo para roles con permiso sobre datos personales; se registra en auditoría.
            </p>
          )}
        </DropdownMenuContent>
      </DropdownMenu>
      {!canExport && (
        <span className="max-w-72 text-right text-size-13 text-ink-soft">
          Tu rol puede ver este reporte pero no exportarlo. Pedile acceso a Dirección.
        </span>
      )}
    </div>
  );
}
