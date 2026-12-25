import { useEffect, useRef } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { LoadErrorState } from '@/components/LoadErrorState';
import { PageContainer } from '@/components/PageContainer';
import { Skeleton } from '@/components/Skeleton';
import { GradingRuleSetManageDenied } from '@/features/evaluation/components/GradingRuleSetManageDenied';
import { gradingRuleSetsPathOf } from '@/features/evaluation/lib/gradingRuleSetPaths';
import { useCreateGradingRuleSet } from '@/features/evaluation/hooks/useGradingRuleSets';
import { MANAGE_GRADING_RULES_PERMISSION } from '@/features/evaluation/lib/gradingRulePermissions';
import { useMyPermissions } from '@/hooks/useMyPermissions';

const TEMPLATE_COPY_NAME = 'Copia de la plantilla por defecto';

export function GradingRuleSetNewPage() {
  const navigate = useNavigate();
  const listPath = gradingRuleSetsPathOf(useLocation().pathname);
  const { permissionCodes, isLoading: permissionsLoading } = useMyPermissions();
  const canManage = permissionCodes?.has(MANAGE_GRADING_RULES_PERMISSION) ?? false;
  const createMutation = useCreateGradingRuleSet();
  const startedRef = useRef(false);
  const { mutate } = createMutation;

  function createFromTemplate() {
    mutate(
      { name: TEMPLATE_COPY_NAME, fromSystemDefault: true },
      { onSuccess: (detail) => navigate(`${listPath}/${detail.id}`, { replace: true }) },
    );
  }

  useEffect(() => {
    if (!canManage || startedRef.current) return;
    startedRef.current = true;
    createFromTemplate();
  });

  if (permissionsLoading) return <PageContainer title="Nuevo conjunto"><Skeleton className="h-40 w-full" /></PageContainer>;
  if (!canManage) {
    return (
      <PageContainer title="Nuevo conjunto">
        <GradingRuleSetManageDenied />
      </PageContainer>
    );
  }
  if (createMutation.isError) {
    return (
      <PageContainer title="Nuevo conjunto">
        <LoadErrorState error={createMutation.error} onRetry={createFromTemplate} resource="el nuevo conjunto" backTo={listPath} backLabel="Volver al listado" />
      </PageContainer>
    );
  }
  return (
    <PageContainer title="Nuevo conjunto" description="Estamos armando el borrador a partir de la plantilla del sistema.">
      <Skeleton className="h-64 w-full" />
    </PageContainer>
  );
}
