import { useEffect, useRef, useState } from 'react';
import { ChevronRight, Info } from 'lucide-react';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { ProgressBar } from '@/components/ProgressBar';
import {
  CATEGORIA_AVISO_LABEL,
  esAudienciaCompleta,
  estadoDeVigencia,
  formatearFechaCorta,
  formatearFechaHora,
} from '@/lib/avisos';

function CeldaFecha({ principal, secundario }) {
  return (
    <td className="whitespace-nowrap px-3 py-[11px] text-size-12 text-ink-faint">
      {principal ?? <span className="text-ink-faint">—</span>}
      {secundario && <small className="block text-size-10-5 text-ink-faint opacity-85">{secundario}</small>}
    </td>
  );
}

function CeldaLectura({ aviso }) {
  if (aviso.status === 'SCHEDULED') return <span className="text-ink-faint">Sin enviar</span>;
  if (!aviso.readTracked) {
    return (
      <span className="text-ink-faint" title="Es anterior al registro de lectura">
        Sin registro
      </span>
    );
  }
  const porcentaje = aviso.recipientCount > 0 ? (aviso.readCount / aviso.recipientCount) * 100 : 0;
  return (
    <div className="flex min-w-[110px] flex-col gap-1">
      <ProgressBar
        value={porcentaje}
        label={`Lectura de “${aviso.title}”`}
        showValue={false}
        tone={porcentaje < 50 ? 'warning' : 'accent'}
        className="[&>div:first-child]:sr-only"
      />
      <span className="tabular-nums text-ink-soft">
        {aviso.readCount} de {aviso.recipientCount}
      </span>
    </div>
  );
}

function useAnchoDelScroller(scrollerRef, activo) {
  const [ancho, setAncho] = useState(null);

  useEffect(() => {
    const scroller = scrollerRef?.current;
    if (!activo || !scroller || typeof ResizeObserver === 'undefined') return undefined;
    const observer = new ResizeObserver(([entrada]) => setAncho(entrada.contentRect.width));
    observer.observe(scroller);
    return () => observer.disconnect();
  }, [scrollerRef, activo]);

  return ancho;
}

export function FilaAviso({ aviso, scrollerRef, soloLectura, onEditar, onEliminar, onVerDestinatarios }) {
  const [abierto, setAbierto] = useState(false);
  const detalleRef = useRef(null);
  const anchoVisible = useAnchoDelScroller(scrollerRef, abierto);
  const vigencia = estadoDeVigencia(aviso);
  const audienciaCompleta = esAudienciaCompleta(aviso);

  return (
    <>
      <tr className="fila-aviso cursor-pointer transition-colors" data-abierto={abierto} onClick={() => setAbierto((v) => !v)}>
        <td className="col-aviso px-3 py-[11px]">
          <span className="flex items-center gap-2">
            <ChevronRight
              className={`h-3.5 w-3.5 shrink-0 text-ink-faint transition-transform ${abierto ? 'rotate-90' : ''}`}
              aria-hidden="true"
            />
            <span className="min-w-0 text-balance font-heading text-size-14 font-medium leading-snug text-ink">
              {aviso.title}
              {aviso.urgent && (
                <StatusPill tone="danger" className="ml-1.5 align-[2px] px-2 py-0.5 text-size-10">
                  Urgente
                </StatusPill>
              )}
            </span>
          </span>
        </td>
        <td className="whitespace-nowrap px-3 py-[11px] text-size-12-5 text-ink-soft">
          {CATEGORIA_AVISO_LABEL[aviso.category] ?? aviso.category}
        </td>
        <td className="px-3 py-[11px] text-size-12-5 text-ink-soft">
          <Button
            type="button"
            variant="ghost"
            className="h-auto cursor-pointer rounded-full border-0 p-0 font-normal transition-[filter] duration-(--dur-fast) ease-standard hover:bg-transparent hover:brightness-105 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-(--focus-ring)"
            aria-label={`Ver destinatarios: ${aviso.audienceLabel}`}
            onClick={(e) => {
              e.stopPropagation();
              onVerDestinatarios(aviso);
            }}
          >
            <StatusPill tone={audienciaCompleta ? 'neutral' : 'accent'} className="whitespace-nowrap">
              {aviso.audienceLabel}
            </StatusPill>
          </Button>
        </td>
        <td className="px-3 py-[11px] text-size-12-5">
          <StatusPill tone={vigencia.tone}>{vigencia.label}</StatusPill>
        </td>
        <td className="px-3 py-[11px] text-size-12-5">
          <CeldaLectura aviso={aviso} />
        </td>
        <CeldaFecha principal={formatearFechaCorta(aviso.createdAt)} />
        <CeldaFecha
          principal={aviso.status === 'SCHEDULED' ? formatearFechaCorta(aviso.scheduledFor) : formatearFechaCorta(aviso.sentAt)}
          secundario={aviso.status === 'SCHEDULED' ? 'programado' : null}
        />
        <CeldaFecha principal={formatearFechaCorta(aviso.expiresAt)} />
      </tr>

      {abierto && (
        <tr className="detalle-aviso">
          <td colSpan={8} className="px-4 pb-4 pt-0">
            <div
              ref={detalleRef}
              className="sticky left-4 flex max-w-[78ch] flex-col gap-3"
              style={anchoVisible ? { width: `${anchoVisible - 32}px` } : undefined}
            >
              {aviso.status === 'SCHEDULED' && (
                <div className="nota-fila flex items-start gap-2.5 py-0.5 pl-3 text-size-12-5 leading-relaxed text-ink-soft">
                  <Info className="mt-0.5 h-3.5 w-3.5 shrink-0 text-brand" aria-hidden="true" />
                  <span>
                    Todavía no se envió. El grupo de destinatarios se calcula en el momento del envío, así que puede no
                    coincidir con el de hoy.
                  </span>
                </div>
              )}

              <div>
                <div className="text-size-10-5 font-bold uppercase tracking-[0.04em] text-ink-faint">Mensaje</div>
                <p className="mt-1 whitespace-pre-line text-size-13 leading-relaxed text-ink-soft">{aviso.body}</p>
              </div>

              {!audienciaCompleta && (
                <Button
                  variant="link"
                  size="inline"
                  type="button"
                  className="w-fit text-left text-size-12-5 font-semibold text-brand"
                  onClick={() => onVerDestinatarios(aviso)}
                  >
                  Ver quiénes son los destinatarios
                </Button>
              )}

              {aviso.updatedAt && (
                <div className="text-size-11-5 text-ink-faint">Editado el {formatearFechaHora(aviso.updatedAt)}</div>
              )}

              {!soloLectura && (
                <div className="flex flex-wrap gap-2">
                  <Button variant="outline" size="sm" onClick={() => onEditar(aviso)}>
                    Editar
                  </Button>
                  <Button variant="destructive" size="sm" onClick={() => onEliminar(aviso)}>
                    Eliminar
                  </Button>
                </div>
              )}
            </div>
          </td>
        </tr>
      )}
    </>
  );
}
