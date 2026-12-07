import { Button } from '@/components/ui/button';
import { useMemo, useState } from 'react';
import { AlertTriangle, ArrowLeft, CheckCircle2, ChevronRight } from 'lucide-react';
import { GlassCard } from '@/components/GlassCard';
import { Skeleton } from '@/components/Skeleton';
import { EmptyState } from '@/components/EmptyState';
import { OfflineAwareButton } from '@/components/offline/OfflineAwareButton';
import { Notice } from '@/components/Notice';
import { useMateriasDelPlan } from '@/hooks/useMateriasDelPlan';
import {
  useMisInscripciones,
  useSeccionesDeMateria,
  useInscribirmeAMateria,
  useEstadoMatricula,
} from '@/features/enrollment/hooks/useStudentEnrollment';
import { useLocation, useNavigate } from 'react-router-dom';
import { paymentOriginState } from '@/hooks/usePaymentReturn';
import { useQueryClient } from '@tanstack/react-query';
import { useMyModules } from '@/hooks/useMyModules';
import { AvisoMatricula } from './AvisoMatricula';
import { obligacionPendiente, CODIGO_MATRICULA_IMPAGA } from '../lib/matricula';
import { ESTADOS_EN_CURSO } from '@/lib/notas';
import { horarioMockDeComision, seSuperponen } from '../lib/horarioMock';

// Inscripción a materias (Épica 2 Fase 2) — flujo de 3 pasos EN LA MISMA
// PANTALLA (pedido explícito del usuario, para poder anotarse a varias
// materias seguidas sin ir y volver): elegir materia → elegir comisión →
// confirmar. Al confirmar, vuelve al paso 1 con la lista de disponibles ya
// actualizada (la materia recién inscripta deja de aparecer ahí).
//
// Horarios: MOCK (ver lib/horarioMock.js) — el campo real de horario todavía
// no tiene día/hora estructurados en el backend, así que la validación de
// superposición usa un horario de ejemplo determinístico por comisión, no el
// dato real. Sirve para demostrar la UX; cuando el backend tenga horario
// estructurado, solo cambia horarioMock.js.
export function InscripcionMaterias({ carreraId, onCerrar }) {
  const [materiaSeleccionada, setMateriaSeleccionada] = useState(null);
  const [comisionSeleccionada, setComisionSeleccionada] = useState(null);
  const [confirmacion, setConfirmacion] = useState(null);
  const [matriculaRechazada, setMatriculaRechazada] = useState(false);
  const navigate = useNavigate();
  const { pathname, search } = useLocation();
  const queryClient = useQueryClient();
  const modules = useMyModules();
  const { data: obligaciones } = useEstadoMatricula(carreraId);
  const pendiente = obligacionPendiente(obligaciones);

  const { filas, cargando: cargandoMaterias } = useMateriasDelPlan(carreraId);
  const disponibles = filas.filter((f) => f.estado === 'disponible' || f.estado === 'desaprobada');

  const { data: inscripciones } = useMisInscripciones();
  // Horarios ya comprometidos por el alumno (cualquier carrera, no solo esta —
  // un choque de horario es un choque real independientemente de en qué
  // carrera esté cada comisión) — mismo mock determinístico por sectionId.
  const horariosComprometidos = useMemo(
    () =>
      (inscripciones ?? [])
        .filter((i) => ESTADOS_EN_CURSO.has(i.status))
        .map((i) => ({ sectionName: i.sectionName, subjectName: i.subjectName, ...horarioMockDeComision(i.sectionId) })),
    [inscripciones],
  );

  const { data: comisiones, isLoading: cargandoComisiones } = useSeccionesDeMateria(materiaSeleccionada?.subjectId);
  const inscribirme = useInscribirmeAMateria();

  function elegirMateria(fila) {
    setMateriaSeleccionada(fila);
    setComisionSeleccionada(null);
    setConfirmacion(null);
  }

  function volverAMaterias() {
    setMateriaSeleccionada(null);
    setComisionSeleccionada(null);
  }

  async function confirmar() {
    try {
      await inscribirme.mutateAsync({ programEnrollmentId: carreraId, sectionId: comisionSeleccionada.id });
    } catch (error) {
      if (error?.code === CODIGO_MATRICULA_IMPAGA) {
        setMatriculaRechazada(true);
        queryClient.invalidateQueries({ queryKey: ['me', 'program-enrollments', carreraId, 'enrollment-fee-status'] });
      }
      return;
    }
    setConfirmacion({ subjectName: materiaSeleccionada.subjectName, sectionName: comisionSeleccionada.name });
    setMateriaSeleccionada(null);
    setComisionSeleccionada(null);
  }

  return (
    <div className="flex flex-col gap-5">
      <div className="flex items-center justify-between">
        <Button variant="subtle" size="inline" type="button" onClick={onCerrar} className="flex items-center gap-1.5 text-size-13 font-semibold text-ink-soft">
          <ArrowLeft className="h-4 w-4" /> Volver a mis materias
        </Button>
      </div>

      {confirmacion && (
        <GlassCard className="flex items-center gap-3 bg-success-bg p-4">
          <CheckCircle2 className="h-5 w-5 shrink-0 text-success" />
          <div className="text-size-13-5 font-semibold text-ink">
            Te inscribiste a {confirmacion.subjectName} — {confirmacion.sectionName}. Podés elegir otra materia para seguir anotándote.
          </div>
        </GlassCard>
      )}

      {/* Paso 1: elegir materia */}
      {!materiaSeleccionada && (
        <GlassCard className="flex flex-col gap-3 p-5">
          <div className="font-heading text-size-15 font-semibold text-ink">Elegí una materia</div>
          {cargandoMaterias ? (
            <div className="flex flex-col gap-2">
              <Skeleton className="h-12" />
              <Skeleton className="h-12" />
            </div>
          ) : disponibles.length === 0 ? (
            <EmptyState title="No tenés materias disponibles" description="Ya estás inscripto o aprobaste todo lo que podías cursar ahora." />
          ) : (
            <div className="flex flex-col gap-1">
              {disponibles.map((fila) => (
                <Button
                  key={fila.key}
                  type="button"
                  variant="row-card"
                  size="row"
                  onClick={() => elegirMateria(fila)}
                  className="min-h-11 hover:border-primary"
                >
                  <div>
                    <div className="text-size-13-5 font-semibold text-ink">{fila.subjectName}</div>
                    <div className="text-size-12 text-ink-faint">{fila.curricularYear ? `${fila.curricularYear}° año` : ''}</div>
                  </div>
                  <ChevronRight className="h-4 w-4 text-ink-faint" />
                </Button>
              ))}
            </div>
          )}
        </GlassCard>
      )}

      {/* Paso 2: elegir comisión, paso 3: confirmar (misma card, la comisión elegida se marca) */}
      {materiaSeleccionada && (
        <GlassCard className="flex flex-col gap-4 p-5">
          <div className="flex items-center justify-between">
            <div>
              <div className="font-heading text-size-15 font-semibold text-ink">{materiaSeleccionada.subjectName}</div>
              <div className="text-size-12 text-ink-faint">Elegí una comisión</div>
            </div>
            <Button variant="link" size="inline" type="button" onClick={volverAMaterias} className="text-size-12 font-bold">
              Cambiar materia
            </Button>
          </div>

          {cargandoComisiones ? (
            <div className="flex flex-col gap-2">
              <Skeleton className="h-14" />
              <Skeleton className="h-14" />
            </div>
          ) : !comisiones || comisiones.length === 0 ? (
            <EmptyState title="No hay comisiones abiertas" description="Todavía no se armó ninguna comisión para esta materia." />
          ) : (
            <div className="flex flex-col gap-2">
              {comisiones.map((comision) => {
                const horario = horarioMockDeComision(comision.id);
                const conflicto = horariosComprometidos.find((h) => seSuperponen(h, horario));
                const seleccionada = comisionSeleccionada?.id === comision.id;
                return (
                  <Button
                    key={comision.id}
                    type="button"
                    variant="row-card"
                    size="row"
                    disabled={!!conflicto}
                    onClick={() => setComisionSeleccionada(comision)}
                    className={`min-h-11 flex-col items-stretch justify-center gap-1 ${
                      conflicto
                        ? 'cursor-not-allowed bg-neutral-bg opacity-60'
                        : seleccionada
                          ? 'border-primary bg-accent-soft hover:bg-accent-soft'
                          : 'hover:border-primary'
                    }`}
                  >
                    <div className="flex items-center justify-between">
                      <span className="text-size-13-5 font-semibold text-ink">{comision.name}</span>
                      <span className="text-size-12 font-semibold text-ink-faint">{horario.label}</span>
                    </div>
                    {conflicto && (
                      <div className="flex items-center gap-1.5 text-size-12 font-semibold text-danger">
                        <AlertTriangle className="h-3.5 w-3.5" />
                        Se pisa con {conflicto.subjectName} ({conflicto.sectionName}, {conflicto.label})
                      </div>
                    )}
                  </Button>
                );
              })}
            </div>
          )}

          {(pendiente || matriculaRechazada) && (
            <AvisoMatricula obligacion={pendiente} onPagar={modules.billingEnabled ? (invoiceId) => navigate(`/alumno/pagos/${invoiceId}/seleccion`, { state: paymentOriginState(`${pathname}${search}`, 'Volver a la inscripción a materias') }) : undefined} />
          )}

          {inscribirme.isError && !matriculaRechazada && (
            <Notice tone="danger" role="alert">
              No pudimos completar la inscripción. Probá de nuevo.
            </Notice>
          )}

          <OfflineAwareButton variant="primary" disabled={!comisionSeleccionada || inscribirme.isPending} onClick={confirmar} className="self-start">
            {inscribirme.isPending ? 'Confirmando…' : 'Confirmar inscripción'}
          </OfflineAwareButton>
        </GlassCard>
      )}
    </div>
  );
}
