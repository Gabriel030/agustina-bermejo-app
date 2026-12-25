import { useLocation, useNavigate, useParams } from 'react-router-dom';
import { describeError } from '@/api/describeError';
import { LoadErrorState } from '@/components/LoadErrorState';
import { PageContainer } from '@/components/PageContainer';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { toast } from '@/components/ui/toast-store';
import { GradingRuleSetEditorForm } from '@/features/evaluation/components/GradingRuleSetEditorForm';
import { GradingRuleSetManageDenied } from '@/features/evaluation/components/GradingRuleSetManageDenied';
import { useCopyGradingRuleSet, useGradingRuleSet } from '@/features/evaluation/hooks/useGradingRuleSets';
import { gradingRuleSetsPathOf } from '@/features/evaluation/lib/gradingRuleSetPaths';
import { MANAGE_GRADING_RULES_PERMISSION } from '@/features/evaluation/lib/gradingRulePermissions';
import { useMyPermissions } from '@/hooks/useMyPermissions';

const FORBIDDEN_STATUS = 403;

function EditorSkeleton() {
  return (
    <PageContainer title="Editar conjunto">
      <div className="flex flex-col gap-3">
        <Skeleton className="h-24 w-full" />
        <Skeleton className="h-64 w-full" />
      </div>
    </PageContainer>
  );
}

export function GradingRuleSetEditorPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const listPath = gradingRuleSetsPathOf(useLocation().pathname);
  const ruleSetId = Number(id);
  const { permissionCodes, isLoading: permissionsLoading } = useMyPermissions();
  const canManage = permissionCodes?.has(MANAGE_GRADING_RULES_PERMISSION) ?? false;
  const detailQuery = useGradingRuleSet(ruleSetId, canManage);
  const copyMutation = useCopyGradingRuleSet();

  if (permissionsLoading) return <EditorSkeleton />;
  if (!canManage) {
    return (
      <PageContainer title="Editar conjunto">
        <GradingRuleSetManageDenied action={<Button type="button" variant="outline" className="min-h-11 md:min-h-8" onClick={() => navigate(listPath)}>Volver al listado</Button>} />
      </PageContainer>
    );
  }
  if (detailQuery.isPending) return <EditorSkeleton />;
  if (detailQuery.error?.status === FORBIDDEN_STATUS) {
    return (
      <PageContainer title="Editar conjunto">
        <GradingRuleSetManageDenied action={<Button type="button" variant="outline" className="min-h-11 md:min-h-8" onClick={() => navigate(listPath)}>Volver al listado</Button>} />
      </PageContainer>
    );
  }
  if (detailQuery.isError) {
    return (
      <PageContainer title="Editar conjunto">
        <LoadErrorState error={detailQuery.error} onRetry={detailQuery.refetch} resource="el conjunto" backTo={listPath} backLabel="Volver al listado" />
      </PageContainer>
    );
  }

  const detail = detailQuery.data;

  function copyAndEdit() {
    copyMutation.mutate(detail.id, {
      onSuccess: (copied) => navigate(`${listPath}/${copied.id}`, { replace: true }),
      onError: (error) => toast.error(describeError(error).message),
    });
  }

  return (
    <GradingRuleSetEditorForm
      key={detail.id}
      detail={detail}
      reloadDetail={() => detailQuery.refetch()}
      readOnly={detail.status === 'RETIRED'}
      onCopy={copyAndEdit}
      onBack={() => navigate(listPath)}
    />
  );
}

