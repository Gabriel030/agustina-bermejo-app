import { createElement } from 'react';
import { Navigate, Route, Routes } from 'react-router-dom';
import { useAuth } from '@/context/AuthContext';
import { useActiveRole } from '@/hooks/useActiveRole';
import { homePathFor } from '@/lib/activeRole';
import { RoleSync } from '@/components/RoleSync';
import { RolePicker } from '@/pages/RolePicker';
import { ProtectedRoute } from '@/routes/ProtectedRoute';
import { LegacyStaffRedirect, StaffShell } from '@/routes/staffRoutes';
import { STAFF_ROLE_BASES, appPath, isCustomStaffRoleBase, isStaffRoleBase } from '@/lib/appPaths';
import { AnyAuthenticatedRoute } from '@/routes/AnyAuthenticatedRoute';
import { ROLE_CONFIG, roleConfigFor } from '@/routes/roleConfig';
import { firstRealPage, pageLabel } from '@/routes/menuAccess';
import { ModuleGate, SharedModuleGate } from '@/routes/ModuleGate';
import { PermissionGate } from '@/routes/PermissionGate';
import { ForeignStaffScreen } from '@/routes/ForeignStaffScreen';
import { PUBLIC_ROUTES, SHARED_ROUTES, foreignStaffRoutesFor, roleRoutesFor } from '@/routes/featureRoutes';
import { Card } from '@/components/Card';
import { OfflineState } from '@/pwa/OfflineState';
import { CargaInicial } from '@/pages/CargaInicial';
import { Placeholder } from '@/pages/Placeholder';
import { NotFound } from '@/pages/NotFound';
import { lazyPage } from '@/routes/lazyPage';
import { PublicLayout } from '@/layouts/PublicLayout';
import { useStartupPrefetch } from '@/routes/useStartupPrefetch';
import { DesignCatalog } from '@/pages/DesignCatalog';
import { GuardianGate } from '@/features/identity/legal/GuardianGate';
import { PasswordChangeGate } from '@/features/identity/components/PasswordChangeGate';
import { FirstLoginConsentGate } from '@/features/identity/consent/FirstLoginConsentGate';

const showCatalog = import.meta.env.DEV || import.meta.env.VITE_ENABLE_CATALOG === 'true';

const AutoservicioLayout = lazyPage(() => import('@/layouts/AutoservicioLayout'), 'AutoservicioLayout');

function layoutFor(role) {
  return (role && roleConfigFor(role)?.Layout) || AutoservicioLayout;
}

function SharedRoutesLayout() {
  const { roleBase } = useActiveRole();
  return createElement(layoutFor(roleBase));
}

function placeholderElement(role, page, pages) {
  const target = page === 'inicio' ? firstRealPage(role, pages) : null;
  if (target) return <Navigate to={appPath(role, target)} replace />;
  return <Placeholder titulo={pageLabel(page)} />;
}

function renderRoleRoutes(role, pages) {
  const routes = roleRoutesFor(role);
  const covered = new Set(routes.map((route) => route.path));
  return [
    ...routes.map(({ path, element }) => <Route key={path} path={path} element={<ModuleGate role={role} path={path}><PermissionGate role={role} path={path}>{element}</PermissionGate></ModuleGate>} />),
    ...pages
      .filter((page) => !covered.has(page))
      .map((page) => <Route key={page} path={page} element={placeholderElement(role, page, pages)} />),
  ];
}

const STAFF_PATHS = [...new Set(STAFF_ROLE_BASES.flatMap((role) => [...roleRoutesFor(role).map((route) => route.path), ...ROLE_CONFIG[role].pages]))];

function foreignElement(role, path) {
  if (foreignStaffRoutesFor(role, path).length === 0) return <Navigate to="/no-autorizado" replace />;
  return <ForeignStaffScreen role={role} path={path} />;
}

function renderStaffRoutes(role) {
  const own = isStaffRoleBase(role) ? renderRoleRoutes(role, roleConfigFor(role).pages) : [];
  const covered = new Set(own.map((route) => route.key));
  return [
    ...own,
    ...STAFF_PATHS.filter((path) => !covered.has(path)).map((path) => <Route key={path} path={path} element={foreignElement(role, path)} />),
  ];
}

function OfflineShellRoutes({ retry }) {
  const { roleBase: role } = useActiveRole();
  return (
    <Routes>
      <Route element={createElement(layoutFor(role))}>
        <Route
          path="*"
          element={
            <div className="flex flex-1 items-center justify-center p-4">
              <Card className="w-full max-w-md p-6">
                <OfflineState onRetry={retry} />
              </Card>
            </div>
          }
        />
      </Route>
    </Routes>
  );
}

export function AppRouter() {
  const { cargando, usuario, sessionPending, retrySession, offlineProfile } = useAuth();

  useStartupPrefetch(sessionPending ? null : usuario);
  const { roleBase } = useActiveRole();
  const customRoleBases = (usuario?.roles ?? []).map((role) => role.toLowerCase()).filter(isCustomStaffRoleBase);

  if (cargando) return <CargaInicial />;

  if (sessionPending && offlineProfile) return <OfflineShellRoutes retry={retrySession} />;

  if (sessionPending) {
    return (
      <div className="flex min-h-screen items-center justify-center p-4">
        <Card className="w-full max-w-md p-6">
          <OfflineState onRetry={retrySession} />
        </Card>
      </div>
    );
  }

  return (
    <>
    <RoleSync />
    <PasswordChangeGate>
    <GuardianGate>
    <FirstLoginConsentGate>
    <Routes>
      <Route element={<PublicLayout />}>
        {PUBLIC_ROUTES.map(({ path, element }) => (
          <Route key={path} path={path} element={element} />
        ))}
        {showCatalog && <Route path="/dev/catalog" element={<DesignCatalog />} />}
      </Route>

      <Route
        element={
          <AnyAuthenticatedRoute>
            <SharedRoutesLayout />
          </AnyAuthenticatedRoute>
        }
      >
        {SHARED_ROUTES.map(({ path, element }) => (
          <Route key={path} path={path} element={<SharedModuleGate path={path}>{element}</SharedModuleGate>} />
        ))}
        <Route path="*" element={<NotFound />} />
      </Route>

      <Route
        path="/elegir-rol"
        element={
          <AnyAuthenticatedRoute>
            <RolePicker />
          </AnyAuthenticatedRoute>
        }
      />

      {[...STAFF_ROLE_BASES, ...customRoleBases].map((role) => (
        <Route
          key={role}
          path={`/${role}/*`}
          element={
            <ProtectedRoute rol={role.toUpperCase()}>
              <LegacyStaffRedirect roleBase={role} />
            </ProtectedRoute>
          }
        />
      ))}

      <Route element={<StaffShell />}>
        {renderStaffRoutes(roleBase)}
      </Route>

      {Object.entries(ROLE_CONFIG).filter(([role]) => !STAFF_ROLE_BASES.includes(role)).map(([role, { Layout, pages }]) => (
        <Route
          key={role}
          path={`/${role}`}
          element={
            <ProtectedRoute rol={role.toUpperCase()}>
              <Layout />
            </ProtectedRoute>
          }
        >
          <Route index element={<Navigate to={firstRealPage(role, pages) ?? pages[0]} replace />} />
          {renderRoleRoutes(role, pages)}
          <Route path="*" element={<NotFound />} />
        </Route>
      ))}

      <Route
        path="/"
        element={<Navigate to={usuario ? homePathFor(usuario) : '/login'} replace />}
      />
    </Routes>
    </FirstLoginConsentGate>
    </GuardianGate>
    </PasswordChangeGate>
    </>
  );
}
