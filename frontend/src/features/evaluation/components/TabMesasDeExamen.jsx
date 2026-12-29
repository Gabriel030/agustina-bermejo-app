import { useState } from 'react';
import { Link } from 'react-router-dom';
import { Card } from '@/components/Card';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { ChevronDown, ChevronRight, MapPin } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';
import { Skeleton } from '@/components/Skeleton';
import { LoadErrorState } from '@/components/LoadErrorState';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { Tabs, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { useMisInscripciones } from '@/features/enrollment';
import {
  useMesasDisponibles,
  useMisInscripcionesAMesas,
  useInscribirmeAMesa,
  useMyExamFees,
  useDarmeDeBajaDeMesa,
  useExamBoardRegistrationEligibility,
} from '@/features/evaluation/hooks/useStudentExams';
import { formatMoney } from '@/lib/billing';
import { TIPOLOGIA_LABEL } from '@/lib/notas';
import { examRightBlockReason, isExamRightCharged } from '../lib/examRight';
import { ExamRightNotice } from './ExamRightNotice';
import { INELIGIBILITY_REASON_TEXT } from '../lib/finalExamEligibility';
import { DEBT_REASON_LABEL, registrationBlockKind } from '../lib/registrationBlock';
import { RegistrationDebtNotice } from './RegistrationDebtNotice';
import { DebtBlockExceptionPanel } from '@/components/DebtBlockExceptionPanel';

const SUB_TABS = [
  { id: 'para-rendir', label: 'Para rendir' },
  { id: 'mis-inscripciones', label: 'Mis inscripciones' },
];

function formatearFecha(iso) {
  if (!iso) return '—';
  return new Date(iso).toLocaleString('es-AR', { day: 'numeric', month: 'long', year: 'numeric', hour: '2-digit', minute: '2-digit' });
}

// Lista de llamados disponibles para UNA materia Regular — el fetch de mesas es lazy (solo
// cuando se expande esa materia, mismo criterio que SeccionAsistencia). `misInscripciones`
// (ya cargadas por el padre) son las que ese alumno tiene para ESTA materia puntual — pedido
// explícito del usuario: la fila tiene que mostrar directo si ya está inscripto (sin ir a otra
// pestaña) y bloquear los demás llamados hasta que se dé de baja del que tiene activo.
const REGISTRATION_ERROR_MESSAGES = {
  STUDENT_FREE_BY_ABSENCES: 'Superaste el máximo de inasistencias: justificalas para poder inscribirte al final.',
  FINAL_EXAM_REGISTRATION_BLOCKED_BY_DEBT: 'No pudimos inscribirte: tenés deuda pendiente. Regularizala desde Pagos.',
  OVERDUE_DEBT_BLOCKS_EXAM_FEE: 'Tenés deuda vencida: regularizala desde Pagos para pagar el derecho de examen.',
  NO_EFFECTIVE_PRICE: 'El derecho de examen todavía no tiene precio. Consultá en Administración.',
};

const WITHDRAWAL_WARNING = 'Si todavía no pagaste el derecho de examen, se anula. Si ya lo pagaste, no se anula.';

function WithdrawDialog({ registration, pending, onClose, onConfirm }) {
  return (
    <ConfirmActionDialog
      open={!!registration}
      onOpenChange={(open) => !open && onClose()}
      title="¿Darte de baja de la mesa?"
      description={WITHDRAWAL_WARNING}
      confirmLabel="Darme de baja"
      pending={pending}
      buttonClassName="min-h-11"
      onConfirm={() => onConfirm(registration?.id)}
    />
  );
}

function RegistrationAction({ mesaId, boardFull, programSectionEnrollmentId, blockedByOther, ineligibilityText, registrationError, isPending, onRegister }) {
  const { data: eligibility } = useExamBoardRegistrationEligibility({ examBoardId: mesaId, programSectionEnrollmentId });
  const blockKind = registrationBlockKind(eligibility);
  const reasonId = `registration-reason-${mesaId}`;
  const reason = (blockKind ? DEBT_REASON_LABEL[blockKind] : ineligibilityText) ?? examRightBlockReason(eligibility?.examRight);
  return (
    <div className="flex flex-col items-end gap-1">
      <Button
        variant="primary"
        onClick={() => onRegister(eligibility?.examRight)}
        disabled={isPending || blockedByOther || boardFull || !!reason}
        aria-describedby={reason ? reasonId : undefined}
        className="min-h-11 md:min-h-8"
      >
        {blockedByOther ? 'Ya estás inscripto a otro llamado' : isPending ? 'Inscribiendo…' : 'Inscribirme a este llamado'}
      </Button>
      {reason && (
        <span id={reasonId} className={`max-w-xs text-right text-size-12 font-medium ${blockKind === 'PAYMENT_UNDER_REVIEW' ? 'text-warning' : 'text-danger'}`}>
          {reason}
        </span>
      )}
      {registrationError && <span className="text-size-12 font-medium text-danger">{registrationError}</span>}
    </div>
  );
}

export function LlamadosDisponibles({ subjectId, programSectionEnrollmentId, misInscripciones, eligibility }) {
  const { data: mesas, isLoading, isError, error, refetch } = useMesasDisponibles(subjectId);
  const inscribirme = useInscribirmeAMesa();
  const darmeDeBaja = useDarmeDeBajaDeMesa();
  const [registrationError, setRegistrationError] = useState(null);
  const [toConfirm, setToConfirm] = useState(null);
  const [toWithdraw, setToWithdraw] = useState(null);
  const ineligibilityText = eligibility?.eligible === false ? INELIGIBILITY_REASON_TEXT[eligibility.reason] : null;
  const noticeEligibility = useExamBoardRegistrationEligibility({ examBoardId: mesas?.[0]?.id, programSectionEnrollmentId });
  const noticeBlockKind = registrationBlockKind(noticeEligibility.data);

  if (isLoading) {
    return (
      <div className="flex flex-col gap-2 border-t border-border p-4">
        <Skeleton className="h-12" />
      </div>
    );
  }

  if (isError) {
    return (
      <div className="border-t border-border p-4">
        <LoadErrorState error={error} onRetry={refetch} resource="los llamados" bare />
      </div>
    );
  }

  if (!mesas || mesas.length === 0) {
    return (
      <div className="border-t border-border p-4">
        <EmptyState title="No hay llamados abiertos todavía" description="Cuando Preceptoría abra una mesa para esta materia, la vas a ver acá." />
      </div>
    );
  }

  // Inscripción activa (inscripto, todavía sin nota) a CUALQUIERA de los llamados de esta
  // materia — solo puede haber una a la vez (backend lo garantiza), bloquea a las demás.
  const activa = misInscripciones.find((mia) => mia.status === 'REGISTERED' && mia.score == null);

  function pedirInscripcion(mesaId, examRight) {
    if (isExamRightCharged(examRight)) setToConfirm({ mesaId, amount: examRight.amount });
    else inscribirseA(mesaId);
  }

  function pedirBaja(registration) {
    if (registration.examFee) setToWithdraw(registration);
    else darmeDeBaja.mutate(registration.id);
  }

  async function inscribirseA(mesaId) {
    setToConfirm(null);
    setRegistrationError(null);
    try {
      await inscribirme.mutateAsync({ examBoardId: mesaId, programSectionEnrollmentId });
    } catch (err) {
      setRegistrationError({
        examBoardId: mesaId,
        message: REGISTRATION_ERROR_MESSAGES[err.code] ?? 'No pudimos inscribirte, probá de nuevo.',
      });
    }
  }

  return (
    <div className="flex flex-col gap-2 border-t border-border p-4">
      <RegistrationDebtNotice eligibility={noticeEligibility.data} isError={noticeEligibility.isError} onRetry={noticeEligibility.refetch} />
      <ExamRightNotice examRight={noticeEligibility.data?.examRight} />
      <DebtBlockExceptionPanel
        context="FINAL_EXAM"
        termId={mesas[0].termId}
        blockedByDebt={noticeBlockKind === 'DEBT'}
        usage="inscribirte a este llamado"
        hasRegistrationNotice
        allowRequest={noticeBlockKind !== 'PAYMENT_UNDER_REVIEW'}
      />
      {mesas.map((mesa) => {
        const miInscripcion = activa?.examBoard.id === mesa.id ? activa : null;
        const bloqueadaPorOtra = !!activa && !miInscripcion;
        const sinCupo = mesa.capacity != null && mesa.registeredCount >= mesa.capacity;
        return (
          <div
            key={mesa.id}
            className={`flex flex-col gap-2 rounded-card border border-border px-4 py-3 sm:flex-row sm:items-center sm:justify-between ${
              bloqueadaPorOtra ? 'bg-(--disabled-bg)' : ''
            }`}
          >
            <div>
              <div className="flex items-center gap-2 text-size-13-5 font-semibold text-ink">
                {formatearFecha(mesa.examDate)}
                {sinCupo && !miInscripcion && <StatusPill tone="warning">Sin cupo</StatusPill>}
              </div>
              {mesa.classroom && (
                <div className="flex items-center gap-1 text-size-12 text-ink-faint">
                  <MapPin className="h-3 w-3" /> {mesa.classroom}
                </div>
              )}
            </div>
            {miInscripcion ? (
              <div className="flex items-center gap-2">
                <StatusPill tone="accent">Inscripto</StatusPill>
                <Button
                  variant="outline"
                  className="min-h-11 md:min-h-8 text-danger"
                  onClick={() => pedirBaja(miInscripcion)}
                  disabled={darmeDeBaja.isPending}
                >
                  {darmeDeBaja.isPending ? 'Dando de baja…' : 'Darme de baja'}
                </Button>
              </div>
            ) : (
              <RegistrationAction
                mesaId={mesa.id}
                boardFull={sinCupo}
                programSectionEnrollmentId={programSectionEnrollmentId}
                blockedByOther={bloqueadaPorOtra}
                ineligibilityText={ineligibilityText}
                registrationError={registrationError?.examBoardId === mesa.id ? registrationError.message : null}
                isPending={inscribirme.isPending}
                onRegister={(examRight) => pedirInscripcion(mesa.id, examRight)}
              />
            )}
          </div>
        );
      })}
      <ConfirmActionDialog
        open={!!toConfirm}
        onOpenChange={(open) => !open && setToConfirm(null)}
        title="¿Inscribirte a este llamado?"
        description={`Se emite el derecho de examen por ${formatMoney(toConfirm?.amount)} y lo vas a ver en Mis pagos. Quedás inscripto aunque todavía no lo hayas pagado.`}
        confirmLabel="Inscribirme"
        confirmVariant="primary"
        buttonClassName="min-h-11"
        onConfirm={() => inscribirseA(toConfirm?.mesaId)}
      />
      <WithdrawDialog
        registration={toWithdraw}
        pending={darmeDeBaja.isPending}
        onClose={() => setToWithdraw(null)}
        onConfirm={(id) => { setToWithdraw(null); darmeDeBaja.mutate(id); }}
      />
    </div>
  );
}

// Pestaña "Mesas de examen" (Épica 2 Fase 2) — dos sub-pestañas:
// - "Para rendir": materias donde el alumno está Regular (pendiente de final), cada una
//   desplegable para ver los llamados abiertos e inscribirse — mismo patrón de acordeón lazy
//   que Asistencia. Muestra año/cuatrimestre de la materia (pedido explícito del usuario) para
//   que quede claro de qué instancia del plan se trata.
// - "Mis inscripciones": historial completo de mesas a las que se inscribió (todas las
//   materias), con la nota si ya rindió — vista de repaso, no reemplaza el estado inline de
//   "Para rendir". La fecha/llamado en que rindió queda registrada automáticamente porque el
//   GradeItem del final siempre se carga contra un examBoardId puntual (ver
//   GradeItemService/ExamBoardRegistrationService en el backend) — no hace falta un campo
//   nuevo para trackearlo, ya viene de la mesa concreta que devuelve el endpoint.
// Antes esta pestaña era un placeholder ("fase posterior del roadmap") — al construirla se
// encontró que el backend no tenía forma de listar mesas disponibles ni las inscripciones
// propias del alumno; ambos endpoints se agregaron para esto (GET /me/exam-boards?subjectId=,
// GET /me/exam-board-registrations).
export function TabMesasDeExamen({ carreraId }) {
  const {
    data: inscripciones,
    isLoading: cargandoInscripciones,
    isError: inscripcionesFallaron,
    refetch: recargarInscripciones,
  } = useMisInscripciones();
  const {
    data: misInscripcionesAMesas,
    isLoading: cargandoMesas,
    isError: mesasFallaron,
    refetch: recargarMesas,
  } = useMisInscripcionesAMesas();
  const { data: examFees } = useMyExamFees();
  const misMesas = misInscripcionesAMesas?.map((mia) => ({ ...mia, examFee: examFees?.find((fee) => fee.registrationId === mia.id)?.amount }));
  const darmeDeBaja = useDarmeDeBajaDeMesa();
  const [subTab, setSubTab] = useState('para-rendir');
  const [toWithdraw, setToWithdraw] = useState(null);
  const [expandidoId, setExpandidoId] = useState(null);

  const regulares = (inscripciones ?? []).filter((i) => (!carreraId || i.programEnrollmentId === carreraId) && i.status === 'REGULAR');

  function recargarTodo() {
    if (inscripcionesFallaron) recargarInscripciones();
    if (mesasFallaron) recargarMesas();
  }

  function toggleFila(id) {
    setExpandidoId((actual) => (actual === id ? null : id));
  }

  return (
    <div className="flex flex-col gap-4">
      <Tabs value={subTab} onValueChange={setSubTab}>
        <TabsList variant="line">
          {SUB_TABS.map(({ id, label }) => (
            <TabsTrigger key={id} value={id}>{label}</TabsTrigger>
          ))}
        </TabsList>
      </Tabs>

      {subTab === 'para-rendir' ? (
        cargandoInscripciones || cargandoMesas ? (
          <div className="flex flex-col gap-2">
            <Skeleton className="h-16" />
          </div>
        ) : inscripcionesFallaron || mesasFallaron ? (
          <LoadErrorState onRetry={recargarTodo} resource="tus mesas de examen" bare />
        ) : regulares.length === 0 ? (
          <Card className="p-8">
            <EmptyState
              title="No tenés materias pendientes de final"
              description="Cuando termines de cursar una materia y quedes con la cursada regular, la vas a ver acá para inscribirte a un llamado."
            />
          </Card>
        ) : (
          <div className="flex flex-col gap-2">
            {regulares.map((inscripcion) => {
              const abierto = expandidoId === inscripcion.id;
              const misInscripcionesDeEstaMateria = (misMesas ?? []).filter((mia) => mia.examBoard.subjectId === inscripcion.subjectId);
              return (
                <div key={inscripcion.id}>
                  <Button
                    variant="row-card"
                    size="row"
                    type="button"
                    onClick={() => toggleFila(inscripcion.id)}
                    className="gap-3 justify-start"
                    >
                    {abierto ? <ChevronDown className="h-4 w-4 shrink-0 text-ink-faint" /> : <ChevronRight className="h-4 w-4 shrink-0 text-ink-faint" />}
                    <span className="text-size-13 font-semibold text-ink-faint">{inscripcion.subjectCode ?? '—'}</span>
                    <span className="flex-1 text-size-13-5 font-semibold text-ink">{inscripcion.subjectName}</span>
                    {inscripcion.curricularYear != null && (
                      <span className="hidden text-size-12 text-ink-faint sm:inline">
                        {inscripcion.curricularYear}° año{inscripcion.curricularTerm && ` · ${TIPOLOGIA_LABEL[inscripcion.curricularTerm]}`}
                      </span>
                    )}
                    {inscripcion.finalExamEligibility?.reason === 'FREE_BY_ABSENCES' ? (
                      <StatusPill tone="danger">Libre por inasistencias</StatusPill>
                    ) : (
                      <StatusPill tone="warning">Cursada regular · falta final</StatusPill>
                    )}
                  </Button>
                  {abierto && (
                    <LlamadosDisponibles
                      subjectId={inscripcion.subjectId}
                      programSectionEnrollmentId={inscripcion.id}
                      misInscripciones={misInscripcionesDeEstaMateria}
                      eligibility={inscripcion.finalExamEligibility}
                    />
                  )}
                </div>
              );
            })}
          </div>
        )
      ) : cargandoMesas ? (
        <div className="flex flex-col gap-2">
          <Skeleton className="h-16" />
        </div>
      ) : mesasFallaron ? (
        <LoadErrorState onRetry={recargarMesas} resource="tus inscripciones a mesas" bare />
      ) : !misMesas || misMesas.length === 0 ? (
        <Card className="p-8">
          <EmptyState title="Todavía no te inscribiste a ninguna mesa" description="Cuando te inscribas a un llamado, lo vas a ver acá." />
        </Card>
      ) : (
        <div className="flex flex-col gap-2">
          {misMesas.map((mia) => (
            <Card key={mia.id} className="flex flex-col gap-2 px-4 py-3 sm:flex-row sm:items-center sm:justify-between">
              <div>
                <div className="text-size-13-5 font-semibold text-ink">{mia.examBoard.subjectName}</div>
                <div className="text-size-12 text-ink-faint">
                  {formatearFecha(mia.examBoard.examDate)}
                  {mia.examBoard.classroom && ` · ${mia.examBoard.classroom}`}
                </div>
                {mia.examBoard.status === 'CANCELED' && mia.examBoard.cancelReason && (
                  <div className="text-size-12 text-danger">Motivo: {mia.examBoard.cancelReason}</div>
                )}
                {mia.examFee && (
                  <div className="text-size-12 text-ink-soft">
                    Derecho emitido: {formatMoney(mia.examFee)} · <Link className="font-semibold underline" to="/alumno/pagos">Ir a Pagos</Link>
                  </div>
                )}
              </div>
              <div className="flex items-center gap-3">
                {mia.score != null && <span className="font-heading text-size-16 font-bold text-ink">{mia.score}</span>}
                {/* El status de la inscripción a mesa nunca pasa a GRADED en el backend — "ya
                    rindió" se deriva de si hay nota, no del status. */}
                <StatusPill tone={mia.examBoard.status === 'CANCELED' ? 'danger' : mia.status === 'WITHDRAWN' ? 'neutral' : mia.status === 'ABSENT' ? 'danger' : mia.score != null ? 'success' : 'accent'}>
                  {mia.examBoard.status === 'CANCELED' ? 'Mesa cancelada' : mia.status === 'WITHDRAWN' ? 'De baja' : mia.status === 'ABSENT' ? 'Ausente' : mia.score != null ? 'Rendido' : 'Inscripto'}
                </StatusPill>
                {mia.status === 'REGISTERED' && mia.score == null && mia.examBoard.status !== 'CANCELED' && (
                  <Button variant="outline" className="min-h-11 md:min-h-8 text-danger" onClick={() => (mia.examFee ? setToWithdraw(mia) : darmeDeBaja.mutate(mia.id))} disabled={darmeDeBaja.isPending}>
                    Darme de baja
                  </Button>
                )}
              </div>
            </Card>
          ))}
        </div>
      )}
      <WithdrawDialog
        registration={toWithdraw}
        pending={darmeDeBaja.isPending}
        onClose={() => setToWithdraw(null)}
        onConfirm={(id) => { setToWithdraw(null); darmeDeBaja.mutate(id); }}
      />
    </div>
  );
}
