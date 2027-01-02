import { Notice } from '@/components/Notice';
import { useId, useReducer, useState } from 'react';
import { useLocation, useNavigate, useSearchParams, Link } from 'react-router-dom';
import { Plus, CheckCircle2 } from 'lucide-react';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { ChoiceChip } from '@/components/ChoiceChip';
import { Stepper } from '@/components/Stepper';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Skeleton } from '@/components/Skeleton';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { useProgramas, useCursos, useProgramaPlanDeEstudio, useCursoTemario } from '@/hooks/useCatalogo';
import { useTerminos } from '@/features/academic-structure/hooks/useTerminos';
import { useInstructores } from '@/features/academic-structure/hooks/useInstructores';
import { useClassrooms } from '@/features/academic-structure/hooks/useClassrooms';
import {
  useCycle,
  useCicloSecciones,
  useCreateCiclo,
  useAddSeccion,
  useAsignarInstructorSeccion,
  useSubmitCiclo,
} from '@/features/academic-structure/hooks/useCiclos';
import { AttendanceRegimeField } from '@/features/academic-structure/components/AttendanceRegimeField';
import {
  EMPTY_ATTENDANCE_REGIME,
  attendanceRegimeToPercent,
  isAttendanceRegimeValid,
} from '@/features/academic-structure/attendanceRegime';
import { CourseEditionFields } from '@/features/academic-structure/components/CourseEditionFields';
import { CourseOpeningForm } from '@/features/academic-structure/components/CourseOpeningForm';
import { DuplicatedCourseOpeningForm } from '@/features/academic-structure/components/DuplicatedCourseOpeningForm';
import {
  EMPTY_COURSE_EDITION,
  courseEditionBody,
  validateCourseEdition,
} from '@/features/academic-structure/lib/courseOpening';
import { PreceptorMultiSelect } from '@/components/PreceptorMultiSelect';
import { useReplaceSectionPreceptors } from '@/features/academic-structure/hooks/useReplaceSectionPreceptors';
import { sameIds } from '@/features/academic-structure/lib/sectionPreceptors';
import { courseSheetPath } from '@/features/academic-structure/lib/courseSheetPath';
import { useActiveRole } from '@/hooks/useActiveRole';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { RejectionReasonNotice } from '@/features/academic-structure/components/RejectionReasonNotice';
import { NativeSelect } from '@/components/ui/native-select';

const PASOS = [
  { key: 'periodo', label: 'Período' },
  { key: 'comisiones', label: 'Comisiones' },
  { key: 'resumen', label: 'Resumen' },
];

const DIAS = [
  { id: 'MONDAY', label: 'Lun' },
  { id: 'TUESDAY', label: 'Mar' },
  { id: 'WEDNESDAY', label: 'Mié' },
  { id: 'THURSDAY', label: 'Jue' },
  { id: 'FRIDAY', label: 'Vie' },
  { id: 'SATURDAY', label: 'Sáb' },
];

const DAY_NAMES = {
  MONDAY: 'Lunes',
  TUESDAY: 'Martes',
  WEDNESDAY: 'Miércoles',
  THURSDAY: 'Jueves',
  FRIDAY: 'Viernes',
  SATURDAY: 'Sábado',
  SUNDAY: 'Domingo',
};

const SECTION_ERROR_MESSAGES = {
  SECTION_SCHEDULE_CONFLICT: 'El aula ya está ocupada ese día y en ese horario durante este período.',
  SUBJECT_NOT_OPENABLE_FOR_SECTIONS: 'La materia todavía es un borrador: el ADMIN tiene que aprobarla antes de abrir comisiones.',
  SECTION_CAPACITY_EXCEEDS_CLASSROOM: 'El cupo supera la capacidad del aula.',
  CYCLE_NOT_EDITABLE: 'Este ciclo ya fue enviado a aprobación y no admite comisiones nuevas.',
};

const SUBMIT_ERROR_MESSAGES = {
  CYCLE_INCOMPLETE: 'No se pudo enviar a aprobación. Verificá que todas las comisiones tengan docente titular.',
  CYCLE_NOT_EDITABLE: 'Este ciclo ya fue enviado a aprobación y no se puede modificar.',
};

const NOT_EDITABLE_MESSAGE = 'Este ciclo ya fue enviado a aprobación y no se puede modificar.';

function sectionCountLabel(count) {
  return `${count} ${count === 1 ? 'comisión' : 'comisiones'}`;
}

function formatTime(time) {
  return time?.slice(0, 5) ?? '—';
}

function leadInstructorName(section) {
  return section.instructors?.find((i) => i.role === 'LEAD')?.name ?? 'Sin titular';
}

function useCycleDestinations() {
  const { roleBase } = useActiveRole();
  const { permissionCodes } = useMyPermissions();
  const coursePathFor = (cursoId) => courseSheetPath(cursoId, roleBase, permissionCodes);
  const cycleDetailPath = (tipo, programaId, cursoId) =>
    tipo === 'programa' ? `/oferta-academica/carreras/${programaId}` : coursePathFor(cursoId);
  return { coursePathFor, cycleDetailPath };
}

function estadoInicial() {
  return {
    paso: 'periodo',
    pasosVisitados: ['periodo'],
    termId: '',
    tipo: 'programa',
    programaId: '',
    cursoId: '',
    cicloId: null,
    termName: '',
    entityName: '',
    editionCapacity: null,
    ...EMPTY_COURSE_EDITION,
  };
}

function initialStateFor(cycle) {
  if (!cycle) return estadoInicial();
  return {
    ...EMPTY_COURSE_EDITION,
    editionCapacity: cycle.capacity ?? null,
    paso: 'comisiones',
    pasosVisitados: ['periodo', 'comisiones'],
    termId: String(cycle.termId),
    tipo: cycle.programId ? 'programa' : 'curso',
    programaId: cycle.programId ? String(cycle.programId) : '',
    cursoId: cycle.courseId ? String(cycle.courseId) : '',
    cicloId: cycle.id,
    termName: cycle.termName,
    entityName: cycle.programName ?? cycle.courseName ?? '',
  };
}

function visitado(state, paso) {
  return state.pasosVisitados.includes(paso)
    ? state.pasosVisitados
    : [...state.pasosVisitados, paso];
}

function reducer(state, action) {
  switch (action.type) {
    case 'SET':
      return { ...state, [action.campo]: action.valor };
    case 'IR_A_COMISIONES':
      return {
        ...state,
        cicloId: action.cycle.id,
        termName: action.cycle.termName,
        entityName: action.cycle.programName ?? action.cycle.courseName ?? '',
        editionCapacity: action.cycle.capacity ?? null,
        paso: 'comisiones',
        pasosVisitados: visitado(state, 'comisiones'),
      };
    case 'IR_A_RESUMEN':
      return { ...state, paso: 'resumen', pasosVisitados: visitado(state, 'resumen') };
    case 'IR_A_PASO':
      return { ...state, paso: action.paso };
    default:
      return state;
  }
}

function CampoSelect({ label, value, onChange, children, required }) {
  const id = useId();
  return (
    <div className="flex flex-col gap-1.5">
      <label htmlFor={id} className="text-size-12 font-medium uppercase tracking-wide text-ink-faint">{label}</label>
      <NativeSelect
        id={id}
        value={value}
        onChange={(e) => onChange(e.target.value)}
        required={required}
      >
        {children}
      </NativeSelect>
    </div>
  );
}

function ReadOnlyField({ label, value }) {
  const id = useId();
  return (
    <div className="flex flex-col gap-1.5">
      <label htmlFor={id} className="text-size-12 font-medium uppercase tracking-wide text-ink-faint">{label}</label>
      <Input id={id} value={value} readOnly className="cursor-default" />
    </div>
  );
}

function CreatedCyclePeriod({ state, dispatch }) {
  return (
    <Card className="flex flex-col gap-5 p-6">
      <div className="flex flex-col gap-4">
        <ReadOnlyField label="Período académico" value={state.termName} />
        <ReadOnlyField label={state.tipo === 'programa' ? 'Carrera' : 'Curso'} value={state.entityName} />
      </div>
      <Button variant="primary" onClick={() => dispatch({ type: 'IR_A_PASO', paso: 'comisiones' })}>
        Continuar
      </Button>
    </Card>
  );
}

function Paso1Periodo({ state, dispatch, onCycleCreated }) {
  const { data: terminos, isLoading: loadingTerminos, isError: terminosFailed, refetch: refetchTerminos } = useTerminos();
  const { data: programas, isLoading: loadingProgramas, isError: programasFailed, refetch: refetchProgramas } = useProgramas();
  const { data: cursos, isLoading: loadingCursos, isError: cursosFailed, refetch: refetchCursos } = useCursos();
  const createCiclo = useCreateCiclo();
  const [error, setError] = useState(null);

  const lista = state.tipo === 'programa' ? programas : cursos;
  const loadingLista = state.tipo === 'programa' ? loadingProgramas : loadingCursos;
  const listaFailed = state.tipo === 'programa' ? programasFailed : cursosFailed;
  const refetchLista = state.tipo === 'programa' ? refetchProgramas : refetchCursos;
  const { cycleDetailPath } = useCycleDestinations();
  const course = state.tipo === 'curso' ? (cursos ?? []).find((c) => String(c.id) === String(state.cursoId)) : null;

  async function handleContinuar() {
    setError(null);
    if (!state.termId || !(state.tipo === 'programa' ? state.programaId : state.cursoId)) {
      setError({ message: 'Completá todos los campos antes de continuar.' });
      return;
    }
    const invalid = course && validateCourseEdition(state, course);
    if (invalid) {
      setError({ message: invalid });
      return;
    }
    const body = { termId: Number(state.termId), ...(course && courseEditionBody(state, course)) };
    if (state.tipo === 'programa') body.programId = Number(state.programaId);
    else body.courseId = Number(state.cursoId);

    createCiclo.mutate(body, {
      onSuccess: (ciclo) => {
        dispatch({ type: 'IR_A_COMISIONES', cycle: ciclo });
        onCycleCreated(ciclo.id);
      },
      onError: (err) => setError(
        err.code === 'CYCLE_ALREADY_IN_PROGRESS'
          ? { message: 'Ya hay un ciclo en construcción o en revisión para este período. Podés retomarlo desde el detalle.', alreadyInProgress: true }
          : { message: 'No se pudo crear el ciclo. Probá de nuevo.' },
      ),
    });
  }

  if (state.cicloId) return <CreatedCyclePeriod state={state} dispatch={dispatch} />;

  if (loadingTerminos) return <Skeleton className="h-[200px] w-full rounded-control" />;

  if (terminosFailed) return <LoadErrorState onRetry={refetchTerminos} resource="los períodos académicos" />;

  const entidadId = state.tipo === 'programa' ? state.programaId : state.cursoId;
  const campoEntidad = state.tipo === 'programa' ? 'programaId' : 'cursoId';

  return (
    <Card className="flex flex-col gap-5 p-6">
      <div className="flex flex-col gap-4">
        <CampoSelect label="Período académico" value={state.termId} onChange={(v) => dispatch({ type: 'SET', campo: 'termId', valor: v })} required>
          <option value="">Seleccioná un período…</option>
          {(terminos ?? []).map((t) => <option key={t.id} value={t.id}>{t.description}</option>)}
        </CampoSelect>

        <div className="flex flex-col gap-1.5">
          <label className="text-size-12 font-medium uppercase tracking-wide text-ink-faint">Tipo</label>
          <div className="flex gap-2">
            {[{ value: 'programa', label: 'Carrera' }, { value: 'curso', label: 'Curso' }].map((op) => (
              <ChoiceChip
                key={op.value}
                shape="rounded"
                size="lg"
                strong
                selected={state.tipo === op.value}
                onClick={() => { dispatch({ type: 'SET', campo: 'tipo', valor: op.value }); dispatch({ type: 'SET', campo: 'programaId', valor: '' }); dispatch({ type: 'SET', campo: 'cursoId', valor: '' }); }}
              >
                {op.label}
              </ChoiceChip>
            ))}
          </div>
        </div>

        {loadingLista ? (
          <Skeleton className="h-10 w-full rounded-card" />
        ) : listaFailed ? (
          <LoadErrorState
            onRetry={refetchLista}
            resource={state.tipo === 'programa' ? 'las carreras' : 'los cursos'}
            bare
          />
        ) : (
          <CampoSelect
            label={state.tipo === 'programa' ? 'Carrera' : 'Curso'}
            value={entidadId}
            onChange={(v) => dispatch({ type: 'SET', campo: campoEntidad, valor: v })}
            required
          >
            <option value="">Seleccioná…</option>
            {(lista ?? []).map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}
          </CampoSelect>
        )}
        {course && (
          <CourseEditionFields
            values={state}
            course={course}
            onChange={(campo, valor) => dispatch({ type: 'SET', campo, valor })}
          />
        )}
      </div>

      {error && (
        <p className="text-size-13 text-danger">
          {error.message}
          {error.alreadyInProgress && (
            <>
              {' '}
              <Link to={cycleDetailPath(state.tipo, state.programaId, state.cursoId)} className="font-medium underline">
                {state.tipo === 'programa' ? 'Ir a la carrera' : 'Ir al curso'}
              </Link>
            </>
          )}
        </p>
      )}

      <Button variant="primary" onClick={handleContinuar} disabled={createCiclo.isPending || listaFailed}>
        {createCiclo.isPending ? 'Creando…' : 'Crear borrador y continuar'}
      </Button>
    </Card>
  );
}

function SeccionFormInline({ subjectId, subjectStatus, courseSubjectId, subjectName, cicloId, tipoCiclo, editionCapacity }) {
  const fieldId = useId();
  const [nombre, setNombre] = useState('');
  const [cupoPropio, setCupo] = useState('');
  const cupo = editionCapacity ? String(editionCapacity) : cupoPropio;
  const [instructorId, setInstructorId] = useState('');
  const [dia, setDia] = useState('MONDAY');
  const [horaInicio, setHoraInicio] = useState('08:00');
  const [horaFin, setHoraFin] = useState('12:00');
  const [aulaId, setAulaId] = useState('');
  const [regime, setRegime] = useState(EMPTY_ATTENDANCE_REGIME);
  const [error, setError] = useState(null);
  const [abierto, setAbierto] = useState(false);

  const { data: instructores, isError: instructoresFailed, refetch: refetchInstructores } = useInstructores();
  const { data: aulas, isError: aulasFailed, refetch: refetchAulas } = useClassrooms();
  const lookupsFailed = instructoresFailed || aulasFailed;
  const addSeccion = useAddSeccion(cicloId);
  const asignarInstructor = useAsignarInstructorSeccion(tipoCiclo);

  async function handleAgregar() {
    setError(null);
    if (!nombre.trim() || !cupo || !instructorId || !aulaId) {
      setError(editionCapacity ? 'Completá nombre, docente y aula.' : 'Completá nombre, cupo, docente y aula.');
      return;
    }
    if (horaFin <= horaInicio) {
      setError('La hora de fin tiene que ser posterior a la de inicio.');
      return;
    }
    const classroom = aulas?.find((a) => String(a.id) === aulaId);
    if (classroom && Number(cupo) > classroom.capacity) {
      setError(`El cupo supera la capacidad del aula (${classroom.capacity} lugares).`);
      return;
    }

    const sectionBody = {
      name: nombre.trim(),
      capacity: Number(cupo),
      slots: [{ classroomId: Number(aulaId), dayOfWeek: dia, startTime: `${horaInicio}:00`, endTime: `${horaFin}:00` }],
    };
    const maxAbsencePercent = attendanceRegimeToPercent(regime);
    if (maxAbsencePercent !== null) sectionBody.maxAbsencePercent = maxAbsencePercent;
    if (subjectId) sectionBody.subjectId = subjectId;
    else sectionBody.courseSubjectId = courseSubjectId;

    addSeccion.mutate(sectionBody, {
      onSuccess: (sectionId) => {
        asignarInstructor.mutate({ sectionId, instructorId: Number(instructorId) }, {
          onSuccess: () => {
            setNombre(''); setCupo(''); setInstructorId(''); setAulaId(''); setRegime(EMPTY_ATTENDANCE_REGIME); setAbierto(false);
          },
          onError: () => setError('Sección creada pero no se pudo asignar el docente. Podés asignarlo después.'),
        });
      },
      onError: (err) => setError(SECTION_ERROR_MESSAGES[err.code] ?? 'No se pudo agregar la comisión. Probá de nuevo.'),
    });
  }

  if (subjectStatus === 'DRAFT') {
    return (
      <Notice tone="warning">{SECTION_ERROR_MESSAGES.SUBJECT_NOT_OPENABLE_FOR_SECTIONS}</Notice>
    );
  }

  if (!abierto) {
    return (
      <Button
        type="button"
        variant="ghost"
        onClick={() => setAbierto(true)}
        className="h-auto rounded-card px-3 py-2 text-size-13 text-primary hover:bg-accent-soft/50 hover:text-primary"
      >
        <Plus className="h-3.5 w-3.5" />
        Agregar comisión para {subjectName}
      </Button>
    );
  }

  return (
    <div className="rounded-control border border-surface-border bg-surface/30 p-4">
      <p className="mb-3 text-size-12 font-semibold uppercase tracking-wide text-ink-faint">{subjectName}</p>
      <div className="grid grid-cols-2 gap-3">
        <div className="flex flex-col gap-1">
          <label htmlFor={`${fieldId}-name`} className="text-size-12 font-medium uppercase tracking-wide text-ink-faint">Nombre / turno</label>
          <Input id={`${fieldId}-name`} placeholder="Ej: A, Turno mañana…" value={nombre} onChange={(e) => setNombre(e.target.value)} />
        </div>
        {!editionCapacity && <div className="flex flex-col gap-1">
          <label htmlFor={`${fieldId}-capacity`} className="text-size-12 font-medium uppercase tracking-wide text-ink-faint">Cupo</label>
          <Input id={`${fieldId}-capacity`} type="number" min="1" placeholder="Ej: 30" value={cupo} onChange={(e) => setCupo(e.target.value)} />
        </div>}
      </div>

      <div className="mt-3 flex flex-col gap-1">
        <label htmlFor={`${fieldId}-instructor`} className="text-size-12 font-medium uppercase tracking-wide text-ink-faint">Docente titular</label>
        <NativeSelect
          id={`${fieldId}-instructor`}
          value={instructorId}
          onChange={(e) => setInstructorId(e.target.value)}
        >
          <option value="">Seleccioná un docente…</option>
          {(instructores ?? []).map((i) => <option key={i.id} value={i.id}>{i.name}</option>)}
        </NativeSelect>
      </div>

      <div className="mt-3 flex flex-col gap-1">
        <label className="text-size-12 font-medium uppercase tracking-wide text-ink-faint">Día</label>
        <div className="flex flex-wrap gap-1.5">
          {DIAS.map((d) => (
            <ChoiceChip key={d.id} shape="rounded" size="xs" selected={dia === d.id} onClick={() => setDia(d.id)}>
              {d.label}
            </ChoiceChip>
          ))}
        </div>
      </div>

      <div className="mt-3 grid grid-cols-2 gap-3">
        <div className="flex flex-col gap-1">
          <label htmlFor={`${fieldId}-start`} className="text-size-12 font-medium uppercase tracking-wide text-ink-faint">Horario inicio</label>
          <Input id={`${fieldId}-start`} type="time" value={horaInicio} onChange={(e) => setHoraInicio(e.target.value)} />
        </div>
        <div className="flex flex-col gap-1">
          <label htmlFor={`${fieldId}-end`} className="text-size-12 font-medium uppercase tracking-wide text-ink-faint">Horario fin</label>
          <Input id={`${fieldId}-end`} type="time" value={horaFin} onChange={(e) => setHoraFin(e.target.value)} />
        </div>
      </div>

      <div className="mt-3 flex flex-col gap-1">
        <label htmlFor={`${fieldId}-classroom`} className="text-size-12 font-medium uppercase tracking-wide text-ink-faint">Aula</label>
        <NativeSelect
          id={`${fieldId}-classroom`}
          value={aulaId}
          onChange={(e) => setAulaId(e.target.value)}
        >
          <option value="">Seleccioná un aula…</option>
          {(aulas ?? []).map((a) => <option key={a.id} value={a.id}>{a.name} ({a.capacity} lugares)</option>)}
        </NativeSelect>
      </div>

      <AttendanceRegimeField value={regime} onChange={setRegime} />

      {lookupsFailed && (
        <LoadErrorState
          onRetry={() => {
            refetchInstructores();
            refetchAulas();
          }}
          resource="los docentes y aulas"
          bare
        />
      )}

      {error && <p className="mt-2 text-size-12 text-danger">{error}</p>}

      <div className="mt-4 flex justify-end gap-2">
        <Button variant="outline" size="sm" onClick={() => { setAbierto(false); setError(null); }}>Cancelar</Button>
        <Button variant="primary" size="sm" onClick={handleAgregar} disabled={lookupsFailed || addSeccion.isPending || asignarInstructor.isPending || !isAttendanceRegimeValid(regime)}>
          {addSeccion.isPending || asignarInstructor.isPending ? 'Guardando…' : 'Agregar comisión'}
        </Button>
      </div>
    </div>
  );
}

function Paso2Comisiones({ state, dispatch }) {
  const esProgramaCiclo = state.tipo === 'programa';
  const {
    data: materiasPrograma,
    isLoading: loadingPrograma,
    isError: programaFailed,
    refetch: refetchPrograma,
  } = useProgramaPlanDeEstudio(esProgramaCiclo ? state.programaId : null);
  const {
    data: materiasTemario,
    isLoading: loadingTemario,
    isError: temarioFailed,
    refetch: refetchTemario,
  } = useCursoTemario(!esProgramaCiclo ? state.cursoId : null);
  const {
    data: cycleSections,
    isLoading: loadingSections,
    isError: sectionsFailed,
    refetch: refetchSections,
  } = useCicloSecciones(state.cicloId);
  const materias = esProgramaCiclo ? materiasPrograma : materiasTemario;
  const isLoading = (esProgramaCiclo ? loadingPrograma : loadingTemario) || loadingSections;
  const sections = cycleSections ?? [];

  const seccionesPorMateria = {};
  for (const s of sections) {
    if (!seccionesPorMateria[s.subjectName]) seccionesPorMateria[s.subjectName] = [];
    seccionesPorMateria[s.subjectName].push(s);
  }

  if (isLoading) return <Skeleton className="h-[200px] w-full rounded-control" />;
  if ((esProgramaCiclo ? programaFailed : temarioFailed) || sectionsFailed) {
    return (
      <LoadErrorState
        onRetry={() => {
          if (esProgramaCiclo) refetchPrograma();
          else refetchTemario();
          refetchSections();
        }}
        resource="las materias y comisiones"
      />
    );
  }
  if (!materias?.length) return <EmptyState title="Esta carrera/curso no tiene materias cargadas." className="py-8" />;

  return (
    <div className="flex flex-col gap-4">
      <Card className="flex flex-col gap-4 p-4">
        <p className="text-size-13 text-ink-faint">
          Agregá las comisiones con docente, aula y horario. Podés dejar materias sin comisión si no aplican este período.
        </p>

        <div className="flex flex-col gap-3">
          {materias.map((m) => {
            const subjectName = esProgramaCiclo ? m.subjectName : m.name;
            const subjectId = esProgramaCiclo ? m.subjectId : null;
            const courseSubjectId = esProgramaCiclo ? null : m.id;
            const secciones = seccionesPorMateria[subjectName] ?? [];

            return (
              <div key={m.id} className="flex flex-col gap-2 rounded-control border border-surface-border px-4 py-3">
                <div className="flex items-center justify-between">
                  <span className="font-heading text-size-13-5 font-semibold text-ink">{subjectName}</span>
                  {secciones.length > 0 && (
                    <span className="rounded-full bg-success-soft px-2.5 py-0.5 text-size-12 font-medium text-success">
                      {sectionCountLabel(secciones.length)}
                    </span>
                  )}
                </div>

                {secciones.map((s) => (
                  <div key={s.id} className="flex flex-wrap items-center gap-2 rounded-card bg-success-soft/40 px-3 py-1.5 text-size-12 text-ink-soft">
                    <CheckCircle2 className="h-3.5 w-3.5 shrink-0 text-success" />
                    <span className="font-medium text-ink">{s.name}</span>
                    <span>· {leadInstructorName(s)}</span>
                    {s.slots?.map((slot) => (
                      <span key={`${slot.dayOfWeek}-${slot.startTime}`}>· {slot.classroomName}</span>
                    ))}
                  </div>
                ))}

                <SeccionFormInline
                  subjectId={subjectId}
                  subjectStatus={esProgramaCiclo ? m.subjectStatus : null}
                  courseSubjectId={courseSubjectId}
                  subjectName={subjectName}
                  cicloId={state.cicloId}
                  tipoCiclo={state.tipo}
                  editionCapacity={state.tipo === 'curso' ? state.editionCapacity : null}
                />
              </div>
            );
          })}
        </div>
      </Card>

      <div className="flex justify-between">
        <Button variant="outline" onClick={() => dispatch({ type: 'IR_A_PASO', paso: 'periodo' })}>
          Volver
        </Button>
        <Button
          variant="primary"
          onClick={() => dispatch({ type: 'IR_A_RESUMEN' })}
          disabled={sections.length === 0}
        >
          Ver resumen ({sectionCountLabel(sections.length)})
        </Button>
      </div>
    </div>
  );
}

function Paso3Resumen({ state, dispatch }) {
  const navigate = useNavigate();
  const submitCiclo = useSubmitCiclo();
  const [error, setError] = useState(null);
  const { data: cycleSections } = useCicloSecciones(state.cicloId);
  const sections = cycleSections ?? [];
  const { cycleDetailPath } = useCycleDestinations();
  const { permissionCodes } = useMyPermissions();
  const replacePreceptors = useReplaceSectionPreceptors(state.cicloId, 'course-sections');
  const canAssignPreceptors = state.tipo === 'curso' && !!permissionCodes?.has('academicstructure.manage_preceptor_assignments');
  const assignedIds = [...new Set(sections.flatMap((s) => (s.preceptors ?? []).map((p) => p.personId)))];
  const preceptorIds = state.preceptorIds ?? assignedIds;
  const busy = submitCiclo.isPending || replacePreceptors.isPending;

  async function handleSubmit() {
    setError(null);
    if (canAssignPreceptors && state.preceptorIds) {
      try {
        for (const section of sections) {
          if (!sameIds((section.preceptors ?? []).map((p) => p.personId), preceptorIds)) {
            await replacePreceptors.mutateAsync({ sectionId: section.id, personIds: preceptorIds });
          }
        }
      } catch {
        setError('No pudimos guardar los preceptores. La comisión no se envió. Probá de nuevo.');
        return;
      }
    }
    submitCiclo.mutate(state.cicloId, {
      onSuccess: () => navigate(cycleDetailPath(state.tipo, state.programaId, state.cursoId)),
      onError: (err) => setError(SUBMIT_ERROR_MESSAGES[err.code] ?? 'No se pudo enviar a aprobación. Probá de nuevo.'),
    });
  }

  return (
    <div className="flex flex-col gap-4">
      <Card className="flex flex-col gap-4 p-5">
        <div className="grid grid-cols-2 gap-x-8 gap-y-3">
          <div>
            <p className="text-size-12 font-medium uppercase tracking-wide text-ink-faint">Período</p>
            <p className="mt-0.5 text-size-14 font-medium text-ink">{state.termName || '—'}</p>
          </div>
          <div>
            <p className="text-size-12 font-medium uppercase tracking-wide text-ink-faint">{state.tipo === 'programa' ? 'Carrera' : 'Curso'}</p>
            <p className="mt-0.5 text-size-14 font-medium text-ink">{state.entityName || '—'}</p>
          </div>
        </div>

        <div>
          <p className="mb-2 text-size-12 font-medium uppercase tracking-wide text-ink-faint">
            Comisiones ({sections.length})
          </p>
          <div className="flex flex-col gap-2">
            {sections.map((s) => (
              <div key={s.id} className="rounded-card border border-surface-border px-3 py-2.5">
                <div className="flex items-baseline justify-between">
                  <span className="font-heading text-size-13 font-semibold text-ink">{s.subjectName}</span>
                  <span className="text-size-12 text-ink-faint">{s.name}</span>
                </div>
                <p className="mt-0.5 text-size-12 text-ink-soft">{leadInstructorName(s)}</p>
                {s.slots?.map((slot) => (
                  <p key={`${slot.dayOfWeek}-${slot.startTime}`} className="text-size-12 text-ink-soft">
                    {slot.classroomName} · {DAY_NAMES[slot.dayOfWeek] ?? slot.dayOfWeek} {formatTime(slot.startTime)}–{formatTime(slot.endTime)}
                  </p>
                ))}
              </div>
            ))}
          </div>
        </div>
      </Card>

      {canAssignPreceptors && (
        <Card className="p-5">
          <PreceptorMultiSelect
            label="Preceptores"
            value={preceptorIds}
            onChange={(valor) => dispatch({ type: 'SET', campo: 'preceptorIds', valor })}
            disabled={busy}
          />
        </Card>
      )}

      {error && <p className="text-size-13 text-danger">{error}</p>}

      <div className="flex justify-between">
        <Button variant="outline" onClick={() => dispatch({ type: 'IR_A_PASO', paso: 'comisiones' })}>
          Volver a comisiones
        </Button>
        <Button variant="primary" onClick={handleSubmit} disabled={busy}>
          {busy ? 'Enviando…' : 'Enviar a aprobación'}
        </Button>
      </div>
    </div>
  );
}

function CycleWizard({ resumedCycle, onCycleCreated }) {
  const [state, dispatch] = useReducer(reducer, resumedCycle, initialStateFor);

  return (
    <>
      <Card className="p-4">
        <Stepper
          pasos={PASOS}
          pasoActual={state.paso}
          pasosVisitados={state.pasosVisitados}
          onStepClick={(paso) => dispatch({ type: 'IR_A_PASO', paso })}
        />
      </Card>

      <RejectionReasonNotice cycle={resumedCycle} />

      {state.paso === 'periodo' && <Paso1Periodo state={state} dispatch={dispatch} onCycleCreated={onCycleCreated} />}
      {state.paso === 'comisiones' && <Paso2Comisiones state={state} dispatch={dispatch} />}
      {state.paso === 'resumen' && <Paso3Resumen state={state} dispatch={dispatch} />}
    </>
  );
}

function ResumedCycleGate({ cycleId, onCycleCreated }) {
  const { data: cycle, isLoading, isError } = useCycle(cycleId);
  const { cycleDetailPath } = useCycleDestinations();

  if (isLoading) return <Skeleton className="h-[200px] w-full rounded-control" />;
  if (isError || !cycle) {
    return (
      <Card className="p-6">
        <EmptyState title="No se encontró el ciclo." />
      </Card>
    );
  }
  if (cycle.status !== 'DRAFT' && cycle.status !== 'REJECTED') {
    return (
      <Card className="p-6">
        <EmptyState
          title={NOT_EDITABLE_MESSAGE}
          action={
            <Button variant="outline" asChild>
              <Link to={cycleDetailPath(cycle.programId ? 'programa' : 'curso', cycle.programId, cycle.courseId)}>
                Ver el ciclo
              </Link>
            </Button>
          }
        />
      </Card>
    );
  }
  return <CycleWizard resumedCycle={cycle} onCycleCreated={onCycleCreated} />;
}

export function PreceptorNuevoCiclo() {
  const [searchParams, setSearchParams] = useSearchParams();
  const [initialCycleId] = useState(() => searchParams.get('cicloId'));
  const [initialCourseId] = useState(() => searchParams.get('courseId'));
  const [copiedCycleId] = useState(() => searchParams.get('copiarDe'));

  const { coursePathFor } = useCycleDestinations();
  const returnTo = useLocation().state?.from;
  const coursePath = initialCourseId ? coursePathFor(initialCourseId) : null;
  const back = returnTo ?? (coursePath
    ? { to: coursePath, label: 'Curso' }
    : { to: '/oferta-academica', label: 'Oferta académica' });

  function handleCycleCreated(cycleId) {
    setSearchParams({ cicloId: String(cycleId) }, { replace: true });
  }

  return (
    <PageContainer title={initialCourseId ? 'Abrir comisión' : 'Alta de ciclo académico'} back={back}>
      <div className="flex flex-col gap-5">
        {initialCycleId && <ResumedCycleGate cycleId={initialCycleId} onCycleCreated={handleCycleCreated} />}
        {!initialCycleId && initialCourseId && !copiedCycleId && <CourseOpeningForm courseId={initialCourseId} coursePath={coursePath} />}
        {!initialCycleId && initialCourseId && copiedCycleId && (
          <DuplicatedCourseOpeningForm courseId={initialCourseId} coursePath={coursePath} sourceCycleId={copiedCycleId} />
        )}
        {!initialCycleId && !initialCourseId && <CycleWizard resumedCycle={null} onCycleCreated={handleCycleCreated} />}
      </div>
    </PageContainer>
  );
}
