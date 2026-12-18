import { ColumnFilter } from '@/components/table/ColumnFilter';
import { ROLE_FILTER_OPTIONS } from '@/features/permissions/lib/permissionGrid';

export function RolePermissionFilter({ role, selected, onChange, triggerLabel }) {
  return <ColumnFilter label={role.label} options={ROLE_FILTER_OPTIONS} selected={selected} onChange={onChange} triggerLabel={triggerLabel} />;
}
