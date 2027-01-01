import { isCustomRole } from '@/lib/activeRole';
import { useRoleCatalog } from '@/hooks/useRoleCatalog';
import { useState } from 'react';
import { Link, useParams, useSearchParams } from 'react-router-dom';
import { toast } from '@/components/ui/toast-store';
import { PageContainer } from '@/components/PageContainer';
import { Notice } from '@/components/Notice';
import { Card } from '@/components/Card';
import { Input } from '@/components/ui/input';
import { Button } from '@/components/ui/button';
import { Tabs, TabsList, TabsTrigger, TabsContent } from '@/components/ui/tabs';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { PersonPermissionsTab } from '@/features/identity/components/PersonPermissionsTab';
import { Skeleton } from '@/components/Skeleton';
import { LoadErrorState } from '@/components/LoadErrorState';
import { StatusPill } from '@/components/StatusPill';
import { useAuth } from '@/context/AuthContext';
import { useLegajoPersonal } from '@/features/identity/hooks/useLegajoPersonal';
import { useWithdrawPersonal, useReactivarPersonal, useResetPersonalPassword, useEditarPersonal } from '@/features/identity/hooks/useAccionesPersonal';
import { DarDeBajaPersonalModal } from '@/features/identity/components/DarDeBajaPersonalModal';
import { ReactivarPersonalModal } from '@/features/identity/components/ReactivarPersonalModal';
import { AccountStatusPill } from '@/features/identity/components/AccountStatusPill';
import { awaitsInvitation } from '@/features/identity/lib/accountStatus';
import { ResetPasswordModal } from '@/features/identity/components/ResetPasswordModal';
import { EditarPersonalModal } from '@/features/identity/components/EditarPersonalModal';
import { confirmationDeadlineLabel } from '@/features/identity/emailChange';
import { canManageStaffRoles } from '@/features/identity/staffRoles';
import { StaffSections } from '@/features/identity/components/StaffSections';
import { PersonPasskeysSection } from '@/features/identity/components/passkeys/PersonPasskeysSection';

function staffActionErrorMessage(err, fallback) {
  if (err?.status === 403) return 'No tenés permiso para gestionar a esta persona.';
  return fallback;
}

const ETIQUETA_ROL = {
  DOCENTE: 'Docente',
  PRECEPTOR: 'Preceptor',
  ADMINISTRATIVO: 'Administrativo',
  SUBDIRECTOR: 'Subdirector',
};

const ESTADO_BADGE = {
  ACTIVE: { label: 'Activo', tone: 'success' },
  INACTIVE: { label: 'Inactivo', tone: 'neutral' },
};

function Campo({ label, value }) {
  if (!value) return null;
  return (
    <div className="flex flex-col gap-1">
      <span className="text-size-12 font-medium uppercase tracking-wider text-ink-faint">{label}</span>
      <Input value={value} readOnly className="cursor-default" />
    </div>
  );
}

export function LegajoPersonal() {
  const { id } = useParams();
  const { usuario } = useAuth();
  const { data: legajo, isLoading, isError, error, refetch } = useLegajoPersonal(id);

  const [bajaOpen, setBajaOpen] = useState(false);
  const [reactivarOpen, setReactivarOpen] = useState(false);
  const [resetOpen, setResetOpen] = useState(false);
  const [editarOpen, setEditarOpen] = useState(false);
  const [pendingEmail, setPendingEmail] = useState(null);
  const [resetBlocked, setResetBlocked] = useState(false);

  const { labelOf } = useRoleCatalog({ enabled: Boolean(legajo?.roles.some(isCustomRole)) });
  const puedeAccionar = !!legajo && canManageStaffRoles(usuario?.roles, legajo.roles);

  const withdrawMutation = useWithdrawPersonal(id);
  const reactivarMutation = useReactivarPersonal(id);
  const resetMutation = useResetPersonalPassword(id);
  const editarMutation = useEditarPersonal(id);

  const invitation = awaitsInvitation(legajo);
  const { permissionCodes } = useMyPermissions();
  const canReadPermissions = Boolean(permissionCodes?.has('identity.read_person_permissions'));
  const [searchParams, setSearchParams] = useSearchParams();
  const activeTab = canReadPermissions && searchParams.get('tab') === 'permisos' ? 'permisos' : 'datos';
  const selectTab = (tab) => setSearchParams(tab === 'permisos' ? { tab } : {}, { replace: true });
  const permissionsPath = usuario?.roles?.includes('DIRECTOR') ? '/permisos' : null;
  const badge = legajo ? ESTADO_BADGE[legajo.status] : null;
  const nombre = legajo ? `${legajo.apellido}, ${legajo.nombre}` : '';
  const isReady = !!legajo && !isLoading && !isError;
  const puedeGestionarBaja = puedeAccionar && legajo?.status === 'ACTIVE';
  const puedeReactivar = puedeAccionar && legajo?.status === 'INACTIVE';

  return (
    <PageContainer
      title={isReady ? nombre : 'Legajo de personal'}
      description={
        isReady ? (
          <span className="flex flex-wrap items-center gap-x-3 gap-y-1.5">
            <span>
              {legajo.roles.map((role) => ETIQUETA_ROL[role] ?? labelOf(role)).join(' · ')} · DNI {legajo.dni}
            </span>
            {badge && <StatusPill tone={badge.tone}>{badge.label}</StatusPill>}
            {legajo.status === 'ACTIVE' && <AccountStatusPill status={legajo.accountStatus} />}
            {pendingEmail && <StatusPill tone="warning">Cambio de email enviado a confirmar</StatusPill>}
          </span>
        ) : undefined
      }
      action={
        isReady ? (
          <div className="flex flex-wrap items-center gap-2">
            {permissionsPath && (
              <Button asChild variant="outline" size="sm">
                <Link to={`${permissionsPath}?persona=${legajo.id}`}>Ver permisos</Link>
              </Button>
            )}
            {puedeAccionar && (
              <Button variant="outline" size="sm" onClick={() => setEditarOpen(true)}>
                Editar datos
              </Button>
            )}
          </div>
        ) : undefined
      }
    >
      <Tabs value={activeTab} onValueChange={selectTab} className="flex flex-col gap-4">
        {canReadPermissions && isReady && (
          <TabsList variant="line" aria-label="Secciones del legajo">
            <TabsTrigger value="datos">Datos</TabsTrigger>
            <TabsTrigger value="permisos">Roles y permisos</TabsTrigger>
          </TabsList>
        )}
        <TabsContent value="datos">
        <Card className="flex flex-col gap-4 p-5">
          {isLoading ? (
            <Skeleton className="h-10 w-64" />
          ) : isError ? (
            <LoadErrorState error={error} onRetry={refetch} resource="el legajo" bare />
          ) : (
            <>
              {pendingEmail && (
                <Notice tone="warning" role="status">
                  Enviamos un enlace de confirmación a <b>{pendingEmail.email}</b>. Hasta que {legajo.nombre} lo confirme, sigue usando el email actual. Vence en 48 h ({pendingEmail.deadline}).
                </Notice>
              )}

              <div className="flex flex-col gap-6">
                <div>
                  <h3 className="mb-3 text-size-12 font-semibold uppercase tracking-wider text-ink-faint">Datos personales</h3>
                  <div className="grid grid-cols-2 gap-3">
                    <Campo label="Nombre" value={legajo.nombre} />
                    <Campo label="Apellido" value={legajo.apellido} />
                    <Campo label="DNI" value={legajo.dni} />
                    <Campo label="Usuario" value={legajo.username} />
                    <Campo label="Email" value={legajo.email} />
                    <Campo label="Teléfono" value={legajo.telefono} />
                  </div>
                </div>

                {legajo.domicilio && (legajo.domicilio.street || legajo.domicilio.city) && (
                  <div>
                    <h3 className="mb-3 text-size-12 font-semibold uppercase tracking-wider text-ink-faint">Domicilio</h3>
                    <div className="grid grid-cols-2 gap-3">
                      <Campo label="Calle" value={legajo.domicilio.street} />
                      <Campo label="Número" value={legajo.domicilio.number} />
                      <Campo label="Piso" value={legajo.domicilio.floor} />
                      <Campo label="Ciudad" value={legajo.domicilio.city} />
                      <Campo label="Provincia" value={legajo.domicilio.state} />
                      <Campo label="Código postal" value={legajo.domicilio.postalCode} />
                    </div>
                  </div>
                )}

                <StaffSections personId={id} />

                {puedeAccionar && (
                  <div className="flex flex-col gap-4">
                    <h3 className="text-size-12 font-semibold uppercase tracking-wider text-ink-faint">Acciones</h3>
                    <div className="flex flex-col divide-y divide-border rounded-control border border-border">
                      <div className="flex items-center justify-between gap-4 px-4 py-3">
                        <div className="flex flex-col gap-0.5">
                          <span className="text-size-14 font-medium text-ink">{invitation ? 'Reenviar invitación' : 'Resetear contraseña'}</span>
                          <span className="text-size-12 text-ink-faint">Envía una contraseña temporal al email del personal; al ingresar tiene que elegir una propia.</span>
                        </div>
                        <Button variant="primary" size="sm" onClick={() => setResetOpen(true)}>
                          {invitation ? 'Reenviar invitación' : 'Resetear contraseña'}
                        </Button>
                      </div>
                      {resetBlocked && (
                        <div role="alert" className="bg-danger-bg px-4 py-3 text-size-12-5 text-danger">
                          No se puede resetear la contraseña: hay un cambio de email pendiente o reciente. Probá de nuevo pasadas 24 horas.
                        </div>
                      )}

                      {puedeGestionarBaja && (
                        <div className="flex items-center justify-between gap-4 px-4 py-3">
                          <div className="flex flex-col gap-0.5">
                            <span className="text-size-14 font-medium text-ink">Dar de baja</span>
                            <span className="text-size-12 text-ink-faint">Marca al personal como inactivo. Puede reactivarse más adelante.</span>
                          </div>
                          <Button variant="destructive" size="sm" onClick={() => setBajaOpen(true)}>
                            Dar de baja
                          </Button>
                        </div>
                      )}

                      {puedeReactivar && (
                        <div className="flex items-center justify-between gap-4 px-4 py-3">
                          <div className="flex flex-col gap-0.5">
                            <span className="text-size-14 font-medium text-ink">Reactivar</span>
                            <span className="text-size-12 text-ink-faint">Restaura el acceso al sistema para este miembro del personal.</span>
                          </div>
                          <Button variant="primary" size="sm" onClick={() => setReactivarOpen(true)}>
                            Reactivar
                          </Button>
                        </div>
                      )}
                    </div>
                  </div>
                )}

                <PersonPasskeysSection ownerPath={`/staff/${id}`} personName={`${legajo.nombre} ${legajo.apellido}`} />

              </div>
            </>
          )}
        </Card>
        </TabsContent>
        {canReadPermissions && isReady && (
          <TabsContent value="permisos">
            <PersonPermissionsTab person={legajo} onShowData={() => selectTab('datos')} />
          </TabsContent>
        )}
      </Tabs>

      <DarDeBajaPersonalModal
        open={bajaOpen}
        onClose={() => setBajaOpen(false)}
        personId={id}
        nombre={nombre}
        onConfirmar={() =>
          withdrawMutation.mutate(undefined, {
            onSuccess: () => {
              setBajaOpen(false);
              toast.success(`${nombre} quedó dado de baja`);
            },
            onError: (err) => toast.error(staffActionErrorMessage(err, 'No se pudo dar de baja. Intentá de nuevo.')),
          })
        }
        isPending={withdrawMutation.isPending}
      />

      <ReactivarPersonalModal
        open={reactivarOpen}
        onClose={() => setReactivarOpen(false)}
        nombre={nombre}
        onConfirmar={() =>
          reactivarMutation.mutate(undefined, {
            onSuccess: () => {
              setReactivarOpen(false);
              toast.success(`${nombre} fue reactivado`);
            },
            onError: (err) => toast.error(staffActionErrorMessage(err, 'No se pudo reactivar. Intentá de nuevo.')),
          })
        }
        isPending={reactivarMutation.isPending}
      />

      <ResetPasswordModal
        open={resetOpen}
        onClose={() => setResetOpen(false)}
        email={legajo?.email}
        invitation={invitation}
        onConfirmar={() =>
          resetMutation.mutateAsync().catch((err) => {
            if (err?.code === 'STAFF_PASSWORD_RESET_BLOCKED') {
              setResetBlocked(true);
              setResetOpen(false);
            }
            throw err;
          })
        }
        isPending={resetMutation.isPending}
      />

      <EditarPersonalModal
        open={editarOpen}
        onClose={() => setEditarOpen(false)}
        legajo={legajo}
        onConfirmar={(data, emailChange) =>
          editarMutation.mutate(data, {
            onSuccess: () => {
              setEditarOpen(false);
              if (emailChange) {
                setPendingEmail({ email: emailChange, deadline: confirmationDeadlineLabel() });
                toast.success(`Enviamos el enlace de confirmación a ${emailChange}`);
              } else {
                toast.success('Datos de contacto actualizados');
              }
            },
            onError: (err) =>
              toast.error(
                err?.status === 400
                  ? 'Revisá los datos: el email no es válido.'
                  : staffActionErrorMessage(err, 'No se pudieron guardar los cambios. Intentá de nuevo.'),
              ),
          })
        }
        isPending={editarMutation.isPending}
      />
    </PageContainer>
  );
}
