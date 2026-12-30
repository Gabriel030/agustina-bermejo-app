import { useMemo, useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { Lock } from 'lucide-react';
import { DisabledReason } from '@/components/DisabledReason';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { PageContainer } from '@/components/PageContainer';
import { Button } from '@/components/ui/button';
import { toast } from '@/components/ui/toast-store';
import { DataTable } from '@/components/table/DataTable';
import { describeError } from '@/api/describeError';
import { buildGradingRuleSetColumns } from '@/features/evaluation/components/gradingRuleSetColumns';
import { gradingRuleSetsPathOf } from '@/features/evaluation/lib/gradingRuleSetPaths';
import { RetireGradingRuleSetDialog } from '@/features/evaluation/components/RetireGradingRuleSetDialog';
import { useCopyGradingRuleSet, useGradingRuleSets, useRetireGradingRuleSet } from '@/features/evaluation/hooks/useGradingRuleSets';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { MANAGE_GRADING_RULES_PERMISSION } from '@/features/evaluation/lib/gradingRulePermissions';

const PAGE_DESCRIPTION = 'Conjuntos de reglas que dicen cómo queda un alumno en una materia.';
const MANAGE_REASON = 'Solo el Director y el Subdirector pueden armar reglas.';
const FORBIDDEN_STATUS = 403;

function LockedListState() {
  return (
    <EmptyState
      icon={Lock}
      title="No tenés acceso a esta pantalla"
      description="Las reglas de aprobación las administran el Director y el Subdirector."
    />
  );
}

export function GradingRuleSetListPage() {
  const navigate = useNavigate();
  const listPath = gradingRuleSetsPathOf(useLocation().pathname);
  const { permissionCodes, isLoading: permissionsLoading } = useMyPermissions();
  const canManage = permissionCodes?.has(MANAGE_GRADING_RULES_PERMISSION) ?? false;
  const listQuery = useGradingRuleSets();
  const copyMutation = useCopyGradingRuleSet();
  const retireMutation = useRetireGradingRuleSet();
  const [retiring, setRetiring] = useState(null);

  const columns = useMemo(
    () =>
      buildGradingRuleSetColumns({
        canManage,
        onEdit: (ruleSet) => navigate(`${listPath}/${ruleSet.id}`),
        onCopy: (ruleSet) => {
          if (ruleSet.systemDefault) return navigate(`${listPath}/nuevo`);
          return copyMutation.mutate(ruleSet.id, {
            onSuccess: (copied) => navigate(`${listPath}/${copied.id}`),
            onError: (error) => toast.error(describeError(error).message),
          });
        },
        onRetire: setRetiring,
      }),
    [canManage, copyMutation, listPath, navigate],
  );

  function confirmRetire(ruleSet) {
    retireMutation.mutate(ruleSet.id, {
      onSuccess: () => {
        setRetiring(null);
        toast.success(`«${ruleSet.name}» quedó dado de baja.`);
      },
      onError: (error) => {
        setRetiring(null);
        toast.error(describeError(error).message);
      },
    });
  }

  const action = (
    <div className="flex flex-wrap gap-2">
      <Button type="button" variant="outline" className="min-h-11 md:min-h-8" onClick={() => navigate(`${listPath}/probar`)}>
        Probar reglas
      </Button>
      <DisabledReason reason={canManage ? null : MANAGE_REASON}>
        <Button type="button" variant="primary" className="min-h-11 md:min-h-8" disabled={!canManage} onClick={() => navigate(`${listPath}/nuevo`)}>
          Nuevo conjunto
        </Button>
      </DisabledReason>
    </div>
  );

  if (permissionsLoading) return <PageContainer title="Reglas de aprobación" description={PAGE_DESCRIPTION}><Skeleton className="h-40 w-full" /></PageContainer>;
  if (listQuery.error?.status === FORBIDDEN_STATUS) {
    return (
      <PageContainer title="Reglas de aprobación" description={PAGE_DESCRIPTION}>
        <LockedListState />
      </PageContainer>
    );
  }
  if (listQuery.isError) {
    return (
      <PageContainer title="Reglas de aprobación" description={PAGE_DESCRIPTION} action={action}>
        <LoadErrorState error={listQuery.error} onRetry={listQuery.refetch} resource="los conjuntos de reglas" />
      </PageContainer>
    );
  }

  const ruleSets = listQuery.data ?? [];
  const onlySystemTemplate = ruleSets.every((ruleSet) => ruleSet.systemDefault);

  return (
    <PageContainer title="Reglas de aprobación" description={PAGE_DESCRIPTION} action={action}>
      <div className="flex flex-col gap-4">
        <DataTable
          compact
          columns={columns}
          data={ruleSets}
          onRowClick={(ruleSet) => navigate(`${listPath}/${ruleSet.id}`)}
          isRowClickable={(ruleSet) => canManage && !ruleSet.systemDefault}
          getRowId={(ruleSet) => String(ruleSet.id)}
          minWidth={640}
          isLoading={listQuery.isPending}
          caption="Conjuntos de reglas de aprobación"
          emptyState={<EmptyState title="No hay conjuntos de reglas" description="Creá el primero con «Nuevo conjunto»." />}
        />
        {onlySystemTemplate && (
          <EmptyState
            title="Todavía no armaste conjuntos propios"
            description="Hoy todas las materias usan la plantilla del sistema. Copiala para adaptarla o armá uno desde cero."
            action={
              canManage ? (
                <Button type="button" variant="primary" className="min-h-11 md:min-h-8" onClick={() => navigate(`${listPath}/nuevo`)}>
                  Nuevo conjunto
                </Button>
              ) : null
            }
          />
        )}
      </div>
      {retiring !== null && <RetireGradingRuleSetDialog ruleSet={retiring} pending={retireMutation.isPending} onCancel={() => setRetiring(null)} onConfirm={confirmRetire} />}
    </PageContainer>
  );
}
