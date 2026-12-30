import { useState } from 'react';
import { FieldError } from '@/components/FieldError';
import { useParams, useNavigate } from 'react-router-dom';
import { moneyValue } from '@/lib/utils';
import { toast } from '@/components/ui/toast-store';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Textarea } from '@/components/ui/textarea';
import { Skeleton } from '@/components/Skeleton';
import { LoadErrorState } from '@/components/LoadErrorState';
import { useRoleBasePath } from '@/features/academic-structure/hooks/useRoleBasePath';
import { offerPaths } from '@/features/academic-structure/lib/offerPaths';
import { useCourse, useUpdateCourse } from '@/features/academic-structure/hooks/useCourses';
import { FormField, SelectField } from '@/features/academic-structure/components/FormField';
import {
  countErrors,
  describeSaveError,
  fieldProps,
  invalidFieldsSummary,
  validateCourseBasics,
  validateCourseDetail,
} from '@/features/academic-structure/lib/offeringForm';
import { toCoursePayload } from '@/features/academic-structure/lib/offeringDraft';
import { CATEGORY_OPTIONS, REQUIRED_CATEGORY_OPTIONS } from '@/features/academic-structure/lib/categoryOptions';
import { TEACHING_MODE_OPTIONS } from '@/lib/teachingMode';
import { useUnsavedChangesGuard } from '@/features/academic-structure/components/UnsavedChangesGuard';

function isoToDatetimeLocal(iso) {
  if (!iso) return '';
  return iso.slice(0, 16);
}

export function CursoEditarDatos() {
  const { id } = useParams();
  const paths = offerPaths(useRoleBasePath());
  const { data: course, isError, error, refetch } = useCourse(id);

  if (course) return <CursoEditarDatosForm key={course.id} id={id} course={course} />;

  if (isError) {
    return (
      <PageContainer>
        <LoadErrorState
          error={error}
          onRetry={refetch}
          resource="el curso"
          backTo={paths.coursesList}
          backLabel="cursos"
        />
      </PageContainer>
    );
  }

  return (
    <PageContainer>
      <Skeleton className="h-8 w-64 rounded-card" />
    </PageContainer>
  );
}

function CursoEditarDatosForm({ id, course }) {
  const paths = offerPaths(useRoleBasePath());
  const navigate = useNavigate();
  const updateCourse = useUpdateCourse(id);

  const [name, setName] = useState(course.name ?? '');
  const [capacity, setCapacity] = useState(course.capacity?.toString() ?? '');
  const [price, setPrice] = useState(course.price ? String(moneyValue(course.price)) : '');
  const [teachingMode, setTeachingMode] = useState(course.teachingMode ?? '');
  const [area, setArea] = useState(course.area ?? '');
  const [schedule, setSchedule] = useState(course.schedule ?? '');
  const [durationMonths, setDurationMonths] = useState(course.durationMonths?.toString() ?? '');
  const [durationHours, setDurationHours] = useState(course.durationHours?.toString() ?? '');
  const [registrationStart, setRegistrationStart] = useState(isoToDatetimeLocal(course.registrationStart));
  const [registrationEnd, setRegistrationEnd] = useState(isoToDatetimeLocal(course.registrationEnd));
  const [awardedTitle, setAwardedTitle] = useState(course.awardedTitle ?? '');
  const [audienceAndOutcomes, setAudienceAndOutcomes] = useState(course.audienceAndOutcomes ?? '');
  const [admissionRequirements, setAdmissionRequirements] = useState(course.admissionRequirements ?? '');
  const [errors, setErrors] = useState({});
  const [submitError, setSubmitError] = useState(null);

  const dirty =
    name !== (course.name ?? '') ||
    capacity !== (course.capacity?.toString() ?? '') ||
    price !== (course.price ? String(moneyValue(course.price)) : '') ||
    teachingMode !== (course.teachingMode ?? '') ||
    area !== (course.area ?? '') ||
    schedule !== (course.schedule ?? '') ||
    durationMonths !== (course.durationMonths?.toString() ?? '') ||
    durationHours !== (course.durationHours?.toString() ?? '') ||
    registrationStart !== isoToDatetimeLocal(course.registrationStart) ||
    registrationEnd !== isoToDatetimeLocal(course.registrationEnd) ||
    awardedTitle !== (course.awardedTitle ?? '') ||
    audienceAndOutcomes !== (course.audienceAndOutcomes ?? '') ||
    admissionRequirements !== (course.admissionRequirements ?? '');
  const { requestNavigation, guardDialog } = useUnsavedChangesGuard(dirty);

  async function handleGuardar() {
    const found = {
      ...validateCourseBasics({ name, capacity, price }),
      ...validateCourseDetail({ durationMonths, durationHours, registrationStart, registrationEnd }),
    };
    if (course.teachingMode && !teachingMode) {
      found.teachingMode = 'No se puede quitar la modalidad una vez definida: elegí otra.';
    }
    setErrors(found);
    setSubmitError(null);
    if (countErrors(found) > 0) return;
    try {
      await updateCourse.mutateAsync(toCoursePayload({
        name,
        capacity,
        price,
        teachingMode,
        area,
        schedule,
        durationMonths,
        durationHours,
        registrationStart,
        registrationEnd,
        awardedTitle,
        audienceAndOutcomes,
        admissionRequirements,
      }, course.price?.currency));
      toast.success('Datos actualizados');
      navigate(paths.courseDetail(id));
    } catch (err) {
      const failure = describeSaveError(err, 'No se pudo guardar los cambios. Intentá de nuevo.');
      if (failure.field === 'registrationEnd') setErrors({ registrationEnd: failure.message });
      else setSubmitError(failure.message);
    }
  }

  return (
    <PageContainer
      back={{ to: paths.courseDetail(id), label: course.name ?? 'Curso' }}
      title="Editar datos"
    >
      <div className="flex flex-col gap-4">
        <Card className="flex flex-col gap-5 p-6">
          <FormField id="course-name" label="Nombre" error={errors.name}>
            <Input
              {...fieldProps('course-name', errors.name, true)}
              value={name}
              onChange={(e) => setName(e.target.value)}
            />
          </FormField>

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <FormField id="course-capacity" label="Cupo" error={errors.capacity}>
              <Input
                {...fieldProps('course-capacity', errors.capacity, true)}
                type="number"
                min={1}
                value={capacity}
                onChange={(e) => setCapacity(e.target.value)}
              />
            </FormField>
            <FormField id="course-price" label="Cuota mensual" error={errors.price}>
              <Input
                {...fieldProps('course-price', errors.price, true)}
                type="number"
                min={0}
                step={0.01}
                value={price}
                onChange={(e) => setPrice(e.target.value)}
              />
            </FormField>
          </div>

          <SelectField
            id="course-teaching-mode"
            label="Modalidad"
            error={errors.teachingMode}
            value={teachingMode}
            onChange={setTeachingMode}
            options={TEACHING_MODE_OPTIONS}
          />

          <SelectField
            id="course-area"
            label="Categoría"
            value={area}
            onChange={setArea}
            options={CATEGORY_OPTIONS}
          />

          <FormField id="course-schedule" label="Horario" optional>
            <Input id="course-schedule" value={schedule} onChange={(e) => setSchedule(e.target.value)} />
          </FormField>

          <FormField id="course-duration" label="Duración (meses)" error={errors.durationMonths}>
            <Input
              {...fieldProps('course-duration', errors.durationMonths, true)}
              type="number"
              min={1}
              value={durationMonths}
              onChange={(e) => setDurationMonths(e.target.value)}
            />
          </FormField>

          <FormField
            id="course-hours"
            label="Carga horaria (horas)"
            optional
            hint="Total de horas del curso, en números enteros."
            error={errors.durationHours}
          >
            <Input
              {...fieldProps('course-hours', errors.durationHours, false)}
              type="number"
              min={1}
              step={1}
              value={durationHours}
              onChange={(e) => setDurationHours(e.target.value)}
            />
          </FormField>

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <FormField id="course-registration-start" label="Inicio de inscripción" optional>
              <Input
                id="course-registration-start"
                type="datetime-local"
                value={registrationStart}
                onChange={(e) => setRegistrationStart(e.target.value)}
              />
            </FormField>
            <FormField id="course-registration-end" label="Cierre de inscripción" optional error={errors.registrationEnd}>
              <Input
                {...fieldProps('course-registration-end', errors.registrationEnd)}
                type="datetime-local"
                value={registrationEnd}
                onChange={(e) => setRegistrationEnd(e.target.value)}
              />
            </FormField>
          </div>

          <FormField id="course-awarded-title" label="Título que otorga" optional>
            <Input
              id="course-awarded-title"
              maxLength={200}
              value={awardedTitle}
              onChange={(e) => setAwardedTitle(e.target.value)}
            />
          </FormField>

          <FormField id="course-audience" label="A quién va dirigido y qué se aprende" optional>
            <Textarea
              id="course-audience"
              rows={4}
              maxLength={5000}
              value={audienceAndOutcomes}
              onChange={(e) => setAudienceAndOutcomes(e.target.value)}
            />
          </FormField>

          <FormField id="course-admission" label="Requisitos de admisión" optional>
            <Textarea
              id="course-admission"
              rows={3}
              maxLength={5000}
              value={admissionRequirements}
              onChange={(e) => setAdmissionRequirements(e.target.value)}
            />
          </FormField>

          {countErrors(errors) > 0 && (
            <FieldError className="text-size-13">
              {invalidFieldsSummary(errors)}
            </FieldError>
          )}
          {submitError && (
            <FieldError className="text-size-13">
              {submitError}
            </FieldError>
          )}

          <div className="flex items-center justify-between">
            <Button
              variant="outline"
              onClick={() => requestNavigation(paths.courseDetail(id))}
            >
              Cancelar
            </Button>
            <Button variant="primary" loading={updateCourse.isPending} onClick={handleGuardar}>
              Guardar cambios
            </Button>
          </div>
        </Card>
        {guardDialog}
      </div>
    </PageContainer>
  );
}
