import { useMemo, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { useActiveRole } from '@/hooks/useActiveRole';
import { useHelpTasks } from '@/features/help/hooks/useHelpTasks';
import {
  browsableTasks,
  groupBySection,
  isTaskForRole,
  searchTasks,
  tasksForRole,
} from '@/features/help/lib/helpTasks';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { canReadHelp } from '@/lib/helpAccess';
import { needsPermissions, screensGrantedBy } from '@/routes/permissionGating';

export function useHelpBrowser() {
  const { roleBase } = useActiveRole();
  const tasksQuery = useHelpTasks();
  const { permissionCodes } = useMyPermissions({ enabled: canReadHelp(roleBase) && !needsPermissions(roleBase) });
  const grantedScreens = useMemo(() => screensGrantedBy(permissionCodes), [permissionCodes]);
  const [searchParams, setSearchParams] = useSearchParams();
  const [query, setQuery] = useState('');
  const [showAllRolesChoice, setShowAllRoles] = useState(false);

  const sectionId = searchParams.get('seccion');
  const taskId = searchParams.get('tarea');
  const allowed = canReadHelp(roleBase);

  const selectedTask = useMemo(
    () => (taskId ? (tasksQuery.data ?? []).find((task) => task.id === taskId) ?? null : null),
    [tasksQuery.data, taskId],
  );
  const showAllRoles = showAllRolesChoice || (selectedTask !== null && !isTaskForRole(selectedTask, roleBase, grantedScreens));
  const visibleTasks = useMemo(
    () => browsableTasks(tasksForRole(tasksQuery.data ?? [], roleBase, showAllRoles, grantedScreens)),
    [tasksQuery.data, roleBase, showAllRoles, grantedScreens],
  );
  const sections = useMemo(() => groupBySection(visibleTasks), [visibleTasks]);
  const results = useMemo(() => searchTasks(visibleTasks, query), [visibleTasks, query]);

  const updateParams = (changes) => {
    const next = new URLSearchParams(searchParams);
    Object.entries(changes).forEach(([key, value]) => (value ? next.set(key, value) : next.delete(key)));
    setSearchParams(next);
  };

  const changeQuery = (value) => {
    setQuery(value);
    if (value.trim() !== '' && taskId) updateParams({ tarea: null });
  };

  return {
    allowed,
    isPending: tasksQuery.isPending,
    error: tasksQuery.error,
    retry: tasksQuery.refetch,
    query,
    setQuery: changeQuery,
    viewKey: `${sectionId ?? ''}|${selectedTask?.id ?? ''}`,
    showAllRoles,
    setShowAllRoles,
    searching: query.trim() !== '',
    results,
    sections,
    hasTasks: visibleTasks.length > 0,
    activeSection: sections.find((section) => section.id === sectionId && !section.underRedesign) ?? null,
    selectedTask,
    openSection: (id) => updateParams({ seccion: id, tarea: null }),
    closeSection: () => updateParams({ seccion: null, tarea: null }),
    openTask: (id) => updateParams({ tarea: id }),
    closeTask: () => {
      setShowAllRoles(showAllRoles);
      updateParams({ tarea: null });
    },
  };
}
