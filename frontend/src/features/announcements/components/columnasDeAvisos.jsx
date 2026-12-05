import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { CeldaFecha, CeldaLectura } from './CeldasDeAviso';
import {
  CATEGORIA_AVISO_LABEL,
  esAudienciaCompleta,
  estadoDeVigencia,
  formatearFechaCorta,
} from '@/lib/avisos';

export function columnasDeAvisos({ onVerDestinatarios }) {
  return [
    {
      id: 'titulo',
      header: 'Aviso',
      accessorFn: (aviso) => aviso.title,
      cell: ({ row }) => (
        <span className="block min-w-0 max-w-[320px] text-balance font-heading text-size-14 font-medium leading-snug text-ink">
          {row.original.title}
          {row.original.urgent && (
            <StatusPill tone="danger" className="ml-1.5 align-[2px] px-2 py-0.5 text-size-12">
              Urgente
            </StatusPill>
          )}
        </span>
      ),
      meta: { cardTitle: true },
      enableSorting: false,
    },
    {
      id: 'categoria',
      header: 'Categoría',
      accessorFn: (aviso) => CATEGORIA_AVISO_LABEL[aviso.category] ?? aviso.category,
      cell: ({ row }) => (
        <span className="whitespace-nowrap text-size-12-5 text-ink-soft">
          {CATEGORIA_AVISO_LABEL[row.original.category] ?? row.original.category}
        </span>
      ),
      enableSorting: false,
    },
    {
      id: 'audiencia',
      header: 'Audiencia',
      accessorFn: (aviso) => aviso.audienceLabel,
      cell: ({ row }) => {
        const aviso = row.original;
        return (
          <Button
            type="button"
            variant="ghost"
            className="h-auto cursor-pointer rounded-full border-0 p-0 font-normal hover:bg-transparent"
            aria-label={`Ver destinatarios: ${aviso.audienceLabel}`}
            onClick={() => onVerDestinatarios(aviso)}
          >
            <StatusPill tone={esAudienciaCompleta(aviso) ? 'neutral' : 'accent'} className="whitespace-nowrap">
              {aviso.audienceLabel}
            </StatusPill>
          </Button>
        );
      },
      enableSorting: false,
    },
    {
      id: 'estado',
      header: 'Estado',
      accessorFn: (aviso) => estadoDeVigencia(aviso).label,
      cell: ({ row }) => {
        const vigencia = estadoDeVigencia(row.original);
        return <StatusPill tone={vigencia.tone}>{vigencia.label}</StatusPill>;
      },
      enableSorting: false,
    },
    {
      id: 'lectura',
      header: 'Leído por',
      accessorFn: (aviso) => aviso.readCount,
      cell: ({ row }) => <CeldaLectura aviso={row.original} />,
      meta: { cardBlock: true },
      enableSorting: false,
    },
    {
      id: 'creado',
      header: 'Creado',
      accessorFn: (aviso) => aviso.createdAt,
      cell: ({ row }) => <CeldaFecha principal={formatearFechaCorta(row.original.createdAt)} />,
      enableSorting: false,
    },
    {
      id: 'envio',
      header: 'Envío',
      accessorFn: (aviso) => (aviso.status === 'SCHEDULED' ? aviso.scheduledFor : aviso.sentAt),
      cell: ({ row }) => {
        const aviso = row.original;
        const programado = aviso.status === 'SCHEDULED';
        return (
          <CeldaFecha
            principal={formatearFechaCorta(programado ? aviso.scheduledFor : aviso.sentAt)}
            secundario={programado ? 'programado' : null}
          />
        );
      },
      enableSorting: false,
    },
    {
      id: 'vence',
      header: 'Vence',
      accessorFn: (aviso) => aviso.expiresAt,
      cell: ({ row }) => <CeldaFecha principal={formatearFechaCorta(row.original.expiresAt)} />,
      enableSorting: false,
    },
  ];
}
