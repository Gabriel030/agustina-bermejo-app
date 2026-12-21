import { Laptop, Pencil, Smartphone, Trash2, KeyRound } from 'lucide-react';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { formatDate, formatDateTime } from '@/lib/billing';

const KIND_ICONS = { PHONE: Smartphone, COMPUTER: Laptop, OTHER: KeyRound };

export function PasskeyDeviceRow({ passkey, onRename, onRemove, readOnly = false }) {
  const Icon = KIND_ICONS[passkey.deviceKind] ?? KeyRound;
  const notUsedLabel = readOnly ? 'Todavía no la usó' : 'Todavía no la usaste';
  return (
    <li className="flex items-center gap-3 rounded-card border border-border bg-surface px-3 py-3">
      <span className="flex size-10 shrink-0 items-center justify-center rounded-control bg-accent-soft text-accent-ink">
        <Icon className="size-5" aria-hidden="true" />
      </span>
      <div className="min-w-0 flex-1">
        <div className="flex flex-wrap items-center gap-2">
          <b className="break-words text-size-13 text-ink">{passkey.deviceName}</b>
          {passkey.suspect && <StatusPill tone="warning">Revisá este dispositivo</StatusPill>}
        </div>
        <p className="text-size-12 text-ink-faint">
          Activada el {formatDate(passkey.createdAt)} · {passkey.lastUsedAt ? `Último uso: ${formatDateTime(passkey.lastUsedAt)}` : notUsedLabel}
        </p>
      </div>
      {!readOnly && (
        <div className="flex shrink-0 gap-1">
          <Button type="button" variant="outline" size="icon" aria-label={`Renombrar ${passkey.deviceName}`} onClick={() => onRename(passkey)} className="max-md:size-11 md:w-auto md:gap-1.5 md:px-2.5">
            <Pencil aria-hidden="true" />
            <span className="max-md:hidden">Renombrar</span>
          </Button>
          <Button
            type="button"
            variant="outline"
            size="icon"
            aria-label={`Quitar ${passkey.deviceName}`}
            onClick={() => onRemove(passkey)}
            className="text-danger hover:text-danger max-md:size-11 md:w-auto md:gap-1.5 md:px-2.5"
          >
            <Trash2 aria-hidden="true" />
            <span className="max-md:hidden">Quitar</span>
          </Button>
        </div>
      )}
    </li>
  );
}
