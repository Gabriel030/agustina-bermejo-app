import { useMemo, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { Lock } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { PageContainer } from '@/components/PageContainer';
import { Skeleton } from '@/components/Skeleton';
import { Stepper } from '@/components/Stepper';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { useEvaluationSchemes } from '@/features/evaluation';
import { EvaluationSchemeStep } from '@/features/academic-structure/components/evaluation-assignment/EvaluationSchemeStep';
import { EvaluationAssignmentReviewStep } from '@/features/academic-structure/components/evaluation-assignment/EvaluationAssignmentReviewStep';
import { EvaluationAssignmentResultStep } from '@/features/academic-structure/components/evaluation-assignment/EvaluationAssignmentResultStep';
import {
  ASSIGN_SUBJECT_EVALUATION_SCHEME_PERMISSION,
  parseSelectedSubjectIds,
  serializeSelectedSubjectIds,
} from '@/features/academic-structure/lib/subjectEvaluationAssignment';

const GESTION_ACADEMICA_PATH = '/administrativo/gestion-academica';

const STEP = {
  SCHEME: 'scheme',
  REVIEW: 'review',
  RESULT: 'result',
};

const STEPS = [
  { key: STEP.SCHEME, label: 'Esquema' },
  { key: STEP.REVIEW, label: 'Confirmar' },
  { key: STEP.RESULT, label: 'Resultado' },
];

function bankPathWithSelection(subjectIds) {
  return subjectIds.length ? `${GESTION_ACADEMICA_PATH}?seleccion=${serializeSelectedSubjectIds(subjectIds)}` : GESTION_ACADEMICA_PATH;
}

function AssignmentFrame({ step, children }) {
  return (
    <PageContainer
      title="Asignar evaluación"
      description="Elegí el esquema que van a tener las materias seleccionadas. Las comisiones lo heredan."
      breadcrumb={[{ label: 'Gestión académica', to: GESTION_ACADEMICA_PATH }, { label: 'Asignar evaluación' }]}
    >
      {step && <Stepper compact pasos={STEPS} pasoActual={step} />}
      <div className="flex flex-col gap-4">{children}</div>
    </PageContainer>
  );
}

function ForbiddenAssignment() {
  return (
    <Card className="flex flex-col p-4">
      <EmptyState
        variant="forbidden"
        icon={Lock}
        title="No tenés permiso para asignar evaluación"
        description="Solo Dirección y Administración definen la evaluación de las materias."
        action={
          <Button asChild variant="outline">
            <Link to={GESTION_ACADEMICA_PATH}>Volver a Gestión académica</Link>
          </Button>
        }
      />
    </Card>
  );
}

function NoSubjectsSelected() {
  return (
    <Card className="flex flex-col p-4">
      <EmptyState
        title="No elegiste materias"
        description="Elegí materias en el banco para asignarles una evaluación."
        action={
          <Button asChild variant="outline">
            <Link to={GESTION_ACADEMICA_PATH}>Ir al banco de materias</Link>
          </Button>
        }
      />
    </Card>
  );
}

export function AdministrativoEvaluationAssignment() {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const subjectIds = useMemo(() => parseSelectedSubjectIds(searchParams.get('seleccion')), [searchParams]);
  const { permissionCodes, isLoading: arePermissionsLoading } = useMyPermissions();
  const schemes = useEvaluationSchemes();
  const [step, setStep] = useState(STEP.SCHEME);
  const [scheme, setScheme] = useState(null);
  const [outcome, setOutcome] = useState(null);

  const schemeById = useMemo(() => Object.fromEntries((schemes.data ?? []).map((option) => [option.id, option])), [schemes.data]);

  if (arePermissionsLoading || schemes.isLoading) {
    return (
      <AssignmentFrame>
        <Skeleton className="h-64" />
      </AssignmentFrame>
    );
  }

  if (!permissionCodes?.has(ASSIGN_SUBJECT_EVALUATION_SCHEME_PERMISSION)) {
    return (
      <AssignmentFrame>
        <ForbiddenAssignment />
      </AssignmentFrame>
    );
  }

  if (!subjectIds.length) {
    return (
      <AssignmentFrame>
        <NoSubjectsSelected />
      </AssignmentFrame>
    );
  }

  function leaveToBank() {
    navigate(bankPathWithSelection(subjectIds));
  }

  function finishAssignment() {
    navigate(GESTION_ACADEMICA_PATH);
  }

  function handleAssigned(result) {
    setOutcome(result);
    setStep(STEP.RESULT);
  }

  return (
    <AssignmentFrame step={step}>
      {step === STEP.SCHEME && (
        <EvaluationSchemeStep
          subjectCount={subjectIds.length}
          schemes={schemes.data ?? []}
          scheme={scheme}
          onSchemeChange={setScheme}
          onCancel={leaveToBank}
          onReview={() => setStep(STEP.REVIEW)}
        />
      )}
      {step === STEP.REVIEW && (
        <EvaluationAssignmentReviewStep
          subjectIds={subjectIds}
          evaluationSchemeId={scheme.id}
          nextScheme={scheme}
          schemeById={schemeById}
          onBack={() => setStep(STEP.SCHEME)}
          onAssigned={handleAssigned}
        />
      )}
      {step === STEP.RESULT && <EvaluationAssignmentResultStep outcome={outcome} scheme={scheme} onFinish={finishAssignment} />}
    </AssignmentFrame>
  );
}
