import { SearchX } from 'lucide-react';
import { SendNowDialog } from '../components/SendNowDialog';
import { useState } from 'react';
import { useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { toast } from '@/components/ui/toast-store';
import { Card } from '@/components/Card';
import { PageContainer } from '@/components/PageContainer';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { EmptyState } from '@/components/EmptyState';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Checkbox } from '@/components/ui/checkbox';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { SeccionDestinatarios } from '../components/SeccionDestinatarios';
import { SeccionMensaje } from '../components/SeccionMensaje';
import { EnvioYCaducidad } from '../components/EnvioYCaducidad';
import { TiraDeConsecuencias } from '../components/TiraDeConsecuencias';
import { RosterSegmento } from '../components/RosterSegmento';
import { useAvisos, useRosterDeAviso } from '../hooks/useAvisos';
import { useSegmentosDeAudiencia } from '../hooks/useSegmentosDeAudiencia';
import { usePreviewDeAudiencia } from '../hooks/usePreviewDeAudiencia';
import { useAnnouncementEmailSetting } from '@/features/institution';
import { useEditarAviso } from '../hooks/useEditarAviso';
import { useScheduleDraft } from '../hooks/useSendAnnouncementNow';
import { aPayload, cambiosQueMerecenAviso, desdeAviso, mensajeDeErrorDeAviso, SPEC_INICIAL, specFromAnnouncement, unirCambios } from '../lib/formularioDeAviso';
import { ESTADO_AVISO_LABEL, formatearFechaHora } from '@/lib/avisos';
import { LoadErrorState } from '@/components/LoadErrorState';

export function AvisoEditar() {
  const { sectionId, avisoId } = useParams();
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const tipo = searchParams.get('type') === 'COURSE' ? 'COURSE' : 'PROGRAM';
  const esCurso = tipo === 'COURSE';

  const { data: avisos, isLoading, isError, error, refetch } = useAvisos(sectionId, tipo);
  const aviso = (avisos ?? []).find((a) => String(a.id) === avisoId);
  const draft = aviso?.status === 'DRAFT';
  const pending = !!aviso && aviso.status !== 'SENT';

  const [valores, setValores] = useState(null);
  const [spec, setSpec] = useState(SPEC_INICIAL);
  const [envioAbierto, setEnvioAbierto] = useState(false);
  const [rosterAbierto, setRosterAbierto] = useState(false);
  const [sendingNow, setSendingNow] = useState(false);
  const [confirmarRenotificar, setConfirmarRenotificar] = useState(false);
  const [notificarManual, setNotificarManual] = useState(null);

  if (aviso && valores === null) {
    setValores(desdeAviso(aviso));
    setSpec(specFromAnnouncement(aviso.audience));
  }

  const { data: segmentos, isLoading: cargandoSegmentos } = useSegmentosDeAudiencia(
    pending ? sectionId : undefined,
    tipo,
  );
  const { data: preview, recalculando } = usePreviewDeAudiencia(sectionId, tipo, pending ? spec : SPEC_INICIAL);
  const emailEnabled = useAnnouncementEmailSetting();
  const { query: destinatarios, paginacion } = useRosterDeAviso(pending ? undefined : avisoId);
  const editarAviso = useEditarAviso(sectionId, tipo, avisoId);
  const scheduleDraft = useScheduleDraft(sectionId, tipo);

  const cambios = aviso && valores ? cambiosQueMerecenAviso(desdeAviso(aviso), valores) : [];
  const notificar = notificarManual ?? cambios.length > 0;
  const motivoDeCasilla =
    notificarManual !== null
      ? `Elegiste ${notificarManual ? 'avisar' : 'no avisar'} a mano.`
      : cambios.length > 0
        ? `Se tildó solo porque cambiaste ${unirCambios(cambios)}.`
        : 'Viene destildada: los cambios de texto o categoría no generan notificación.';

  const volverA = `/mis-comisiones/${sectionId}?tab=avisos${esCurso ? '&type=COURSE' : ''}`;

  if (isError) {
    return (
      <PageContainer title="Editar aviso">
        <LoadErrorState error={error} onRetry={refetch} resource="el aviso" backTo={volverA} backLabel="los avisos" />
      </PageContainer>
    );
  }

  if (!isLoading && avisos && !aviso) {
    return (
      <PageContainer title="Editar aviso">
        <Card className="p-4">
          <EmptyState
            icon={SearchX}
            title="No encontramos este aviso"
            description="Puede que haya sido eliminado o que el enlace sea incorrecto."
            action={
              <Button variant="outline" onClick={() => navigate(volverA)}>
                Volver a los avisos
              </Button>
            }
          />
        </Card>
      </PageContainer>
    );
  }

  if (isLoading || !aviso || !valores) {
    return (
      <PageContainer>
        <Skeleton className="h-10" />
        <Skeleton className="h-80" />
      </PageContainer>
    );
  }

  const sendsNow = pending && valores.cuando === 'ahora';
  const schedulesDraft = draft && valores.cuando === 'programar';

  function saveChanges() {
    const payload = aPayload({ valores, spec, esCurso });
    return editarAviso.mutateAsync({
      ...payload,
      scheduledFor: draft ? null : payload.scheduledFor,
      audience: pending ? payload.audience : null,
      ...(pending ? {} : { notify: notificar }),
    });
  }

  async function run(action) {
    setConfirmarRenotificar(false);
    try {
      await action();
    } catch (error) {
      toast.error(mensajeDeErrorDeAviso(error, 'No pudimos guardar los cambios. Probá de nuevo.'));
    }
  }

  function leaveWith(message) {
    toast.success(message);
    navigate(volverA);
  }

  const saveDraft = () =>
    run(async () => {
      await saveChanges();
      leaveWith('Borrador guardado');
    });

  const guardar = () =>
    run(async () => {
      await saveChanges();
      if (sendsNow) {
        setSendingNow(true);
        return;
      }
      if (schedulesDraft) {
        await scheduleDraft.mutateAsync({ announcementId: aviso.id, scheduledFor: valores.scheduledFor });
        leaveWith('Envío programado');
        return;
      }
      leaveWith(notificar && !pending ? 'Aviso actualizado: les llegó la notificación del cambio' : 'Cambios guardados');
    });

  function primaryLabel() {
    if (draft) return schedulesDraft ? 'Programar envío' : 'Publicar aviso';
    if (sendsNow) return 'Guardar y enviar ahora';
    return notificar && !pending ? 'Guardar y avisar' : 'Guardar cambios';
  }

  const incomplete = !valores.title.trim() || !valores.body.trim();

  return (
    <PageContainer
      title="Editar aviso"
      description={
        pending ? (
          <StatusPill tone={ESTADO_AVISO_LABEL[aviso.status].tone}>{ESTADO_AVISO_LABEL[aviso.status].label}</StatusPill>
        ) : (
          <StatusPill tone="success">Enviado el {formatearFechaHora(aviso.sentAt)}</StatusPill>
        )
      }
    >
      {pending && !esCurso ? (
        <SeccionDestinatarios
          segmentos={segmentos}
          cargandoSegmentos={cargandoSegmentos}
          spec={spec}
          onChange={setSpec}
          preview={preview}
          recalculando={recalculando}
          onVerDestinatarios={() => setRosterAbierto(true)}
        />
      ) : (
        <Card className="flex flex-col gap-3 p-5">
          <h2 className="font-heading text-size-15 font-semibold text-ink">Destinatarios</h2>
          <Input readOnly aria-label="Destinatarios" className="cursor-default" value={aviso.audienceLabel} />
          <span className="text-size-12 text-ink-faint">
            {esCurso
              ? 'Un curso suelto no tiene esquema de evaluación, así que el aviso le llega a todo el curso.'
              : 'Un aviso ya enviado no cambia de destinatarios: la lista quedó congelada en el momento del envío.'}
          </span>
          {!esCurso && (
            <Button type="button" variant="link" className="h-auto w-fit p-0" onClick={() => setRosterAbierto(true)}>
              Ver quiénes lo recibieron
            </Button>
          )}
        </Card>
      )}

      <SeccionMensaje
        valores={valores}
        onChange={setValores}
        mostrarHintPrivacidad={!esCurso && aviso.audienceLabel !== 'Toda la comisión'}
        alcanzados={pending ? preview?.count ?? 0 : destinatarios.data?.total ?? 0}
        programado={pending}
      >
        <div className="h-px bg-border" />
        <EnvioYCaducidad
          abierto={envioAbierto}
          onAbrir={() => setEnvioAbierto(true)}
          valores={valores}
          onChange={setValores}
          yaEnviadoEl={pending ? null : aviso.sentAt}
        />
        {!pending && (
          <div className="flex items-start gap-2">
            <Checkbox
              id="avisar-cambio"
              className="mt-0.5"
              aria-describedby="avisar-cambio-motivo"
              checked={notificar}
              onCheckedChange={(value) => setNotificarManual(value === true)}
            />
            <div className="flex flex-col gap-0.5">
              <Label htmlFor="avisar-cambio" className="font-normal">
                Avisar a los alumnos de este cambio
              </Label>
              <span id="avisar-cambio-motivo" className="text-size-12 text-ink-faint">
                {motivoDeCasilla}
              </span>
            </div>
          </div>
        )}
        <TiraDeConsecuencias
          alcanzados={pending ? preview?.count ?? 0 : destinatarios.data?.total ?? 0}
          total={preview?.totalInSection ?? destinatarios.data?.total ?? 0}
          sinCorregir={!!preview?.hasUngradedInstances}
          scheduledFor={valores.cuando === 'programar' ? valores.scheduledFor : null}
          reNotifica={!pending && notificar}
          sinNotificar={!pending && !notificar}
          urgent={!!valores.urgent}
          emailEnabled={emailEnabled}
        />
      </SeccionMensaje>

      <div className="flex flex-wrap items-center justify-end gap-2.5">
        <Button type="button" variant="outline" className="mr-auto" onClick={() => navigate(volverA)}>
          Cancelar
        </Button>
        {draft && (
          <Button type="button" variant="outline" disabled={incomplete} onClick={saveDraft}>
            Guardar borrador
          </Button>
        )}
        <Button
          type="button"
          variant="primary"
          loading={editarAviso.isPending || scheduleDraft.isPending}
          disabled={incomplete || (schedulesDraft && !valores.scheduledFor)}
          onClick={pending || !notificar ? guardar : () => setConfirmarRenotificar(true)}
        >
          {primaryLabel()}
        </Button>
      </div>

      <Dialog open={confirmarRenotificar} onOpenChange={setConfirmarRenotificar}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Volver a notificar</DialogTitle>
            <DialogDescription>
              Al guardar se volverá a notificar a todos los destinatarios ({destinatarios.data?.total ?? '—'} alumnos).
            </DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <Button type="button" variant="outline" onClick={() => setConfirmarRenotificar(false)}>
              Seguir editando
            </Button>
            <Button type="button" variant="primary" onClick={guardar}>
              Guardar y avisar
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      <RosterSegmento
        abierto={rosterAbierto}
        titulo={pending ? preview?.label ?? aviso.audienceLabel : aviso.audienceLabel}
        descripcion={
          pending
            ? `Hoy serían ${preview?.count ?? 0} alumnos; el grupo se calcula al enviarse.`
            : `Les llegó a ${destinatarios.data?.total ?? '—'} alumnos.`
        }
        destinatarios={pending ? preview?.students : destinatarios.data?.items}
        paginacion={pending ? undefined : paginacion}
        segmentKey={pending ? spec.key : null}
        isLoading={!pending && destinatarios.isLoading}
        isError={!pending && destinatarios.isError}
        onClose={() => setRosterAbierto(false)}
      />
      {sendingNow && (
        <SendNowDialog
          announcement={{ ...aviso, expiresAt: aPayload({ valores, spec, esCurso }).expiresAt }}
          sectionId={sectionId}
          type={tipo}
          onClose={() => setSendingNow(false)}
          onSent={() => navigate(volverA)}
          onChangeExpiry={() => {
            setSendingNow(false);
            setEnvioAbierto(true);
          }}
        />
      )}
    </PageContainer>
  );
}
