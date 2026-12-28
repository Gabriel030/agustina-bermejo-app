import { RoleShell } from '@/layouts/RoleShell';
import { menuItemsFor } from '@/routes/roleMenu';
import { visibleMenuItems } from '@/routes/menuAccess';
import { useNewFeedbackCount } from '@/features/platform';

const ITEMS = menuItemsFor('platform_admin');
const FEEDBACK_PATH = '/platform_admin/feedback';

export function PlatformLayout() {
  const { data: newFeedbackCount } = useNewFeedbackCount();
  const items = visibleMenuItems('platform_admin', ITEMS).map((item) => (item.to === FEEDBACK_PATH ? { ...item, count: newFeedbackCount } : item));
  return <RoleShell titulo="Plataforma" items={items} topNav showFeedbackTab={false} />;
}
