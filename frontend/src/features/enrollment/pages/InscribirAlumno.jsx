import { useState } from 'react';
import { GraduationCap } from 'lucide-react';
import { useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { Skeleton } from '@/components/Skeleton';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { ChangesTable } from '@/components/ChangesTable';
import { Notice } from '@/components/Notice';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Tabs, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { useAuth } from '@/context/AuthContext';
import { useLegajoAlumno } from '@/features/identity';
import { useMyModules } from '@/hooks/useMyModules';
import { formatSeatHoldDeadline, isCourseSeatHeld } from '@/lib/courseSeatHold';
import { todayIsoDate } from '@/lib/bankTransferReceipt';
import {
  useEnrollStudentInCourse,
  useEnrollStudentInProgram,
  useRefreshCourseOccupancy,
  useStaffCourseModules,
  useStaffCourses,
  useStaffOpenCohorts,
  useStaffPrograms,
} from '@/features/enrollment/hooks/useStaffEnrollment';
import { NoModulesBlocker, SectionsBlocker } from '@/features/enrollment/components/CourseEnrollmentBlockers';
import { readCourseSelection, writeCourseSelection } from '@/features/enrollment/lib/courseSelection';
import { CourseEditionSelect } from '@/features/enrollment/components/CourseEditionSelect';
import { courseEditionOptions } from '@/features/enrollment/lib/courseEdition';
import { ModuleSectionPicker, OfferRadioGroup, OptionCard } from '@/features/enrollment/components/StaffEnrollmentOptions';
import { CourseEntryAmounts } from '../components/CourseEntryAmounts';
import { useStudentCourseAdmissionPreview } from '../hooks/useCatalogo';

const OTHER_TAB = { career: 'course', course: 'career' };

const FULL_SECTION_MESSAGE = 'La comisión se llenó mientras elegías. Elegí otra comisión para continuar.';
const EDITION_UNAVAILABLE_MESSAGE = 'Las comisiones de este curso cambiaron. Elegí una de la lista.';
const GENERIC_ERROR_MESSAGE = 'No pudimos registrar la inscripción. Probá de nuevo.';
const PROGRAM_CONFLICT_MESSAGE =
  'No pudimos registrar la inscripción. Revisá que el alumno no esté ya inscripto y que la cohorte siga abierta.';

function matches(name, query) {
  return (name ?? '').toLowerCase().includes(query.trim().toLowerCase());
}

function isModuleResolved(module, overrides) {
  if (module.sections.length <= 1) return true;
  const chosen = overrides[module.id];
  return module.sections.some((section) => section.id === chosen && !section.full);
}

function buildCourseRows({ course, edition, modules, overrides }) {
  const rows = [
    {
      key: 'enrollment',
      label: 'Inscripción',
      today: 'Sin inscripción en este curso',
      next: course.name,
      difference: '+1 inscripción',
    },
  ];
  if (edition) {
    rows.push({
      key: 'edition',
      label: 'Comisión',
      today: '—',
      next: courseEditionOptions(course.openEditions).find((option) => option.id === edition.id)?.label,
      difference: edition.full ? 'Lista de espera' : 'Se asigna',
    });
  }
  modules.forEach((module) => {
    const section = module.sections.length === 1 ? module.sections[0] : module.sections.find((s) => s.id === overrides[module.id]);
    if (!section) return;
    rows.push({
      key: `section-${module.id}`,
      label: `Comisión · ${module.name}`,
      today: '—',
      next: `${section.code} · ${section.name}`,
      difference: section.full ? 'Lista de espera' : 'Se asigna',
    });
    if (section.capacity == null) {
      rows.push({
        key: `seats-${module.id}`,
        label: `Cupo · ${module.name}`,
        today: 'Sin límite de cupo',
        next: 'Sin límite de cupo',
        difference: 'Sin cambios',
        unchanged: true,
      });
    } else if (!section.full) {
      rows.push({
        key: `seats-${module.id}`,
        label: `Cupo · ${module.name}`,
        today: `${section.enrolled}/${section.capacity}`,
        next: `${section.enrolled + 1}/${section.capacity}`,
        difference: `+1 ocupado, ${section.available - 1} libres`,
      });
    }
  });
  return rows;
}

function ProgramPicker({ query, programId, cohortId, onProgramChange, onCohortChange, onSwitchTab }) {
  const programs = useStaffPrograms();
  const cohorts = useStaffOpenCohorts(programId);

  if (programs.isLoading) return <Skeleton className="h-32 w-full" />;
  if (programs.isError) return <LoadErrorState error={programs.error} onRetry={programs.refetch} resource="las carreras" bare />;
  const visible = (programs.data ?? []).filter((program) => matches(program.name, query));
  if ((programs.data ?? []).length === 0) {
    return (
      <EmptyState
        icon={GraduationCap}
        title="No hay carreras con inscripción abierta"
        description="Cuando se abra un período de inscripción, la oferta va a aparecer acá."
        action={<Button variant="outline" onClick={onSwitchTab}>Ver cursos</Button>}
      />
    );
  }

  return (
    <>
      <div className="font-heading text-size-14 font-semibold text-ink">1 · Elegí la carrera</div>
      <OfferRadioGroup label="Carrera" value={programId} onValueChange={(next) => onProgramChange(Number(next))}>
        {visible.map((program) => (
          <OptionCard key={program.id} value={program.id}>
            <span className="font-medium text-ink">{program.name}</span>
            {program.totalYears != null && <span className="text-size-12 text-ink-faint">{program.totalYears} años</span>}
          </OptionCard>
        ))}
      </OfferRadioGroup>
      {programId && (
        <>
          <div className="mt-2 font-heading text-size-14 font-semibold text-ink">2 · Elegí la cohorte</div>
          {cohorts.isLoading && <Skeleton className="h-16 w-full" />}
          {cohorts.isError && <LoadErrorState error={cohorts.error} onRetry={cohorts.refetch} resource="las cohortes" bare />}
          {cohorts.data && cohorts.data.length === 0 && (
            <EmptyState title="Esta carrera no tiene cohortes con admisión abierta" description="Probá con otra carrera." />
          )}
          {cohorts.data && cohorts.data.length > 0 && (
            <OfferRadioGroup label="Cohorte" value={cohortId} onValueChange={(next) => onCohortChange(Number(next))}>
              {cohorts.data.map((cohort) => (
                <OptionCard key={cohort.id} value={cohort.id}>
                  <span className="font-medium text-ink">{cohort.label}</span>
                  {cohort.cursadaStart && (
                    <span className="text-size-12 text-ink-faint">
                      Inicio de cursada: {cohort.cursadaStart.split('-').reverse().join('/')}
                    </span>
                  )}
                </OptionCard>
              ))}
            </OfferRadioGroup>
          )}
        </>
      )}
    </>
  );
}

function CoursePicker({ query, courseId, editionId, onEditionChange, modulesState, overrides, onCourseChange, onOverrideChange, onSwitchTab, courses }) {
  if (courses.isLoading) return <Skeleton className="h-32 w-full" />;
  if (courses.isError) return <LoadErrorState error={courses.error} onRetry={courses.refetch} resource="los cursos" bare />;
  if ((courses.data ?? []).length === 0) {
    return (
      <EmptyState
        icon={GraduationCap}
        title="No hay cursos con inscripción abierta"
        description="La Administración o la Dirección carga las fechas de inscripción de cada comisión en la ficha del curso, en Gestión académica."
        action={<Button variant="outline" onClick={onSwitchTab}>Ver carreras</Button>}
      />
    );
  }
  const visible = courses.data.filter((course) => matches(course.name, query));
  const editions = courses.data.find((course) => course.id === courseId)?.openEditions ?? [];
  const choosesEdition = editions.length > 1;
  const editionPending = choosesEdition && !editions.some((edition) => edition.id === editionId);

  return (
    <>
      <div className="font-heading text-size-14 font-semibold text-ink">1 · Elegí el curso</div>
      <OfferRadioGroup label="Curso" value={courseId} onValueChange={(next) => onCourseChange(Number(next))}>
        {visible.map((course) => (
          <OptionCard key={course.id} value={course.id}>
            <span className="font-medium text-ink">{course.name}</span>
            {course.schedule && <span className="text-size-12 text-ink-faint">{course.schedule}</span>}
          </OptionCard>
        ))}
      </OfferRadioGroup>
      {courseId && choosesEdition && (
        <>
          <div className="mt-2 font-heading text-size-14 font-semibold text-ink">2 · Elegí la comisión del curso</div>
          <CourseEditionSelect editions={editions} value={editionId} onChange={onEditionChange} />
        </>
      )}
      {courseId && !editionPending && (
        <>
          <div className="mt-2 font-heading text-size-14 font-semibold text-ink">
            {choosesEdition ? '3' : '2'} · Elegí la comisión de cada módulo
          </div>
          {modulesState.isLoading && <Skeleton className="h-24 w-full" />}
          {modulesState.isError && (
            <LoadErrorState error={modulesState.error} onRetry={modulesState.refetch} resource="las comisiones" bare />
          )}
          {!modulesState.isLoading && !modulesState.isError && modulesState.modules.length === 0 && (
            <NoModulesBlocker courseId={courseId} />
          )}
          {!modulesState.isLoading && !modulesState.isError && (
            <div className="flex flex-col gap-4">
              {modulesState.modules.map((module) => (
                <ModuleSectionPicker key={module.id} module={module} value={overrides[module.id]} onChange={onOverrideChange} />
              ))}
              <SectionsBlocker courseId={courseId} modules={modulesState.modules} />
            </div>
          )}
        </>
      )}
    </>
  );
}

function missingCourseChoice({ course, choosesEdition, edition, modulesState, overrides }) {
  if (!course) return 'Falta elegir el curso.';
  if (choosesEdition && !edition) return 'Falta elegir la comisión del curso.';
  if (modulesState.isLoading || modulesState.isError) return null;
  if (modulesState.modules.length === 0) return 'Faltan los módulos del curso.';
  const pending = modulesState.modules.filter((module) => module.sections.length > 0 && !isModuleResolved(module, overrides));
  return pending.length ? `Falta la comisión de: ${pending.map((module) => module.name).join(', ')}.` : null;
}

function hasStarted(edition) {
  return !!edition?.startDate && edition.startDate <= todayIsoDate();
}

function SuccessScreen({ student, offerLabel, waitlisted, paymentDueAt, studentId, auditName }) {
  const navigate = useNavigate();
  const held = !!paymentDueAt;
  const heading = held
    ? `${student} quedó con el lugar reservado`
    : waitlisted
      ? `${student} quedó en lista de espera`
      : `${student} quedó inscripto/a`;
  return (
    <Card className="flex flex-col items-center gap-3 p-6 text-center">
      <div className="text-size-26" aria-hidden="true">✓</div>
      <h2 className="font-heading text-size-17 font-bold text-ink">{heading}</h2>
      <p className="text-size-14 text-ink-soft">{offerLabel}</p>
      {held && <StatusPill tone="warning">Pendiente de pago</StatusPill>}
      {held && (
        <Notice tone="warning" title="Falta registrar el pago para confirmar la inscripción.">
          Reserva hasta el {formatSeatHoldDeadline(paymentDueAt)}. Si vence sin pago, se libera el lugar y se avisa.
        </Notice>
      )}
      {waitlisted && !held && <StatusPill tone="warning">En lista de espera</StatusPill>}
      {auditName && <p className="text-size-12 text-ink-faint">Inscripción registrada por {auditName}</p>}
      <div className="flex flex-wrap justify-center gap-2">
        <Button variant="outline" onClick={() => navigate('/alumnos/nuevo')}>Dar de alta a otro alumno</Button>
        {held && (
          <Button variant="outline" onClick={() => navigate(`/alumnos/${studentId}`)}>Ir al legajo</Button>
        )}
        <Button variant="primary" onClick={() => navigate(`/alumnos/${studentId}${held ? '?view=financiero' : ''}`)}>
          {held ? 'Ver lo que falta pagar' : 'Ir al legajo'}
        </Button>
      </div>
    </Card>
  );
}

export function InscribirAlumno() {
  const { id } = useParams();
  const { usuario } = useAuth();
  const auditName = usuario ? [usuario.nombre, usuario.apellido].filter(Boolean).join(' ') : '';
  const legajo = useLegajoAlumno(id);
  const studentName = legajo.data ? `${legajo.data.nombre} ${legajo.data.apellido}` : '';

  const [searchParams, setSearchParams] = useSearchParams();
  const { tab, courseId, editionId, overrides } = readCourseSelection(searchParams);
  const [query, setQuery] = useState('');
  const [programId, setProgramId] = useState(null);
  const [cohortId, setCohortId] = useState(null);
  const [reviewing, setReviewing] = useState(false);
  const [banner, setBanner] = useState(null);
  const [result, setResult] = useState(null);

  const programs = useStaffPrograms();
  const courses = useStaffCourses();
  const cohorts = useStaffOpenCohorts(programId);
  const course = courses.data?.find((item) => item.id === courseId);
  const choosesEdition = (course?.openEditions?.length ?? 0) > 1;
  const edition = choosesEdition ? course.openEditions.find((item) => item.id === editionId) : null;
  const modulesState = useStaffCourseModules(course, edition?.id);
  const { billingEnabled } = useMyModules();
  const targetEdition = choosesEdition ? edition : course?.openEditions?.[0];
  const entersLate = tab === 'course' && hasStarted(targetEdition) && !targetEdition.full;
  const admissionPreview = useStudentCourseAdmissionPreview(id, course?.id, edition?.id, {
    enabled: entersLate && billingEnabled && reviewing,
  });
  const refreshOccupancy = useRefreshCourseOccupancy();
  const enrollInProgram = useEnrollStudentInProgram(id);
  const enrollInCourse = useEnrollStudentInCourse(id);

  const program = programs.data?.find((item) => item.id === programId);
  const cohort = cohorts.data?.find((item) => item.id === cohortId);
  const isBusy = enrollInProgram.isPending || enrollInCourse.isPending;

  const careerReady = tab === 'career' && !!program && !!cohort;
  const courseReady =
    tab === 'course' &&
    !!course &&
    (!choosesEdition || !!edition) &&
    !modulesState.isLoading &&
    !modulesState.isError &&
    modulesState.modules.length > 0 &&
    modulesState.modules.every((module) => module.sections.length === 0 || isModuleResolved(module, overrides));
  const ready = careerReady || courseReady;

  function select(changes) {
    setSearchParams((current) => writeCourseSelection(current, changes), { replace: true });
  }

  function changeTab(next) {
    select({ tab: next, courseId: null, editionId: null, overrides: {} });
    setQuery('');
    setProgramId(null);
    setCohortId(null);
    setBanner(null);
  }

  function changeProgram(next) {
    setProgramId(next);
    setCohortId(null);
    setBanner(null);
  }

  function changeCourse(next) {
    select({ courseId: next, editionId: null, overrides: {} });
    setBanner(null);
  }

  function changeEdition(next) {
    select({ editionId: next, overrides: {} });
    setBanner(null);
  }

  function changeOverride(courseSubjectId, sectionId) {
    select({ overrides: { ...overrides, [courseSubjectId]: sectionId } });
    setBanner(null);
  }

  function handleFailure(error) {
    setReviewing(false);
    if (error?.code === 'AMBIGUOUS_COURSE_EDITION' || error?.code === 'COURSE_EDITION_NOT_AVAILABLE') {
      select({ editionId: null, overrides: {} });
      refreshOccupancy();
      setBanner(EDITION_UNAVAILABLE_MESSAGE);
      return;
    }
    if (tab === 'course' && error?.status === 409) {
      select({ overrides: {} });
      refreshOccupancy();
      setBanner(FULL_SECTION_MESSAGE);
      return;
    }
    setBanner(tab === 'career' && error?.status === 409 ? PROGRAM_CONFLICT_MESSAGE : GENERIC_ERROR_MESSAGE);
  }

  function confirm() {
    setBanner(null);
    if (tab === 'career') {
      enrollInProgram.mutate(
        { programId, cohortId },
        {
          onSuccess: () => setResult({ offerLabel: `${program.name} · ${cohort.label}`, waitlisted: false }),
          onError: handleFailure,
        },
      );
      return;
    }
    const sectionOverrides = {};
    modulesState.modules.forEach((module) => {
      if (module.sections.length > 1) sectionOverrides[module.id] = overrides[module.id];
    });
    enrollInCourse.mutate(
      { courseId, academicOfferingCycleId: edition?.id, sectionOverrides },
      {
        onSuccess: (response) =>
          setResult({
            offerLabel: course.name,
            paymentDueAt: isCourseSeatHeld(response) ? response.paymentDueAt : null,
            waitlisted: response?.status === 'WAITLISTED' || response?.courseEnrollmentStatus === 'WAITLISTED',
          }),
        onError: handleFailure,
      },
    );
  }

  const pageHeader = {
    back: { to: `/alumnos/${id}`, label: 'Volver al legajo' },
    title: studentName ? `Inscribir a ${studentName}` : 'Inscribir alumno',
    description: legajo.data?.dni ? `DNI ${legajo.data.dni}` : undefined,
  };

  if (legajo.isError) {
    return (
      <PageContainer>
        <LoadErrorState error={legajo.error} onRetry={legajo.refetch} resource="el legajo" backTo={'/alumnos'} backLabel="el padrón" />
      </PageContainer>
    );
  }

  if (result) {
    return (
      <PageContainer {...pageHeader}>
        <div className="flex flex-col gap-4">
          <SuccessScreen
            student={studentName}
            offerLabel={result.offerLabel}
            waitlisted={result.waitlisted}
            paymentDueAt={result.paymentDueAt}
            studentId={id}
            auditName={auditName}
          />
        </div>
      </PageContainer>
    );
  }

  const offerName = tab === 'career' ? program?.name : course?.name;
  const rows =
    tab === 'career'
      ? [
          {
            key: 'enrollment',
            label: 'Inscripción',
            today: 'Sin inscripción en esta carrera',
            next: program && cohort ? `${program.name} · ${cohort.label}` : '—',
            difference: '+1 inscripción',
          },
        ]
      : courseReady
        ? buildCourseRows({ course, edition, modules: modulesState.modules, overrides })
        : [];

  return (
    <PageContainer {...pageHeader}>
      <div className="flex flex-col gap-4">
        {banner && (
          <Notice tone="danger" role="alert">
            {banner}
          </Notice>
        )}
        {reviewing ? (
          <Card className="flex flex-col gap-4 p-5">
            <h2 className="font-heading text-size-16 font-semibold text-ink">Revisar inscripción</h2>
            <ChangesTable rows={rows} />
            {entersLate && (
              <Notice tone={billingEnabled ? 'warning' : 'accent'} title="El curso ya empezó.">
                {billingEnabled
                  ? 'Para confirmar la inscripción hay que pagar los meses ya cursados y el mes en curso. Mientras tanto el lugar queda reservado por un plazo: al reservarlo vas a ver la fecha límite.'
                  : 'Queda inscripto sin cobro. Si la facturación se activa más adelante, no se cobra nada anterior a ese mes.'}
              </Notice>
            )}
            {entersLate && billingEnabled && <CourseEntryAmounts preview={admissionPreview.data} />}
            {auditName && <p className="text-size-12 text-ink-faint">Se registra a nombre de {auditName}</p>}
            <div className="flex flex-wrap justify-between gap-2">
              <Button variant="ghost" disabled={isBusy} onClick={() => setReviewing(false)}>Volver a editar</Button>
              <Button variant="primary" disabled={isBusy} onClick={confirm}>
                {isBusy ? 'Inscribiendo…' : entersLate && billingEnabled ? 'Reservar lugar' : 'Confirmar inscripción'}
              </Button>
            </div>
          </Card>
        ) : (
          <div className="grid gap-4 lg:grid-cols-[1fr_320px]">
            <Card className="flex flex-col gap-3 p-5">
              <Tabs value={tab} onValueChange={changeTab}>
                <TabsList variant="line">
                  <TabsTrigger value="career">Carrera</TabsTrigger>
                  <TabsTrigger value="course">Curso</TabsTrigger>
                </TabsList>
              </Tabs>
              <Input
                type="search"
                aria-label="Buscar en la oferta"
                placeholder="Buscar en la oferta…"
                value={query}
                onChange={(event) => setQuery(event.target.value)}
              />
              {tab === 'career' ? (
                <ProgramPicker
                  query={query}
                  programId={programId}
                  cohortId={cohortId}
                  onProgramChange={changeProgram}
                  onCohortChange={setCohortId}
                  onSwitchTab={() => changeTab(OTHER_TAB[tab])}
                />
              ) : (
                <CoursePicker
                  query={query}
                  courseId={courseId}
                  editionId={editionId}
                  onEditionChange={changeEdition}
                  courses={courses}
                  modulesState={modulesState}
                  overrides={overrides}
                  onCourseChange={changeCourse}
                  onOverrideChange={changeOverride}
                  onSwitchTab={() => changeTab(OTHER_TAB[tab])}
                />
              )}
            </Card>
            <Card className="flex h-fit flex-col gap-3 p-5">
              <h2 className="font-heading text-size-14 font-semibold text-ink">Resumen</h2>
              <dl className="flex flex-col gap-1 text-size-14">
                <div className="flex justify-between gap-2"><dt className="text-ink-faint">Alumno</dt><dd className="text-ink">{studentName || '—'}</dd></div>
                <div className="flex justify-between gap-2"><dt className="text-ink-faint">{tab === 'career' ? 'Carrera' : 'Curso'}</dt><dd className="text-ink">{offerName ?? '—'}</dd></div>
                {tab === 'career' && (
                  <div className="flex justify-between gap-2"><dt className="text-ink-faint">Cohorte</dt><dd className="text-ink">{cohort?.label ?? '—'}</dd></div>
                )}
              </dl>
              <Button variant="primary" disabled={!ready} onClick={() => setReviewing(true)}>Revisar inscripción</Button>
              {tab === 'course' && !ready && (
                <p className="text-size-12 text-ink-faint">
                  {missingCourseChoice({ course, choosesEdition, edition, modulesState, overrides })}
                </p>
              )}
            </Card>
          </div>
        )}
      </div>
    </PageContainer>
  );
}
