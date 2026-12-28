import ConfirmActionDialog from '@/components/ConfirmActionDialog';

export function RetireGradingRuleSetDialog({ ruleSet, pending, onCancel, onConfirm }) {
  return (
    <ConfirmActionDialog
      open
      onOpenChange={(open) => {
        if (!open) onCancel();
      }}
      title={`¿Dar de baja «${ruleSet.name}»?`}
      description="Deja de poder asignarse a materias nuevas. Los cierres confirmados no cambian."
      confirmLabel="Dar de baja"
      pending={pending}
      onConfirm={() => onConfirm(ruleSet)}
    />
  );
}
