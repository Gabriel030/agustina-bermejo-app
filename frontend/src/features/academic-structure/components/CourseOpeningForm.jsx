import { useId, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { PreceptorMultiSelect } from '@/components/PreceptorMultiSelect';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { NativeSelect } from '@/components/ui/native-select';
import { toast } from '@/components/ui/toast-store';
import { describeError } from '@/api/describeError';
import { AttendanceRegimeField } from '@/features/academic-structure/components/AttendanceRegimeField';
import { CourseEditionFields, LockedField } from '@/features/academic-structure/components/CourseEditionFields';
import { CourseEditionSectionFields } from '@/features/academic-structure/components/CourseEditionSectionFields';
import { FichaCard } from '@/features/academic-structure/components/OfferingFicha';
import {
  EMPTY_ATTENDANCE_REGIME,
  attendanceRegimeToPercent,
  isAttendanceRegimeValid,
} from '@/features/academic-structure/attendanceRegime';
import { useClassrooms } from '@/features/academic-structure/hooks/useClassrooms';
import { useInstructores } from '@/features/academic-structure/hooks/useInstructores';
import { useOpenCourseEdition } from '@/features/academic-structure/hooks/useOpenCourseEdition';
import { useTerminos } from '@/features/academic-structure/hooks/useTerminos';
import { COURSE_PRICE_REASON, EMPTY_COURSE_EDITION, coursePriceText } from '@/features/academic-structure/lib/courseOpening';
import {
  courseOpeningProblem,
  courseOpeningRequest,
  courseOpeningSummary,
} from '@/features/academic-structure/lib/courseOpeningPlan';
import { useCursos, useCursoTemario } from '@/hooks/useCatalogo';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { usePreceptors } from '@/hooks/usePreceptors';
import { useScreenLink } from '@/hooks/useScreenLink';

const NEW_SECTION = { slots: [] };
const NEW_EDITION = { status: 'DRAFT' };
const byId = (items, name) => Object.fromEntries((items ?? []).map((item) => [item.id, name(item)]));

function Field({ label, children }) {
  const id = useId();
  return (
    <div className="flex min-w-0 flex-col gap-1.5">
      <label htmlFor={id} className="text-size-12 font-medium uppercase tracking-wide text-ink-faint">{label}</label>
      {children(id)}
    </div>
  );
}

export function CourseOpeningForm({ courseId, coursePath, initial }) {
  const navigate = useNavigate();
  const location = useLocation();
  const screenLink = useScreenLink();
  const { permissionCodes } = useMyPermissions();
  const canAssignPreceptors = !!permissionCodes?.has('academicstructure.manage_preceptor_assignments');
  const terms = useTerminos();
  const courses = useCursos();
  const subjectsQuery = useCursoTemario(courseId);
  const classrooms = useClassrooms();
  const instructors = useInstructores();
  const preceptors = usePreceptors();
  const [values, setValues] = useState({ termId: '', name: '', ...EMPTY_COURSE_EDITION, ...initial?.values });
  const [drafts, setDrafts] = useState(() => initial?.drafts ?? {});
  const [regime, setRegime] = useState(EMPTY_ATTENDANCE_REGIME);
  const [reviewing, setReviewing] = useState(false);
  const [createdCycleId, setCreatedCycleId] = useState(null);
  const open = useOpenCourseEdition(setCreatedCycleId);

  const queries = [terms, courses, subjectsQuery, classrooms, instructors];
  if (queries.some((query) => query.isError)) {
    return <LoadErrorState onRetry={() => queries.forEach((query) => query.isError && query.refetch())} resource="los datos para abrir la comisión" />;
  }
  if (queries.some((query) => query.isLoading)) return <Skeleton className="h-[320px] w-full rounded-control" />;

  const course = courses.data.find((candidate) => String(candidate.id) === String(courseId));
  const subjects = subjectsQuery.data;
  if (!course) return <Card className="p-6"><EmptyState title="No encontramos el curso." /></Card>;
  const returnState = { from: { to: `${location.pathname}${location.search}`, label: 'Volver a abrir la comisión' } };
  if (!subjects.length) {
    const sheetPath = screenLink('gestion-academica/cursos/:id', `gestion-academica/cursos/${courseId}?agregar=modulo`);
    return (
      <Card className="p-6">
        <EmptyState
          title="Este curso no tiene materias cargadas."
          description={sheetPath
            ? 'Para abrir una comisión hace falta cargar al menos un módulo.'
            : 'Para abrir una comisión hace falta al menos un módulo. Lo carga quien administra los cursos: pedíselo a Dirección o Administración.'}
          action={sheetPath && (
            <Button asChild variant="outline">
              <Link to={sheetPath} state={returnState}>Cargar módulos</Link>
            </Button>
          )}
        />
      </Card>
    );
  }
  if (!terms.data.length) {
    const termPath = screenLink('periodos/nuevo');
    return (
      <Card className="p-6">
        <EmptyState
          title="No hay períodos académicos cargados"
          description={termPath
            ? 'Para abrir una comisión hace falta un período académico.'
            : 'Para abrir una comisión hace falta un período académico. Lo carga Preceptoría, Administración o Dirección.'}
          action={termPath && (
            <Button asChild variant="outline">
              <Link to={termPath} state={returnState}>Cargar período</Link>
            </Button>
          )}
        />
      </Card>
    );
  }

  const change = (field, value) => setValues((current) => ({ ...current, [field]: value }));
  const priceText = coursePriceText(course);
  const problem = courseOpeningProblem({ values, course, subjects, drafts, classrooms: classrooms.data })
    ?? (isAttendanceRegimeValid(regime) ? null : 'Revisá el régimen de asistencia.');

  async function confirm() {
    try {
      const cycle = await open.mutateAsync(courseOpeningRequest({
        values, course, courseId, subjects, drafts, maxAbsencePercent: attendanceRegimeToPercent(regime),
      }));
      toast.success('Comisión enviada a aprobación');
      navigate(`${coursePath}?comision=${cycle.id}`);
    } catch {
      window.scrollTo?.(0, 0);
    }
  }

  const failure = open.isError && (
    <Notice tone="danger" role="alert" title={createdCycleId ? 'La comisión quedó en borrador, incompleta' : 'No pudimos abrir la comisión'}>
      {describeError(open.error).message}
      {createdCycleId && (
        <>
          {' '}
          <Link to={`${coursePath}?comision=${createdCycleId}`} className="font-medium underline">Ver el borrador para retomarlo</Link>
        </>
      )}
    </Notice>
  );

  if (reviewing) {
    const lookups = {
      classrooms: byId(classrooms.data, (room) => room.name),
      instructors: byId(instructors.data, (instructor) => instructor.name),
      preceptors: byId(preceptors.data, (person) => `${person.nombre} ${person.apellido}`),
    };
    const termName = terms.data.find((term) => String(term.id) === String(values.termId))?.description;
    return (
      <FichaCard title="Revisá antes de abrir" description="Paso 2 de 2">
        <dl className="flex flex-col">
          {courseOpeningSummary({ values, course, subjects, drafts, lookups, termName, priceText }).map(([label, value]) => (
            <div key={label} className="grid gap-1 border-t border-border py-2.5 first:border-t-0 sm:grid-cols-[1fr_2fr] sm:gap-3">
              <dt className="font-medium text-ink">{label}</dt>
              <dd className="text-size-13-5 text-ink">{value}</dd>
            </div>
          ))}
        </dl>
        <p className="text-size-13 text-ink-soft">Al abrirla se envía a aprobación.</p>
        {failure}
        <div className="flex flex-wrap justify-end gap-2">
          <Button variant="outline" className="min-h-11" disabled={open.isPending} onClick={() => setReviewing(false)}>Volver</Button>
          <Button variant="primary" className="min-h-11" loading={open.isPending} disabled={!!createdCycleId} onClick={confirm}>Abrir comisión</Button>
        </div>
      </FichaCard>
    );
  }

  return (
    <div className="flex flex-col gap-4">
      <FichaCard title="Comisión" description="Paso 1 de 2">
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <Field label="Período académico">
            {(id) => (
              <NativeSelect id={id} value={values.termId} onChange={(e) => change('termId', e.target.value)}>
                <option value="">Elegí un período…</option>
                {terms.data.map((term) => <option key={term.id} value={term.id}>{term.description}</option>)}
              </NativeSelect>
            )}
          </Field>
          <Field label="Nombre de la comisión">
            {(id) => <Input id={id} maxLength={100} placeholder="Ej.: Turno noche" value={values.name} onChange={(e) => change('name', e.target.value)} />}
          </Field>
        </div>
        <CourseEditionFields values={values} course={course} onChange={change}>
          <LockedField label="Cuota mensual" value={priceText} reason={COURSE_PRICE_REASON} />
        </CourseEditionFields>
        {canAssignPreceptors && (
          <PreceptorMultiSelect label="Preceptores" value={values.preceptorIds ?? []} onChange={(ids) => change('preceptorIds', ids)} />
        )}
        <AttendanceRegimeField value={regime} onChange={setRegime} />
      </FichaCard>
      <FichaCard title="Docentes, aulas y horarios">
        {subjects.map((subject) => (
          <CourseEditionSectionFields
            key={subject.id}
            section={{ ...NEW_SECTION, subjectName: subject.name }}
            cycle={NEW_EDITION}
            draft={drafts[subject.id] ?? {}}
            assignments={[]}
            instructors={instructors.data}
            classrooms={classrooms.data}
            canChangeInstructor
            editsSchedule
            onChange={(draft) => setDrafts((current) => ({ ...current, [subject.id]: draft }))}
          />
        ))}
      </FichaCard>
      <div className="flex flex-wrap items-center justify-end gap-3">
        {problem && <p className="text-size-12 text-ink-faint">{problem}</p>}
        <Button variant="outline" className="min-h-11" asChild>
          <Link to={coursePath}>Cancelar</Link>
        </Button>
        <Button variant="primary" className="min-h-11" disabled={!!problem} onClick={() => setReviewing(true)}>Revisar</Button>
      </div>
    </div>
  );
}
