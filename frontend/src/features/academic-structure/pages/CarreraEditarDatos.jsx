import { useState } from 'react';
import { FieldError } from '@/components/FieldError';
import { useParams, useNavigate } from 'react-router-dom';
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
import { useProgram, useUpdateProgram } from '@/features/academic-structure/hooks/usePrograms';
import { FormField, SelectField } from '@/features/academic-structure/components/FormField';
import { UsesCreditsField } from '@/features/academic-structure/components/UsesCreditsField';
import {
  countErrors,
  describeSaveError,
  fieldProps,
  invalidFieldsSummary,
  validateProgramFields,
} from '@/features/academic-structure/lib/offeringForm';
import { CATEGORY_OPTIONS, REQUIRED_CATEGORY_OPTIONS } from '@/features/academic-structure/lib/categoryOptions';
import { TEACHING_MODE_OPTIONS } from '@/lib/teachingMode';
import { useUnsavedChangesGuard } from '@/features/academic-structure/components/UnsavedChangesGuard';

const LEVEL_OPTIONS = [
  { value: '', label: 'Sin especificar' },
  { value: 'UNDERGRADUATE', label: 'Pregrado' },
  { value: 'BACHELOR', label: 'De grado' },
  { value: 'GRADUATE', label: 'Posgrado' },
  { value: 'EXTENSION', label: 'Extensión' },
  { value: 'DIPLOMA', label: 'Diplomatura' },
];

export function CarreraEditarDatos() {
  const { id } = useParams();
  const paths = offerPaths(useRoleBasePath());
  const { data: program, isError, error, refetch } = useProgram(id);

  if (program) return <CarreraEditarDatosForm key={program.id} id={id} program={program} />;

  if (isError) {
    return (
      <PageContainer>
        <LoadErrorState
          error={error}
          onRetry={refetch}
          resource="la carrera"
          backTo={paths.programsList}
          backLabel="carreras"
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

function CarreraEditarDatosForm({ id, program }) {
  const paths = offerPaths(useRoleBasePath());
  const navigate = useNavigate();
  const updateProgram = useUpdateProgram(id);

  const [name, setName] = useState(program.name ?? '');
  const [totalYears, setTotalYears] = useState(program.totalYears?.toString() ?? '');
  const [level, setLevel] = useState(program.level ?? '');
  const [teachingMode, setTeachingMode] = useState(program.teachingMode ?? '');
  const [area, setArea] = useState(program.area ?? '');
  const [usesCredits, setUsesCredits] = useState(program.usesCredits !== false);
  const [totalCreditsRequired, setTotalCreditsRequired] = useState(program.totalCreditsRequired?.toString() ?? '');
  const [totalHoursRequired, setTotalHoursRequired] = useState(program.totalHoursRequired?.toString() ?? '');
  const [awardedTitle, setAwardedTitle] = useState(program.awardedTitle ?? '');
  const [graduationProfile, setGraduationProfile] = useState(program.graduationProfile ?? '');
  const [admissionRequirements, setAdmissionRequirements] = useState(program.admissionRequirements ?? '');
  const [errors, setErrors] = useState({});
  const [submitError, setSubmitError] = useState(null);

  const dirty =
    name !== (program.name ?? '') ||
    totalYears !== (program.totalYears?.toString() ?? '') ||
    level !== (program.level ?? '') ||
    teachingMode !== (program.teachingMode ?? '') ||
    area !== (program.area ?? '') ||
    usesCredits !== (program.usesCredits !== false) ||
    totalCreditsRequired !== (program.totalCreditsRequired?.toString() ?? '') ||
    totalHoursRequired !== (program.totalHoursRequired?.toString() ?? '') ||
    awardedTitle !== (program.awardedTitle ?? '') ||
    graduationProfile !== (program.graduationProfile ?? '') ||
    admissionRequirements !== (program.admissionRequirements ?? '');
  const { requestNavigation, guardDialog } = useUnsavedChangesGuard(dirty);

  async function handleGuardar() {
    const found = validateProgramFields(
      { name, totalYears, totalCreditsRequired, totalHoursRequired },
      { requireCredits: false, usesCredits },
    );
    setErrors(found);
    setSubmitError(null);
    if (countErrors(found) > 0) return;
    try {
      await updateProgram.mutateAsync({
        name: name.trim(),
        totalYears: parseInt(totalYears),
        level: level || null,
        teachingMode: teachingMode || null,
        ...(area && { area }),
        usesCredits,
        ...(usesCredits && totalCreditsRequired && { totalCreditsRequired: parseInt(totalCreditsRequired) }),
        totalHoursRequired: totalHoursRequired ? parseInt(totalHoursRequired) : null,
        awardedTitle: awardedTitle.trim() || null,
        graduationProfile: graduationProfile.trim() || null,
        admissionRequirements: admissionRequirements.trim() || null,
      });
      toast.success('Datos actualizados');
      navigate(paths.programDetail(id));
    } catch (err) {
      setSubmitError(describeSaveError(err, 'No se pudieron guardar los cambios. Intentá de nuevo.').message);
    }
  }

  return (
    <PageContainer
      back={{ to: paths.programDetail(id), label: program.name ?? 'Carrera' }}
      title="Editar datos"
    >
      <div className="flex flex-col gap-4">
        <Card className="flex flex-col gap-5 p-6">
          <FormField id="program-name" label="Nombre" error={errors.name}>
            <Input
              {...fieldProps('program-name', errors.name, true)}
              value={name}
              onChange={(e) => setName(e.target.value)}
            />
          </FormField>

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <FormField id="program-years" label="Duración (años)" error={errors.totalYears}>
              <Input
                {...fieldProps('program-years', errors.totalYears, true)}
                type="number"
                min={1}
                max={10}
                value={totalYears}
                onChange={(e) => setTotalYears(e.target.value)}
              />
            </FormField>
            <UsesCreditsField value={usesCredits} onChange={setUsesCredits} />
            {usesCredits && (
              <FormField id="program-credits" label="Créditos requeridos" optional error={errors.totalCreditsRequired}>
                <Input
                  {...fieldProps('program-credits', errors.totalCreditsRequired)}
                  type="number"
                  min={0}
                  value={totalCreditsRequired}
                  onChange={(e) => setTotalCreditsRequired(e.target.value)}
                />
              </FormField>
            )}
          </div>

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <SelectField id="program-level" label="Nivel" value={level} onChange={setLevel} options={LEVEL_OPTIONS} />
            <SelectField
              id="program-teaching-mode"
              label="Modalidad"
              value={teachingMode}
              onChange={setTeachingMode}
              options={TEACHING_MODE_OPTIONS}
            />

            <SelectField
              id="program-area"
              label="Categoría"
              value={area}
              onChange={setArea}
              options={CATEGORY_OPTIONS}
            />
          </div>

          <FormField id="program-hours" label="Horas requeridas" optional error={errors.totalHoursRequired}>
            <Input
              {...fieldProps('program-hours', errors.totalHoursRequired)}
              type="number"
              min={0}
              value={totalHoursRequired}
              onChange={(e) => setTotalHoursRequired(e.target.value)}
            />
          </FormField>

          <FormField id="program-awarded-title" label="Título que otorga" optional>
            <Input
              id="program-awarded-title"
              maxLength={200}
              value={awardedTitle}
              onChange={(e) => setAwardedTitle(e.target.value)}
            />
          </FormField>

          <FormField id="program-profile" label="Perfil del egresado" optional>
            <Textarea
              id="program-profile"
              rows={4}
              value={graduationProfile}
              onChange={(e) => setGraduationProfile(e.target.value)}
            />
          </FormField>

          <FormField id="program-admission" label="Requisitos de admisión" optional>
            <Textarea
              id="program-admission"
              rows={3}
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
              onClick={() => requestNavigation(paths.programDetail(id))}
            >
              Cancelar
            </Button>
            <Button variant="primary" loading={updateProgram.isPending} onClick={handleGuardar}>
              Guardar cambios
            </Button>
          </div>
        </Card>
        {guardDialog}
      </div>
    </PageContainer>
  );
}
