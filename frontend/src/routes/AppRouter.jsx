import { createElement } from 'react';
import { Navigate, Route, Routes } from 'react-router-dom';
import { useAuth } from '@/context/AuthContext';
import { useActiveRole } from '@/hooks/useActiveRole';
import { homePathFor } from '@/lib/activeRole';
import { RoleSync } from '@/components/RoleSync';
import { RolePicker } from '@/pages/RolePicker';
import { ProtectedRoute } from '@/routes/ProtectedRoute';
import { AnyAuthenticatedRoute } from '@/routes/AnyAuthenticatedRoute';
import { ROLE_CONFIG } from '@/routes/roleConfig';
import { firstRealPage, pageLabel } from '@/routes/menuAccess';
import { ModuleGate, SharedModuleGate } from '@/routes/ModuleGate';
import { PermissionGate } from '@/routes/PermissionGate';
import { PUBLIC_ROUTES, SHARED_ROUTES, roleRoutesFor } from '@/routes/featureRoutes';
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
  return (role && ROLE_CONFIG[role]?.Layout) || AutoservicioLayout;
}

function SharedRoutesLayout() {
  const { roleBase } = useActiveRole();
  return createElement(layoutFor(roleBase));
}

function placeholderElement(role, page, pages) {
  const target = page === 'inicio' ? firstRealPage(role, pages) : null;
  if (target) return <Navigate to={`/${role}/${target}`} replace />;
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

      {Object.entries(ROLE_CONFIG).map(([role, { Layout, pages }]) => (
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
