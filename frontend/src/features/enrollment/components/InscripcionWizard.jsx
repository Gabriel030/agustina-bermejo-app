import { newIdempotencyKey } from '@/api/idempotencyKey';
import { useReducer, useRef, useState } from 'react';
import { useForm, Controller } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { useNavigate } from 'react-router-dom';
import { CircleCheck, Clock } from 'lucide-react';
import { Card } from '@/components/Card';
import { PageContainer } from '@/components/PageContainer';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { DocumentField } from '@/components/DocumentField';
import { validateDocument } from '@/lib/documentType';
import { Dialog, DialogContent, DialogHeader, DialogFooter } from '@/components/ui/dialog';
import { Stepper } from '@/components/Stepper';
import { EmailVerificationNotice } from '@/features/enrollment/components/EmailVerificationNotice';
import { useAuth } from '@/context/AuthContext';
import { useMyModules } from '@/hooks/useMyModules';
import {
  useSolicitarCarrera,
  useInscribirmeCurso,
  useCourseAdmissionPreview,
  useActualizarPerfilPropio,
} from '@/features/enrollment/hooks/useCatalogo';
import { BankAccountDetails } from './BankAccountDetails';
import { CourseEditionSelect } from './CourseEditionSelect';
import { BankTransferReceiptFields } from '@/components/billing/BankTransferReceiptFields';
import { useReceiptFields } from '@/components/billing/useReceiptFields';
import { Notice } from '@/components/Notice';
import { StatusPill } from '@/components/StatusPill';
import { buildCourseEnrollmentBody, receiptFormErrors, receiptSubmissionFailure, todayIsoDate } from '@/lib/bankTransferReceipt';
import { formatDate } from '@/lib/billing';
import { formatMoney, moneyValue, cn } from '@/lib/utils';
import { CourseEntryAmounts } from './CourseEntryAmounts';

// Tipos de documento requeridos para carrera (Épica 7 Fase 3, UX del wizard) —
// los cursos no piden documentación (ver TabMisSolicitudes.jsx). El input de
// archivo lleva `capture="environment"` para que en la app empaquetada
// (Capacitor) se pueda sacar la foto directo desde la cámara, no solo elegir
// de galería — pedido explícito del usuario.
const DOCUMENTOS_CARRERA = [
  { tipo: 'DNI_FRENTE', label: 'DNI — frente' },
  { tipo: 'DNI_DORSO', label: 'DNI — dorso' },
  { tipo: 'ANALITICO_SECUNDARIO', label: 'Analítico del secundario' },
];

const CAMPOS_DATOS = {
  email: 'el email',
  dni: 'el documento',
  street: 'la calle',
  number: 'el número',
  city: 'la ciudad',
};

const TOO_LONG = 'Máximo 255 caracteres';

const monthName = new Intl.DateTimeFormat('es-AR', { month: 'long', timeZone: 'UTC' });
const monthList = new Intl.ListFormat('es-AR', { type: 'conjunction' });

function listMonths(periods) {
  return monthList.format(periods.map((period) => monthName.format(new Date(`${period}-01T00:00:00Z`))));
}

const datosSchema = z
  .object({
    email: z.string().trim().min(1, 'Ingresá tu email').email('El email no es válido').max(255, TOO_LONG),
    documentType: z.enum(['DNI', 'PASSPORT', 'OTHER']),
    dni: z.string(),
    street: z.string().trim().min(1, 'Ingresá la calle').max(255, TOO_LONG),
    number: z.string().trim().min(1, 'Ingresá el número').max(255, TOO_LONG),
    floor: z.string().max(255, TOO_LONG),
    city: z.string().trim().min(1, 'Ingresá la ciudad').max(255, TOO_LONG),
    state: z.string().max(255, TOO_LONG),
    postalCode: z.string().max(255, TOO_LONG),
    country: z.string().max(255, TOO_LONG),
  })
  .superRefine((valores, ctx) => {
    const mensaje = validateDocument(valores.documentType, valores.dni);
    if (mensaje) ctx.addIssue({ code: 'custom', path: ['dni'], message: mensaje });
  });

function ErrorDeCampo({ error }) {
  if (!error) return null;
  return (
    <p role="alert" className="mt-1 text-size-12 font-medium text-danger">
      {error.message}
    </p>
  );
}

function MotivoDeshabilitado({ id, faltantes, visible }) {
  if (!visible || faltantes.length === 0) return null;
  return (
    <p id={id} aria-live="polite" className="text-right text-size-12 text-ink-faint">
      Para continuar falta: {faltantes.join(', ')}.
    </p>
  );
}

const MENSAJES_ERROR_INSCRIPCION = {
  PROGRAM_NOT_AVAILABLE: 'Esta carrera ya no está disponible para inscripción.',
  COURSE_NOT_AVAILABLE: 'Este curso ya no está disponible para inscripción.',
  ALREADY_HAS_PENDING_APPLICATION: 'Ya tenés una solicitud pendiente para esto.',
  PENDING_COURSE_ENROLLMENT_APPLICATION: 'Ya tenés una solicitud pendiente para esto.',
  ALREADY_ENROLLED_IN_COURSE: 'Ya tenés una inscripción activa en este curso.',
  ALREADY_ENROLLED_IN_PROGRAM: 'Ya tenés una inscripción activa en esta carrera.',
  COHORT_ADMISSION_WINDOW_CLOSED: 'La inscripción a esta cohorte está cerrada.',
  ADMISSION_WINDOW_CLOSED: 'La inscripción a este curso está cerrada. Consultá en Secretaría cuándo se abre.',
  STUDENT_NOT_CONFIRMED: 'Tu cuenta todavía no está habilitada para inscribirte. Consultá en Secretaría.',
  DNI_REQUIRED: 'Cargá tu documento para poder enviar la solicitud.',
  DNI_ALREADY_EXISTS: 'Ese documento ya está registrado en otra cuenta. Revisalo en tus datos personales.',
  INVALID_DOCUMENT_NUMBER: 'El número de documento no tiene un formato válido para el tipo elegido.',
  OUTSTANDING_DEBT_BLOCKS_REENROLLMENT: 'Tenés deuda pendiente. Regularizala antes de inscribirte; si está en un pedido del ADMIN, esperá su decisión.',
  OVERDUE_DEBT_BLOCKS_NEW_ENROLLMENT: 'Tenés una deuda vencida. Regularizala antes de inscribirte a algo nuevo.',
  SUBJECT_ENROLLMENT_BLOCKED_BY_DEBT: 'No podés anotarte: tenés documentos vencidos por encima de lo permitido. Regularizalos en Pagos o pedí la habilitación a la Dirección.',
  PENDING_DEBT: 'Tenés deuda pendiente. Regularizala antes de inscribirte.',
  ADMISSION_FEE_AWAITING_PAYMENT: 'Tu solicitud ya fue aprobada y tiene una matrícula de ingreso por pagar. Revisá Mis facturas.',
  CHARGE_REJECTED: 'El cobro fue rechazado. Revisá los datos del pago o probá con otro medio.',
  AMBIGUOUS_COURSE_EDITION: 'Este curso tiene más de una comisión con inscripción abierta. Volvé a «Tus datos» y elegí una.',
  COURSE_EDITION_NOT_AVAILABLE: 'Esa comisión ya no está disponible. Volvé a «Tus datos» y elegí otra.',
  AMBIGUOUS_SECTION: 'Este curso tiene más de una comisión por módulo y todavía no podés elegir una desde acá. Consultá en Secretaría.',
  ENROLLMENT_FEE_NOT_PAID: 'Primero tenés que pagar la matrícula para poder inscribirte.',
  ENROLLMENT_WINDOW_CLOSED: 'El período de inscripción está cerrado.',
  PROGRAM_ENROLLMENT_REQUIRED: 'Primero tenés que estar inscripto en la carrera.',
  REQUIRED_APPLICATION_DOCUMENTS_MISSING: 'Faltan documentos. Adjuntá el frente y el dorso del DNI y el analítico del secundario.',
  UNSUPPORTED_FILE_TYPE: 'Alguno de los archivos no es un PDF, JPG o PNG válido. Revisá los tres documentos y probá de nuevo.',
  MAX_UPLOAD_SIZE_EXCEEDED: 'Los archivos juntos son demasiado pesados (máximo 10 MB en total). Achicá las imágenes y probá de nuevo.',
  APPLICATION_DOCUMENT_TOO_LARGE: 'Alguno de los archivos es demasiado grande (máximo 3 MB cada uno). Achicá la imagen y probá de nuevo.',
  STUDENT_NOT_ACTIVE: 'Tu cuenta no está activa. Consultá en Secretaría.',
};

function pasosDe(tipo) {
  return tipo === 'carrera'
    ? [
        { key: 'cohorte', label: 'Cohorte' },
        { key: 'documentacion', label: 'Tus datos y documentos' },
      ]
    : [
        { key: 'documentacion', label: 'Tus datos' },
        { key: 'pago', label: 'Pago' },
      ];
}

function datosIniciales(usuario) {
  const datos = usuario ?? {};
  return {
    email: datos.email ?? '',
    documentType: datos.documentType ?? 'DNI',
    dni: datos.dni ?? '',
    street: datos.street ?? '',
    number: datos.number ?? '',
    floor: datos.floor ?? '',
    city: datos.city ?? '',
    state: datos.state ?? '',
    postalCode: datos.postalCode ?? '',
    country: datos.country ?? '',
  };
}

function estadoInicial({ tipo }) {
  return {
    paso: pasosDe(tipo)[0].key,
    cohortId: null,
    editionId: null,
    documentos: {},
    visitados: [pasosDe(tipo)[0].key],
    enviando: false,
    error: null,
    emailUnverified: false,
    exito: false,
    estadoInscripcion: null,
  };
}

function marcarVisitado(state, paso) {
  return state.visitados.includes(paso) ? state.visitados : [...state.visitados, paso];
}

// El estado vive en un único useReducer para todo el wizard (no un useState
// por paso) — es lo que permite "ir para atrás y para adelante" sin perder lo
// ya cargado (pedido explícito): cambiar `paso` nunca toca los demás campos.
function reducer(state, action) {
  switch (action.type) {
    case 'ELEGIR_COHORTE':
      return { ...state, cohortId: action.cohortId, paso: 'documentacion', visitados: marcarVisitado(state, 'documentacion') };
    case 'ELEGIR_COMISION':
      return { ...state, editionId: action.editionId, error: null };
    case 'SET_DOCUMENTO':
      return { ...state, documentos: { ...state.documentos, [action.tipo]: action.file } };
    case 'IR_A_PASO':
      return { ...state, paso: action.paso, error: null, emailUnverified: false, visitados: marcarVisitado(state, action.paso) };
    case 'ENVIANDO':
      return { ...state, enviando: true, error: null, emailUnverified: false };
    case 'ERROR':
      return { ...state, enviando: false, error: action.message };
    case 'EMAIL_UNVERIFIED':
      return { ...state, enviando: false, emailUnverified: true };
    case 'EXITO':
      return { ...state, enviando: false, exito: true, estadoInscripcion: action.estadoInscripcion ?? null };
    default:
      return state;
  }
}

// tipo: 'carrera' | 'curso'. target: { id, name }. cohorts/pricing según tipo.
export function InscripcionWizard({ tipo, target, cohorts, pricing, volverA, cursoLleno = false, editions = [], onEditionUnavailable }) {
  const navigate = useNavigate();
  const { usuario, refrescarPerfil } = useAuth();
  const { billingEnabled } = useMyModules();
  const [state, dispatch] = useReducer(reducer, { tipo }, estadoInicial);
  const [tocado, setTocado] = useState(false);
  const {
    register,
    control,
    trigger,
    watch,
    getValues,
    formState: { errors, isDirty },
  } = useForm({ resolver: zodResolver(datosSchema), mode: 'onTouched', defaultValues: datosIniciales(usuario) });
  const datos = watch();
  const [modalConfirmarAbierto, setModalConfirmarAbierto] = useState(false);
  const [erroresDeComprobante, setErroresDeComprobante] = useState({});
  const claveIdempotencia = useRef(null);
  const eligeComision = editions.length > 1;
  const comisionElegida = eligeComision ? editions.find((edition) => edition.id === state.editionId) : null;
  const sinLugar = eligeComision ? comisionElegida?.full === true : cursoLleno;
  const pasos = pasosDe(tipo);
  const admissionPreview = useCourseAdmissionPreview(target.id, comisionElegida?.id, {
    enabled: tipo === 'curso' && billingEnabled && (!eligeComision || !!comisionElegida),
  });
  const chargedMonths = admissionPreview.data?.installmentPeriods?.length ?? 0;
  const lateEntryTotal = chargedMonths > 1 ? admissionPreview.data.amount : null;
  const cuotaDelCurso = tipo === 'curso' ? (lateEntryTotal ?? pricing?.cuotaMensual) : null;
  const titularInicial = usuario ? `${usuario.nombre ?? ''} ${usuario.apellido ?? ''}`.trim() : '';
  const comprobante = useReceiptFields({
    initialAmount: moneyValue(cuotaDelCurso),
    defaultHolderName: titularInicial,
    onEdit: () => {
      claveIdempotencia.current = null;
      setErroresDeComprobante({});
    },
  });
  const suggestedTotal = moneyValue(cuotaDelCurso);
  const [lastSuggestedTotal, setLastSuggestedTotal] = useState(suggestedTotal);
  if (suggestedTotal !== lastSuggestedTotal) {
    setLastSuggestedTotal(suggestedTotal);
    comprobante.suggestAmount(suggestedTotal);
  }
  const hoy = todayIsoDate();

  const solicitarCarrera = useSolicitarCarrera();
  const inscribirmeCurso = useInscribirmeCurso();
  const actualizarPerfil = useActualizarPerfilPropio();

  const cohorteElegida = cohorts?.find((c) => c.id === state.cohortId);
  const montoAPagar =
    tipo === 'carrera'
      ? cohorteElegida?.ordenEnAnio === 2
        ? pricing?.matriculaCohorte2
        : pricing?.matriculaCohorte1
      : cuotaDelCurso;

  function camposDatosFaltantes() {
    const resultado = datosSchema.safeParse(datos);
    if (resultado.success) return [];
    const campos = new Set(resultado.error.issues.map((issue) => issue.path[0]));
    return Object.keys(CAMPOS_DATOS).filter((campo) => campos.has(campo)).map((campo) => CAMPOS_DATOS[campo]);
  }

  function documentosFaltantes() {
    if (tipo === 'curso') return [];
    return DOCUMENTOS_CARRERA.filter((doc) => !state.documentos[doc.tipo]).map((doc) => doc.label);
  }

  function faltantesDeDocumentacion() {
    const comisionFaltante = eligeComision && !comisionElegida ? ['la comisión'] : [];
    return [...comisionFaltante, ...camposDatosFaltantes(), ...documentosFaltantes()];
  }

  function erroresLocalesDeComprobante() {
    return receiptFormErrors({
      file: comprobante.file,
      operationNumber: comprobante.operationNumber,
      originAccount: comprobante.originAccount,
      holderName: comprobante.holderName,
      amount: comprobante.amount,
      firstInvoiceOutstanding: moneyValue(cuotaDelCurso),
    });
  }

  function faltantesDeComprobante() {
    const errores = erroresLocalesDeComprobante();
    const etiquetas = {
      file: 'el comprobante de pago',
      operationNumber: 'el número de operación',
      originAccount: 'el CBU o alias de origen',
      holderName: 'el titular de la cuenta',
      amount: 'un monto que cubra la cuota',
    };
    const faltantes = Object.keys(etiquetas).filter((campo) => errores[campo]).map((campo) => etiquetas[campo]);
    if (comprobante.fileError && !errores.file) faltantes.push('un comprobante válido');
    if (!cuotaDelCurso?.currency) faltantes.push('el precio del curso (lo carga la Administración o la Dirección: consultá en Secretaría)');
    return faltantes;
  }

  function faltantesDeSolicitud() {
    const faltantes = faltantesDeDocumentacion();
    if (tipo === 'curso') faltantes.push(...faltantesDeComprobante());
    return faltantes;
  }

  async function enviarSolicitud() {
    setModalConfirmarAbierto(false);
    claveIdempotencia.current ??= newIdempotencyKey();
    dispatch({ type: 'ENVIANDO' });
    try {
      const valores = getValues();
      const iniciales = datosIniciales(usuario);
      const datosCambiaron = Object.keys(iniciales).some((campo) => valores[campo] !== iniciales[campo]);
      if (datosCambiaron) {
        await actualizarPerfil.mutateAsync({
          email: valores.email.trim(),
          documentType: valores.documentType,
          dni: valores.dni.trim(),
          street: valores.street,
          number: valores.number,
          floor: valores.floor || null,
          city: valores.city,
          state: valores.state || null,
          postalCode: valores.postalCode || null,
          country: valores.country || null,
        });
        await refrescarPerfil();
      }

      const resultado =
        tipo === 'carrera'
          ? await solicitarCarrera.mutateAsync({ programId: target.id, cohortId: state.cohortId, documentos: state.documentos })
          : await inscribirmeCurso.mutateAsync({
              body: buildCourseEnrollmentBody({
                courseId: target.id,
                academicOfferingCycleId: comisionElegida?.id,
                file: comprobante.file,
                amount: comprobante.amount,
                currency: cuotaDelCurso.currency,
                operationNumber: comprobante.operationNumber,
                originAccount: comprobante.originAccount,
                holderName: comprobante.holderName,
                bankName: comprobante.bankName,
                transferDate: hoy,
              }),
              idempotencyKey: claveIdempotencia.current,
            });

      dispatch({ type: 'EXITO', estadoInscripcion: tipo === 'curso' ? resultado?.courseEnrollmentStatus : null });
    } catch (err) {
      if (err.code === 'EMAIL_NOT_VERIFIED') {
        dispatch({ type: 'EMAIL_UNVERIFIED' });
        return;
      }
      const fallo = tipo === 'curso' && !MENSAJES_ERROR_INSCRIPCION[err.code] ? receiptSubmissionFailure(err) : null;
      if (fallo) setErroresDeComprobante(fallo.fieldErrors);
      if (err.code === 'AMBIGUOUS_COURSE_EDITION' || err.code === 'COURSE_EDITION_NOT_AVAILABLE') {
        claveIdempotencia.current = null;
        onEditionUnavailable?.();
      }
      dispatch({
        type: 'ERROR',
        message:
          MENSAJES_ERROR_INSCRIPCION[err.code] ??
          (fallo?.duplicate
            ? 'Ya tenemos registrada esa transferencia. Si ya la enviaste, no hace falta repetirla: revisá Mis solicitudes.'
            : fallo?.message) ??
          (fallo && Object.keys(fallo.fieldErrors).length > 0 ? 'Revisá los datos del comprobante.' : null) ??
          'No pudimos completar la inscripción. Probá de nuevo.',
      });
    }
  }

  if (state.exito) {
    return (
      <PageContainer className="mx-auto items-center justify-center py-16 text-center">
        <div className="flex h-16 w-16 items-center justify-center rounded-full bg-success-bg text-success">
          <CircleCheck size={36} />
        </div>
        <div className="font-heading text-size-20 font-bold text-ink">Solicitud enviada</div>
        <div className="max-w-[420px] text-size-13-5 text-ink-soft">
          {tipo === 'carrera'
            ? `Tu solicitud para ${target.name} quedó en revisión${billingEnabled ? ` y no se te cobró nada. Si la aprueban, te vamos a emitir la factura de la matrícula de ingreso${formatMoney(montoAPagar) ? ` (${formatMoney(montoAPagar)})` : ''} y vas a tener un plazo para pagarla: recién con ese pago queda confirmada tu inscripción.` : '.'} Te avisamos cuando haya novedades.`
            : state.estadoInscripcion === 'WAITLISTED'
              ? 'Tu comprobante queda en revisión. El curso no tiene cupos disponibles, así que quedaste en lista de espera: te avisamos si se libera un lugar.'
              : sinLugar
                ? 'Tu comprobante queda en revisión. Como el curso estaba completo, si te falta lugar vas a quedar en lista de espera. Te avisamos cuando haya novedades.'
                : 'Tu comprobante queda en revisión. Cuando lo aprueben, vas a quedar inscripto en el curso.'}
        </div>
        <Button onClick={() => navigate('/catalogo?tab=mis-solicitudes')} variant="primary" className="mt-2 px-6">
          Ir a mis solicitudes
        </Button>
      </PageContainer>
    );
  }

  return (
    <PageContainer>
      <Button
        variant="subtle"
        size="inline"
        type="button"
        onClick={() => navigate(volverA)}
        className="flex w-fit items-center gap-1.5 text-size-13 font-semibold text-ink-soft"
        >
        ← {target.name}
      </Button>

      <div>
        <div className="font-heading text-size-20 font-bold tracking-tight text-ink">Inscribirme</div>
        <div className="mt-1 text-size-14 text-ink-faint">{target.name}</div>
      </div>

      <Stepper
        pasos={pasos}
        pasoActual={state.paso}
        pasosVisitados={state.visitados}
        onStepClick={(paso) => dispatch({ type: 'IR_A_PASO', paso })}
      />

      {state.paso === 'cohorte' && (
        <Card className="flex flex-col gap-3 p-5">
          <div className="text-size-13 text-ink-soft">Elegí la cohorte a la que te querés inscribir.</div>
          {tipo === 'carrera' && billingEnabled && (
            <div className="text-size-12 text-ink-faint">
              No se te cobra nada al enviar la solicitud. Si la aprueban, vas a recibir la factura de la matrícula y vas a tener un plazo para pagarla.
            </div>
          )}
          {cohorts?.length === 0 && (
            <Notice tone="warning">
              Todavía no hay cohortes abiertas para esta carrera.
            </Notice>
          )}
          {cohorts?.map((cohort) => (
            <Button
              key={cohort.id}
              type="button"
              variant="row-card"
              size="row"
              onClick={() => dispatch({ type: 'ELEGIR_COHORTE', cohortId: cohort.id })}
              className={cn(
                'min-h-11 flex-col items-stretch justify-center gap-0',
                cohort.id === state.cohortId && 'border-primary bg-accent-soft hover:bg-accent-soft',
              )}
            >
              <span className="text-size-13-5 font-bold text-ink">{cohort.label ?? `Cohorte ${cohort.ordenEnAnio}`}</span>
              <span className="text-size-12 text-ink-faint">Inicio de cursada: {cohort.cursadaStart}</span>
              {billingEnabled && (
                <span className="mt-1 text-size-12 font-semibold text-ink">
                  Matrícula: {formatMoney(cohort.ordenEnAnio === 2 ? pricing?.matriculaCohorte2 : pricing?.matriculaCohorte1) || 'A definir'}
                </span>
              )}
            </Button>
          ))}
        </Card>
      )}

      {state.paso === 'documentacion' && (
        <Card className="flex flex-col gap-5 p-5">
          {eligeComision && (
            <CourseEditionSelect
              editions={editions}
              value={comisionElegida?.id}
              onChange={(editionId) => {
                setTocado(true);
                claveIdempotencia.current = null;
                dispatch({ type: 'ELEGIR_COMISION', editionId });
              }}
            />
          )}

          <div>
            <div className="font-heading text-size-15 font-semibold text-ink">Datos personales</div>
            <div className="mt-1 text-size-12 text-ink-faint">Confirmá o completá los datos que no pediste en el registro.</div>
          </div>

          <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-2">
            <div>
              <div className="mb-1.5 text-size-12 font-semibold text-ink-soft">Nombre</div>
              <Input value={usuario?.nombre ?? ''} disabled />
            </div>
            <div>
              <div className="mb-1.5 text-size-12 font-semibold text-ink-soft">Apellido</div>
              <Input value={usuario?.apellido ?? ''} disabled />
            </div>
          </div>

          <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-2">
            <div>
              <div className="mb-1.5 text-size-12 font-semibold text-ink-soft">Email</div>
              <Input type="email" placeholder="tu@email.com" aria-invalid={!!errors.email} {...register('email')} />
              <ErrorDeCampo error={errors.email} />
            </div>
            <div>
              <div className="mb-1.5 text-size-12 font-semibold text-ink-soft">Documento</div>
              <Controller
                control={control}
                name="documentType"
                render={({ field: tipo }) => (
                  <Controller
                    control={control}
                    name="dni"
                    render={({ field: numero }) => (
                      <DocumentField
                        type={tipo.value}
                        number={numero.value}
                        onTypeChange={(v) => { tipo.onChange(v); trigger('dni'); }}
                        onNumberChange={numero.onChange}
                        onBlur={numero.onBlur}
                        error={errors.dni?.message}
                      />
                    )}
                  />
                )}
              />
            </div>
          </div>

          <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-[2fr_1fr_1fr]">
            <div>
              <div className="mb-1.5 text-size-12 font-semibold text-ink-soft">Calle</div>
              <Input aria-invalid={!!errors.street} {...register('street')} />
              <ErrorDeCampo error={errors.street} />
            </div>
            <div>
              <div className="mb-1.5 text-size-12 font-semibold text-ink-soft">Número</div>
              <Input aria-invalid={!!errors.number} {...register('number')} />
              <ErrorDeCampo error={errors.number} />
            </div>
            <div>
              <div className="mb-1.5 text-size-12 font-semibold text-ink-soft">Piso/Depto</div>
              <Input maxLength={255} {...register('floor')} />
            </div>
          </div>

          <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-3">
            <div>
              <div className="mb-1.5 text-size-12 font-semibold text-ink-soft">Ciudad</div>
              <Input aria-invalid={!!errors.city} {...register('city')} />
              <ErrorDeCampo error={errors.city} />
            </div>
            <div>
              <div className="mb-1.5 text-size-12 font-semibold text-ink-soft">Provincia</div>
              <Input maxLength={255} {...register('state')} />
            </div>
            <div>
              <div className="mb-1.5 text-size-12 font-semibold text-ink-soft">Código postal</div>
              <Input maxLength={255} {...register('postalCode')} />
            </div>
          </div>

          {tipo === 'carrera' && (
            <div className="flex flex-col gap-3">
              <div>
                <div className="font-heading text-size-15 font-semibold text-ink">Documentación</div>
                <div className="mt-1 text-size-12 text-ink-faint">Subí una foto o escaneo de cada documento.</div>
              </div>
              <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
                {DOCUMENTOS_CARRERA.map((doc) => {
                  const archivo = state.documentos[doc.tipo];
                  return (
                    <label
                      key={doc.tipo}
                      className={cn(
                        'flex cursor-pointer flex-col items-center justify-center gap-1.5 rounded-card border border-dashed px-3 py-5 text-center transition-colors hover:bg-muted',
                        archivo ? 'border-success bg-success-bg' : 'border-border',
                      )}
                    >
                      <span className="text-size-12-5 font-semibold text-ink">{doc.label}</span>
                      {archivo ? (
                        <span className="flex items-center gap-1 text-size-12 font-semibold text-success">
                          <CircleCheck className="h-3.5 w-3.5" /> Cargado correctamente
                        </span>
                      ) : (
                        <span className="text-size-12 text-ink-faint">Tocá para subir o sacar una foto</span>
                      )}
                      <input
                        type="file"
                        accept="image/*,.pdf"
                        capture="environment"
                        className="hidden"
                        onChange={(e) => { setTocado(true); dispatch({ type: 'SET_DOCUMENTO', tipo: doc.tipo, file: e.target.files?.[0] }); }}
                      />
                    </label>
                  );
                })}
              </div>
            </div>
          )}

          {tipo === 'carrera' && state.emailUnverified && <EmailVerificationNotice />}

          {tipo === 'carrera' && state.error && (
            <Notice tone="danger" role="alert">{state.error}</Notice>
          )}

          <MotivoDeshabilitado id="motivo-documentacion" faltantes={faltantesDeDocumentacion()} visible={tocado || isDirty} />
          <div className="flex justify-between">
            {tipo === 'carrera' ? (
              <Button variant="outline" onClick={() => dispatch({ type: 'IR_A_PASO', paso: 'cohorte' })} className="rounded-card">
                ← Volver
              </Button>
            ) : (
              <span />
            )}
            {tipo === 'carrera' ? (
              <Button
                onClick={() => setModalConfirmarAbierto(true)}
                disabled={faltantesDeDocumentacion().length > 0}
                aria-describedby="motivo-documentacion"
                loading={state.enviando}
                variant="primary"
                className="px-6"
              >
                Confirmar solicitud
              </Button>
            ) : (
              <Button
                onClick={() => dispatch({ type: 'IR_A_PASO', paso: 'pago' })}
                disabled={faltantesDeDocumentacion().length > 0}
                aria-describedby="motivo-documentacion"
                variant="primary"
                className="px-6"
              >
                Continuar →
              </Button>
            )}
          </div>
                  </Card>
      )}

      {state.paso === 'pago' && (
        <Card className="flex flex-col gap-4 p-5">
          {billingEnabled && tipo === 'curso' && chargedMonths > 1 && !sinLugar && (
            <Notice tone="warning" title="El curso ya empezó.">
              Para entrar hoy pagás {listMonths(admissionPreview.data.installmentPeriods)} juntos: {formatMoney(lateEntryTotal)}.
            </Notice>
          )}
          {billingEnabled && tipo === 'curso' && chargedMonths > 1 && !sinLugar && <CourseEntryAmounts preview={admissionPreview.data} />}
          {billingEnabled && (
            <div className="rounded-card bg-muted px-4 py-3">
              <div className="text-size-12 text-ink-faint">Monto a pagar</div>
              <div className="font-heading text-size-20 font-bold text-ink">{formatMoney(montoAPagar) || 'A definir'}</div>
              <div className="mt-1 text-size-12 text-ink-faint">{tipo === 'carrera' ? 'Matrícula' : chargedMonths > 1 ? `${chargedMonths} cuotas: los meses ya cursados y el mes en curso` : 'Primera cuota'}</div>
            </div>
          )}
          {tipo === 'curso' && sinLugar && (
            <Notice tone="warning">
              {eligeComision ? 'Esta comisión' : 'Este curso'} no tiene cupos disponibles. Si enviás el comprobante, quedás en lista de espera.
            </Notice>
          )}

          <div>
            <div className="mb-2 text-size-12 font-semibold text-ink-soft">Elegí el método de pago</div>
            {/* Único método disponible por ahora — se muestra como selector (no
                como texto fijo) para que agregar otro método el día de mañana no
                implique rediseñar este paso. */}
            <div className="flex items-center gap-3 rounded-card border border-primary bg-accent-soft px-4 py-3">
              <div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-primary text-size-14 text-on-accent">
                ✓
              </div>
              <div>
                <div className="text-size-13-5 font-bold text-ink">Transferencia bancaria</div>
                <div className="text-size-12 text-ink-faint">Transferí y subí el comprobante de pago.</div>
              </div>
            </div>
          </div>

          <BankAccountDetails />

          {state.emailUnverified && <EmailVerificationNotice />}
          {state.error && <Notice tone="danger" role="alert">{state.error}</Notice>}

          <div className="flex flex-wrap items-center justify-between gap-2">
            <h2 className="font-heading text-size-14 font-bold text-ink">Datos del comprobante</h2>
            <StatusPill tone="neutral" icon={Clock}>
              Transferencia de hoy, {formatDate(hoy)}
            </StatusPill>
          </div>
          <BankTransferReceiptFields
            fields={comprobante}
            errors={{ ...erroresDeComprobante, ...(comprobante.fileError ? { file: comprobante.fileError } : {}) }}
          />
          <p className="text-size-12 text-ink-faint">Si transferiste otro día, avisale a Secretaría.</p>

          <MotivoDeshabilitado id="motivo-solicitud" faltantes={faltantesDeSolicitud()} visible={tocado || isDirty} />
          <div className="flex justify-between gap-3">
            <Button variant="outline" onClick={() => dispatch({ type: 'IR_A_PASO', paso: 'documentacion' })} className="rounded-card">
              ← Volver
            </Button>
            <Button
              onClick={enviarSolicitud}
              disabled={faltantesDeSolicitud().length > 0}
              aria-describedby="motivo-solicitud"
              loading={state.enviando}
              variant="primary"
            >
              Enviar comprobante
            </Button>
          </div>
        </Card>
      )}

      <Dialog open={modalConfirmarAbierto} onOpenChange={setModalConfirmarAbierto}>
        <DialogContent className="max-w-sm rounded-card border border-border bg-surface p-6 text-ink">
          <DialogHeader>
            <div className="font-heading text-size-16 font-bold text-ink">Confirmar solicitud</div>
          </DialogHeader>
          <div className="text-size-13 text-ink-soft">
            Vas a enviar tu solicitud para <strong className="text-ink">{target.name}</strong>.
            {billingEnabled && ` No pagás nada ahora: si la aprueban, recibís la factura de la matrícula (${formatMoney(montoAPagar) || 'monto a definir'}) para pagarla.`}
          </div>
          <DialogFooter>
            <Button variant="outline" onClick={() => setModalConfirmarAbierto(false)} className="rounded-card">
              Cancelar
            </Button>
            <Button onClick={enviarSolicitud} variant="primary">
              Sí, confirmar
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </PageContainer>
  );
}
