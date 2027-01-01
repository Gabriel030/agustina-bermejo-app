import { Info } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { esAudienciaCompleta, formatearFechaHora } from '@/lib/avisos';

export function DetalleDeAviso({ aviso, soloLectura, onEditar, onEliminar, onVerDestinatarios, onSendNow, onUnschedule }) {
  const audienciaCompleta = esAudienciaCompleta(aviso);

  return (
    <div className="sticky left-4 flex max-w-[78ch] flex-col gap-3 px-4 pb-4 pt-3">
      {aviso.status === 'SCHEDULED' && (
        <div className="nota-fila flex items-start gap-2.5 py-0.5 pl-3 text-size-12-5 leading-relaxed text-ink-soft">
          <Info className="mt-0.5 h-3.5 w-3.5 shrink-0 text-primary" aria-hidden="true" />
          <span>
            Todavía no se envió. El grupo de destinatarios se calcula en el momento del envío, así que puede no
            coincidir con el de hoy.
          </span>
        </div>
      )}

      <div>
        <div className="text-size-12 font-bold uppercase tracking-[0.04em] text-ink-faint">Mensaje</div>
        <p className="mt-1 whitespace-pre-line text-size-13 leading-relaxed text-ink-soft">{aviso.body}</p>
      </div>

      {!audienciaCompleta && (
        <Button
          variant="link"
          size="inline"
          type="button"
          className="w-fit text-left text-size-12-5 font-semibold text-primary"
          onClick={() => onVerDestinatarios(aviso)}
        >
          Ver quiénes son los destinatarios
        </Button>
      )}

      {aviso.updatedAt && <div className="text-size-12 text-ink-faint">Editado el {formatearFechaHora(aviso.updatedAt)}</div>}

      {!soloLectura && (
        <div className="flex flex-wrap gap-2">
          {aviso.status !== 'SENT' && (
            <Button variant="primary" size="sm" onClick={() => onSendNow(aviso)}>
              {aviso.status === 'DRAFT' ? 'Publicar aviso' : 'Enviar ahora'}
            </Button>
          )}
          <Button variant="outline" size="sm" onClick={() => onEditar(aviso)}>
            Editar
          </Button>
          {aviso.status === 'SCHEDULED' && (
            <Button variant="outline" size="sm" onClick={() => onUnschedule(aviso)}>
              Cancelar envío
            </Button>
          )}
          <Button variant="destructive" size="sm" onClick={() => onEliminar(aviso)}>
            Eliminar
          </Button>
        </div>
      )}
    </div>
  );
}
