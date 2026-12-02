import { useState } from 'react';
import { ArrowLeft, CircleCheck } from 'lucide-react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { EmptyState } from '@/components/EmptyState';
import { GlassCard } from '@/components/GlassCard';
import { LoadErrorState } from '@/components/LoadErrorState';
import { PageContainer } from '@/components/PageContainer';
import { Skeleton } from '@/components/Skeleton';
import { Stepper } from '@/components/Stepper';
import { StickyActionBar } from '@/components/StickyActionBar';
import { Button } from '@/components/ui/button';
import { ExamBoardForm } from '../components/ExamBoardForm';
import { ExamBoardSummary } from '../components/ExamBoardSummary';
import { useCreateExamBoard, useExamBoardFormOptions } from '../hooks/useCreateExamBoard';
import {
  INITIAL_EXAM_BOARD_FORM,
  SUBJECT_KIND,
  canCreateExamBoard,
  examBoardCreationErrorMessage,
  examBoardPayload,
  examBoardSummaryRows,
  validateExamBoardForm,
} from '../lib/examBoardForm';

const MANAGE_PERMISSION = 'evaluation.manage_exam_boards';
const STEPS = [
  { key: 'changes', label: 'Cambios' },
  { key: 'confirm', label: 'Confirmar' },
];

function BackToBoards({ to }) {
  return (
    <Button asChild variant="text" className="min-h-11 w-fit px-0 md:min-h-8">
      <Link to={to}>
        <ArrowLeft aria-hidden="true" />
        Volver a Mesas de examen
      </Link>
    </Button>
  );
}

function FormSkeleton() {
  return (
    <div className="flex flex-col gap-3" role="status" aria-label="Cargando">
      <Skeleton className="h-12 w-full" />
      <Skeleton className="h-12 w-full" />
      <Skeleton className="h-12 w-full" />
    </div>
  );
}

function CreatedBoard({ boardsPath, createdId, onCreateAnother }) {
  return (
    <GlassCard className="flex flex-1 flex-col p-8 sm:p-12" role="status">
      <EmptyState
        icon={<CircleCheck aria-hidden="true" className="mx-auto size-8 text-success" />}
        title="Mesa creada"
        description="Ya aparece en Agendadas."
        action={
          <div className="flex flex-wrap justify-center gap-2">
            <Button asChild variant="primary" className="min-h-11 md:min-h-8">
              <Link to={`${boardsPath}?mesa=${createdId}`}>Ver la mesa</Link>
            </Button>
            <Button type="button" variant="outline" className="min-h-11 md:min-h-8" onClick={onCreateAnother}>
              Crear otro llamado
            </Button>
          </div>
        }
      />
    </GlassCard>
  );
}

export function NuevoLlamadoMesa({ role }) {
  const navigate = useNavigate();
  const { pathname } = useLocation();
  const boardsPath = `/${pathname.split('/')[1]}/mesas-de-examen`;
  const allowed = canCreateExamBoard(role);

  const [step, setStep] = useState('changes');
  const [values, setValues] = useState(INITIAL_EXAM_BOARD_FORM);
  const [showErrors, setShowErrors] = useState(false);
  const [creationError, setCreationError] = useState(null);
  const [createdId, setCreatedId] = useState(null);

  const options = useExamBoardFormOptions({ needsCourseSubjects: allowed && values.kind === SUBJECT_KIND.COURSE_SUBJECT });
  const create = useCreateExamBoard();
  const validation = validateExamBoardForm(values);
  const visibleErrors = showErrors ? validation.errors : {};

  if (!allowed) {
    return (
      <PageContainer>
        <BackToBoards to={boardsPath} />
        <PageContainer title="Nuevo llamado">
          <GlassCard className="flex flex-1 flex-col p-8 sm:p-12" role="note">
            <EmptyState
              icon="🔒"
              title="No tenés acceso a esta pantalla"
              description={`Pedile al Director que te habilite el permiso correspondiente (${MANAGE_PERMISSION}).`}
            />
          </GlassCard>
        </PageContainer>
      </PageContainer>
    );
  }

  function changeField(field, value) {
    setValues((current) => ({ ...current, [field]: value }));
    setCreationError(null);
  }

  function goToConfirmation() {
    setShowErrors(true);
    if (Object.keys(validation.errors).length > 0) return;
    setStep('confirm');
  }

  async function submit() {
    setCreationError(null);
    try {
      const board = await create.mutateAsync(examBoardPayload(values));
      setCreatedId(board.id);
    } catch (error) {
      setCreationError(examBoardCreationErrorMessage(error));
    }
  }

  function createAnother() {
    setValues(INITIAL_EXAM_BOARD_FORM);
    setShowErrors(false);
    setCreationError(null);
    setCreatedId(null);
    setStep('changes');
  }

  let content;
  if (createdId !== null) {
    content = <CreatedBoard boardsPath={boardsPath} createdId={createdId} onCreateAnother={createAnother} />;
  } else if (options.isLoading) {
    content = <FormSkeleton />;
  } else if (options.isError) {
    content = <LoadErrorState error={options.error} onRetry={options.refetch} resource="los datos para crear la mesa" distinguishForbidden />;
  } else {
    content = (
      <>
        <GlassCard className="p-4 sm:p-5">
          <Stepper pasos={STEPS} pasoActual={step} pasosVisitados={['changes', step]} onStepClick={(key) => !create.isPending && setStep(key)} />
        </GlassCard>
        {step === 'changes' ? (
          <>
            <ExamBoardForm values={values} onChange={changeField} errors={visibleErrors} warnings={validation.warnings} options={options} />
            <StickyActionBar summary="Paso 1 de 2" hint="Datos de la mesa">
              <Button type="button" variant="outline" className="min-h-11" onClick={() => navigate(boardsPath)}>
                Cancelar
              </Button>
              <Button type="button" variant="primary" className="min-h-11" onClick={goToConfirmation}>
                Siguiente
              </Button>
            </StickyActionBar>
          </>
        ) : (
          <>
            <ExamBoardSummary rows={examBoardSummaryRows(values, options)} errorMessage={creationError} />
            <StickyActionBar summary="Paso 2 de 2" hint="Revisá antes de crear">
              <Button type="button" variant="outline" className="min-h-11" disabled={create.isPending} onClick={() => setStep('changes')}>
                Volver
              </Button>
              <Button type="button" variant="primary" className="min-h-11" loading={create.isPending} onClick={submit}>
                Crear mesa
              </Button>
            </StickyActionBar>
          </>
        )}
      </>
    );
  }

  return (
    <PageContainer>
      <BackToBoards to={boardsPath} />
      <PageContainer title="Nuevo llamado">{content}</PageContainer>
    </PageContainer>
  );
}
