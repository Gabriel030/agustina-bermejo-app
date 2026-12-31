import { Lock } from 'lucide-react';
import { useMemo, useState } from 'react';
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { toast } from '@/components/ui/toast-store';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { PageContainer } from '@/components/PageContainer';
import { Stepper } from '@/components/Stepper';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { SeccionDestinatarios } from '../components/SeccionDestinatarios';
import { SeccionMensaje } from '../components/SeccionMensaje';
import { EnvioYCaducidad } from '../components/EnvioYCaducidad';
import { TiraDeConsecuencias } from '../components/TiraDeConsecuencias';
import { RosterSegmento } from '../components/RosterSegmento';
import { useSegmentosDeAudiencia } from '../hooks/useSegmentosDeAudiencia';
import { usePreviewDeAudiencia } from '../hooks/usePreviewDeAudiencia';
import { useAnnouncementEmailSetting } from '@/features/institution';
import { useCrearAviso } from '../hooks/useCrearAviso';
import { aPayload, mensajeDeErrorDeAviso, SPEC_INICIAL, VALORES_INICIALES } from '../lib/formularioDeAviso';

const PASOS = [
  { key: 'destinatarios', label: 'Destinatarios' },
  { key: 'mensaje', label: 'Mensaje' },
];

export function AvisoWizard() {
  const { cycleId, sectionId } = useParams();
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const tipo = searchParams.get('type') === 'COURSE' ? 'COURSE' : 'PROGRAM';
  const esCurso = tipo === 'COURSE';

  const [paso, setPaso] = useState(esCurso ? 'mensaje' : 'destinatarios');
  const [pasosVisitados, setPasosVisitados] = useState(['destinatarios']);
  const [spec, setSpec] = useState(SPEC_INICIAL);
  const [valores, setValores] = useState(VALORES_INICIALES);
  const [envioAbierto, setEnvioAbierto] = useState(false);
  const [rosterAbierto, setRosterAbierto] = useState(false);
  const [confirmarSalida, setConfirmarSalida] = useState(false);

  const { data: segmentos, isLoading: cargandoSegmentos, isError: sinAcceso } = useSegmentosDeAudiencia(sectionId, tipo);
  const { data: preview, recalculando } = usePreviewDeAudiencia(sectionId, tipo, spec);
  const emailEnabled = useAnnouncementEmailSetting();
  const crearAviso = useCrearAviso(sectionId, tipo);

  const volverA = cycleId
    ? `/oferta-academica/ciclos/${cycleId}/comisiones/${sectionId}/avisos`
    : `/mis-comisiones/${sectionId}?tab=avisos${esCurso ? '&type=COURSE' : ''}`;
  const alcanzados = preview?.count ?? 0;
  const programado = valores.cuando === 'programar';
  const sucio = useMemo(
    () => valores.title.trim() !== '' || valores.body.trim() !== '' || spec.key !== SPEC_INICIAL.key,
    [valores.title, valores.body, spec.key],
  );
  const puedePublicar =
    valores.title.trim() !== '' &&
    valores.body.trim() !== '' &&
    (esCurso || alcanzados > 0) &&
    (!programado || !!valores.scheduledFor);

  function salir() {
    if (sucio) {
      setConfirmarSalida(true);
      return;
    }
    navigate(volverA);
  }

  function irAMensaje() {
    setPasosVisitados((previos) => [...new Set([...previos, 'destinatarios', 'mensaje'])]);
    setPaso('mensaje');
  }

  async function publicar() {
    try {
      await crearAviso.mutateAsync(aPayload({ valores, spec, esCurso }));
      toast.success(programado ? 'Aviso programado' : 'Aviso publicado');
      navigate(volverA);
    } catch (error) {
      toast.error(mensajeDeErrorDeAviso(error, 'No pudimos publicar el aviso. Probá de nuevo.'));
    }
  }

  if (sinAcceso) {
    return (
      <PageContainer title="Nuevo aviso">
        <Card className="p-4">
          <EmptyState
            icon={Lock}
            title="No podés publicar avisos en esta comisión"
            description={cycleId ? 'Solo podés escribirles a los alumnos de las comisiones que tenés asignadas.' : 'Solo los docentes asignados a la comisión pueden escribirles a sus alumnos.'}
            action={
              <Button variant="outline" asChild>
                <Link to={cycleId ? volverA : '/mis-comisiones'}>{cycleId ? 'Volver a Avisos' : 'Volver a Mis comisiones'}</Link>
              </Button>
            }
          />
        </Card>
      </PageContainer>
    );
  }

  return (
    <PageContainer title="Nuevo aviso">
      {!esCurso && (
        <Card className="p-5">
          <Stepper
            pasos={PASOS}
            pasoActual={paso}
            pasosVisitados={pasosVisitados}
            onStepClick={(key) => setPaso(key)}
          />
        </Card>
      )}

      {paso === 'destinatarios' ? (
        <>
          <SeccionDestinatarios
            segmentos={segmentos}
            cargandoSegmentos={cargandoSegmentos}
            spec={spec}
            onChange={setSpec}
            preview={preview}
            recalculando={recalculando}
            onVerDestinatarios={() => setRosterAbierto(true)}
          />
          <div className="flex flex-wrap items-center justify-end gap-2.5">
            <Button type="button" variant="outline" className="mr-auto" onClick={salir}>
              Cancelar
            </Button>
            <Button type="button" variant="primary" disabled={alcanzados === 0} onClick={irAMensaje}>
              Siguiente
            </Button>
          </div>
        </>
      ) : (
        <>
          {esCurso ? (
            <div className="flex flex-wrap items-center gap-2.5 rounded-control border border-primary/20 bg-accent-soft/55 px-4 py-2.5 text-size-12-5">
              <span className="text-size-12 font-bold uppercase tracking-[0.05em] text-ink-faint">Para</span>
              <span className="font-bold text-ink">Todo el curso</span>
            </div>
          ) : (
            <div className="flex flex-wrap items-center gap-2.5 rounded-control border border-primary/20 bg-accent-soft/55 px-4 py-2.5 text-size-12-5">
              <span className="text-size-12 font-bold uppercase tracking-[0.05em] text-ink-faint">Para</span>
              <span className="font-bold text-ink">{preview?.label ?? 'Toda la comisión'}</span>
              <StatusPill tone="accent">{alcanzados === 1 ? '1 alumno' : `${alcanzados} alumnos`}</StatusPill>
              <Button type="button" variant="link" className="h-auto p-0" onClick={() => setRosterAbierto(true)}>
                Ver quiénes son
              </Button>
              <span className="text-ink-faint">·</span>
              <Button type="button" variant="link" className="h-auto p-0" onClick={() => setPaso('destinatarios')}>
                Cambiar grupo
              </Button>
            </div>
          )}

          <SeccionMensaje
            valores={valores}
            onChange={setValores}
            mostrarHintPrivacidad={!esCurso && spec.key !== 'ALL'}
            alcanzados={alcanzados}
            programado={programado}
          >
            <div className="h-px bg-border" />
            <EnvioYCaducidad
              abierto={envioAbierto}
              onAbrir={() => setEnvioAbierto(true)}
              valores={valores}
              onChange={setValores}
            />
            <TiraDeConsecuencias
              alcanzados={esCurso ? preview?.totalInSection ?? 0 : alcanzados}
              total={preview?.totalInSection ?? 0}
              sinCorregir={!!preview?.hasUngradedInstances}
              scheduledFor={programado ? valores.scheduledFor : null}
              urgent={!!valores.urgent}
              emailEnabled={emailEnabled}
            />
          </SeccionMensaje>

          <div className="flex flex-wrap items-center justify-end gap-2.5">
            {!esCurso && (
              <Button type="button" variant="outline" className="mr-auto" onClick={() => setPaso('destinatarios')}>
                Atrás
              </Button>
            )}
            <Button type="button" variant="outline" className={esCurso ? 'mr-auto' : ''} onClick={salir}>
              Cancelar
            </Button>
            <Button
              type="button"
              variant="primary"
              disabled={!puedePublicar}
              loading={crearAviso.isPending}
              onClick={publicar}
            >
              {programado ? 'Programar envío' : 'Publicar aviso'}
            </Button>
          </div>
        </>
      )}

      <RosterSegmento
        abierto={rosterAbierto}
        titulo={preview?.label ?? 'Destinatarios'}
        descripcion={`${alcanzados} de los ${preview?.totalInSection ?? 0} alumnos de la comisión.`}
        destinatarios={preview?.students}
        segmentKey={spec.key}
        onClose={() => setRosterAbierto(false)}
      />

      <Dialog open={confirmarSalida} onOpenChange={(abierto) => !abierto && setConfirmarSalida(false)}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Salir sin publicar</DialogTitle>
            <DialogDescription>Escribiste un aviso que todavía no mandaste. Si salís, se pierde.</DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <Button variant="outline" autoFocus onClick={() => setConfirmarSalida(false)}>
              Seguir escribiendo
            </Button>
            <Button variant="destructive" onClick={() => navigate(volverA)}>
              Salir y descartar
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </PageContainer>
  );
}
