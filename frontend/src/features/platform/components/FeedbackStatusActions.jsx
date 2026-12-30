import { Button } from '@/components/ui/button';
import { FieldError } from '@/components/FieldError';
import { describeError } from '@/api/describeError';
import { useChangePlatformFeedbackStatus } from '@/features/platform/hooks/useChangePlatformFeedbackStatus';

const ACTIONS = {
  NEW: [],
  SEEN: [
    { label: 'Marcar como resuelto', target: 'RESOLVED', variant: 'primary' },
    { label: 'Marcar como nuevo', target: 'NEW', variant: 'outline' },
  ],
  RESOLVED: [{ label: 'Reabrir', target: 'SEEN', variant: 'outline' }],
};

export function FeedbackStatusActions({ feedbackId, status }) {
  const change = useChangePlatformFeedbackStatus(feedbackId);
  const actions = ACTIONS[status] ?? [];

  return (
    <div className="flex flex-col gap-2">
      <div className="flex flex-wrap gap-2">
        {actions.map((action) => (
          <Button
            key={action.target}
            type="button"
            variant={action.variant}
            loading={change.isPending && change.variables === action.target}
            disabled={change.isPending}
            className="min-h-11 md:min-h-8"
            onClick={() => change.mutate(action.target)}
          >
            {action.label}
          </Button>
        ))}
      </div>
      {change.isError && <FieldError>{describeError(change.error).message}</FieldError>}
    </div>
  );
}
