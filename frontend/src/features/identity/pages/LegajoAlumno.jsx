import { useState } from 'react';
import { useActiveRole } from '@/hooks/useActiveRole';
import { useCan } from '@/hooks/useCan';
import { Link, useParams, useSearchParams } from 'react-router-dom';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { Tabs, TabsList, TabsTrigger, TabsContent } from '@/components/ui/tabs';
import { Skeleton } from '@/components/Skeleton';
import { LoadErrorState } from '@/components/LoadErrorState';
import { useAuth } from '@/context/AuthContext';
import { useLegajoAlumno } from '@/features/identity/hooks/useLegajoAlumno';
import { describeError } from '@/api/describeError';
import { useWithdrawStudent, useReactivateStudent, useResetStudentPassword, useResendStudentVerification } from '@/features/identity/hooks/useAccionesLegajo';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { toast } from '@/components/ui/toast-store';
import { ModalMotivo } from '@/components/ModalMotivo';
import { DarDeBajaModal } from '@/features/identity/components/DarDeBajaModal';
import { AccountStatusPill } from '@/features/identity/components/AccountStatusPill';
import { awaitsInvitation } from '@/features/identity/lib/accountStatus';
import { ResetPasswordModal } from '@/features/identity/components/ResetPasswordModal';
import { DatosPersonalesTab } from './tabs/DatosPersonalesTab';
import { PersonPasskeysSection } from '@/features/identity/components/passkeys/PersonPasskeysSection';
import { AcademicoTab } from './tabs/AcademicoTab';
import { EvaluacionTab } from './tabs/EvaluacionTab';
import { FinancieroTab } from './tabs/FinancieroTab';
import { PaidExternallyPill } from '@/features/identity/components/MirrorExternalPayerCard';
import { useMyModules } from '@/hooks/useMyModules';
import { PlanDeEstudioTab } from './tabs/PlanDeEstudioTab';

const ESTADO_STATUS_BADGE = {
  ACTIVE: { label: 'Activo', tone: 'success' },
  DELETED: { label: 'Dado de baja', tone: 'danger' },
};

export function LegajoAlumno() {
  const { id } = useParams();
  const [searchParams] = useSearchParams();
  const { usuario } = useAuth();
  const { data: legajo, isLoading, isError, error, refetch } = useLegajoAlumno(id);

  const [bajaOpen, setBajaOpen] = useState(false);
  const [resetOpen, setResetOpen] = useState(false);
  const [reactivarOpen, setReactivarOpen] = useState(false);
  const [activeTab, setActiveTab] = useState(['financiero', 'academico', 'plan-de-estudio'].includes(searchParams.get('view')) ? searchParams.get('view') : 'datos-personales');
  const [enrollmentKey, setEnrollmentKey] = useState(null);
  const { billingEnabled } = useMyModules();
  const managesMirrorPayer = useCan('billing.manage_mirror_external_payer');
  const financialTabVisible = billingEnabled || managesMirrorPayer;
  const markStatusVisible = useCan('billing.read_mirror_external_payer_status');
  const shownTab = activeTab === 'financiero' && !financialTabVisible ? 'datos-personales' : activeTab;
  const [sectionEnrollmentId, setSectionEnrollmentId] = useState(null);

  function handleEnrollmentChange(key) {
    setEnrollmentKey(key);
    setSectionEnrollmentId(null);
  }

  function handleViewGrades(key, sectionId) {
    setEnrollmentKey(key);
    setSectionEnrollmentId(sectionId);
    setActiveTab('evaluacion');
  }

  const [withdrawError, setWithdrawError] = useState(null);
  const withdrawMutation = useWithdrawStudent(id);
  const reactivateMutation = useReactivateStudent(id);
  const resetMutation = useResetStudentPassword(id);
  const verificationMutation = useResendStudentVerification();

  const { roleBase: rolBase } = useActiveRole();
  const canResetPassword = useCan('identity.reset_student_password');
  const canJustifyAbsences = useCan('attendance.justify');
  const puedeAccionar = canResetPassword && rolBase !== 'director';
  const canJustify = canJustifyAbsences && rolBase !== 'director';
  const canWithdrawStudent = useCan('identity.withdraw_student');
  const canReactivateStudent = useCan('identity.reactivate_student');
  const puededarDeBaja = canWithdrawStudent && legajo?.status !== 'DELETED';

  const puedeReactivar = canReactivateStudent && legajo?.status === 'DELETED';

  async function confirmarReactivar(reason) {
    try {
      await reactivateMutation.mutateAsync(reason);
      setReactivarOpen(false);
      toast.success('Alumno reactivado');
    } catch (error) {
      toast.error(describeError(error).message);
      return false;
    }
    return true;
  }

  const absences = {
    studentName: legajo ? `${legajo.nombre} ${legajo.apellido}` : '',
    canJustify,
    authorName: [usuario?.nombre, usuario?.apellido].filter(Boolean).join(' '),
    roleBase: rolBase,
  };

  const badge = ESTADO_STATUS_BADGE[legajo?.status];
  const isReady = !!legajo && !isLoading && !isError;

  return (
    <PageContainer
      title={isReady ? `${legajo.apellido}, ${legajo.nombre}` : 'Legajo del alumno'}
      description={
        isReady ? (
          <span className="flex flex-wrap items-center gap-x-3 gap-y-1.5">
            {legajo.dni && <span>DNI {legajo.dni}</span>}
            {legajo.legacyFile && <span>Legajo anterior {legajo.legacyFile}</span>}
            {badge && <StatusPill tone={badge.tone}>{badge.label}</StatusPill>}
            {legajo.status !== 'DELETED' && <AccountStatusPill status={legajo.accountStatus} />}
            {legajo.minor && <StatusPill tone="accent">Menor de edad</StatusPill>}
            <PaidExternallyPill studentId={id} enabled={markStatusVisible} />
          </span>
        ) : undefined
      }
      action={
        isReady && legajo.status !== 'DELETED' ? (
          <Button asChild variant="primary">
            <Link to={`/alumnos/${id}/inscribir`}>Inscribir</Link>
          </Button>
        ) : undefined
      }
    >
      <div className="flex flex-col gap-4">
        <Card className="flex flex-col gap-4 p-5">
          {isLoading ? (
            <Skeleton className="h-10 w-64" />
          ) : isError ? (
            <LoadErrorState error={error} onRetry={refetch} resource="el legajo" bare />
          ) : null}

          {!isError && (
          <Tabs value={shownTab} onValueChange={setActiveTab}>
            <TabsList variant="line">
              <TabsTrigger value="datos-personales">
                Datos personales
              </TabsTrigger>
              <TabsTrigger value="academico">
                Académico
              </TabsTrigger>
              <TabsTrigger value="evaluacion">
                Evaluación
              </TabsTrigger>
              <TabsTrigger value="plan-de-estudio">
                Plan de estudio
              </TabsTrigger>
              {financialTabVisible && (
                <TabsTrigger value="financiero">
                  Financiero
                </TabsTrigger>
              )}
            </TabsList>

            <TabsContent value="datos-personales" className="mt-4">
              <DatosPersonalesTab
                legajo={legajo}
                puedeAccionar={puedeAccionar}
                puedeDarDeBaja={puededarDeBaja}
                puedeReactivar={puedeReactivar}
                puedeEditar={puededarDeBaja}
                onReactivar={() => setReactivarOpen(true)}
                onReset={() => setResetOpen(true)}
                onResendVerification={() => verificationMutation.mutate(id)}
                resendingVerification={verificationMutation.isPending}
                onBaja={() => setBajaOpen(true)}
              />
              {legajo && <PersonPasskeysSection ownerPath={`/students/${id}`} personName={`${legajo.nombre} ${legajo.apellido}`} framed />}
            </TabsContent>
            <TabsContent value="academico" className="mt-4">
              <AcademicoTab
                studentId={id}
                enrollmentKey={enrollmentKey}
                onEnrollmentChange={handleEnrollmentChange}
                onViewGrades={handleViewGrades}
                onViewPayments={billingEnabled ? () => setActiveTab('financiero') : undefined}
                absences={absences}
              />
            </TabsContent>
            <TabsContent value="evaluacion" className="mt-4">
              <EvaluacionTab
                studentId={id}
                enrollmentKey={enrollmentKey}
                onEnrollmentChange={handleEnrollmentChange}
                sectionEnrollmentId={sectionEnrollmentId}
                onSectionChange={setSectionEnrollmentId}
              />
            </TabsContent>
            <TabsContent value="plan-de-estudio" className="mt-4">
              <PlanDeEstudioTab
                studentId={id}
                enrollmentKey={enrollmentKey}
                onEnrollmentChange={handleEnrollmentChange}
                onViewGrades={handleViewGrades}
              />
            </TabsContent>
            {financialTabVisible && (
              <TabsContent value="financiero" className="mt-4">
                <FinancieroTab studentId={id} student={legajo} puedeHabilitar={managesMirrorPayer} roleBase={rolBase} />
              </TabsContent>
            )}
          </Tabs>
          )}
        </Card>
      </div>

      <DarDeBajaModal
        open={bajaOpen}
        onClose={() => {
          setBajaOpen(false);
          setWithdrawError(null);
        }}
        onConfirmar={(data) => {
          setWithdrawError(null);
          withdrawMutation.mutate(data, {
            onSuccess: () => setBajaOpen(false),
            onError: (error) => setWithdrawError(describeError(error).message),
          });
        }}
        isPending={withdrawMutation.isPending}
        error={withdrawError}
      />

      <ModalMotivo
        open={reactivarOpen}
        onClose={() => setReactivarOpen(false)}
        onConfirmar={confirmarReactivar}
        confirmando={reactivateMutation.isPending}
        requerido
        minLength={10}
        showCounter
        titulo="Reactivar alumno"
        descripcion="El alumno vuelve a poder ingresar y conserva su historia académica. Las inscripciones a carreras finalizadas o dadas de baja no se reactivan. Dejá el motivo: queda registrado."
        placeholder="Motivo de la reactivación"
        confirmarLabel="Reactivar"
        mensajeRequerido="El motivo de la reactivación es obligatorio."
      />

      <ResetPasswordModal
        open={resetOpen}
        onClose={() => setResetOpen(false)}
        email={legajo?.email}
        invitation={awaitsInvitation(legajo)}
        onConfirmar={() => resetMutation.mutateAsync()}
        isPending={resetMutation.isPending}
      />
    </PageContainer>
  );
}
