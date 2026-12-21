import { useRef, useState } from 'react';
import { Camera, Eye, EyeOff } from 'lucide-react';
import { GoogleLogin } from '@react-oauth/google';
import { toast } from '@/components/ui/toast-store';
import { useAuth } from '@/context/AuthContext';
import { SEX_LABEL } from '@/features/identity/lib/person';
import { DocumentField } from '@/components/DocumentField';
import { Notice } from '@/components/Notice';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { Tabs, TabsList, TabsTrigger, TabsContent } from '@/components/ui/tabs';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { Skeleton } from '@/components/Skeleton';
import { LoadErrorState } from '@/components/LoadErrorState';
import { StatusPill } from '@/components/StatusPill';
import { ChangeDiffTable } from '@/features/identity/components/ChangeDiffTable';
import { confirmationDeadlineLabel, sameEmail } from '@/features/identity/emailChange';
import { InstallPrompt } from '@/pwa/InstallPrompt';
import { FieldError } from '@/components/FieldError';
import { RoleEntryPreference } from '@/features/identity/components/RoleEntryPreference';
import { ContactConsentMatrix } from '@/features/identity/components/ContactConsentMatrix';
import { MfaSettingsSection } from '@/features/identity/components/mfa/MfaSettingsSection';
import { PasskeySettingsSection } from '@/features/identity/components/passkeys/PasskeySettingsSection';
import { NotificationMatrix } from '@/features/identity/components/NotificationMatrix';
import { LegalAcceptancesTab } from '@/features/identity/legal/LegalAcceptancesTab';
import {
  usePerfilPropio,
  useActualizarPerfil,
  useCambiarContrasena,
  useSesionesActivas,
  useRevocarTodasLasSesiones,
  useAvatar,
  useSubirAvatar,
} from '@/features/identity/hooks/useMiPerfil';

const AVATAR_TYPES = ['image/jpeg', 'image/png'];
const AVATAR_MAX_BYTES = 5 * 1024 * 1024;
const AVATAR_RULE_MESSAGE = 'La foto tiene que ser JPG o PNG de hasta 5 MB.';

const GOOGLE_REAUTH_EXPIRED_MESSAGE = 'La confirmación con Google venció. Volvé a confirmar con Google para guardar el cambio.';
const GOOGLE_REAUTH_FAILED_MESSAGE = 'No pudimos confirmar tu identidad con Google. Probá de nuevo con la cuenta con la que ingresás.';

const PASSWORD_ERROR_MESSAGES = {
  INVALID_CURRENT_PASSWORD: 'La contraseña actual no es correcta.',
  INVALID_PASSWORD_POLICY: 'La nueva contraseña tiene que tener al menos 8 caracteres, una mayúscula y un número.',
};

function CampoFormulario({ label, children }) {
  return (
    <div className="flex flex-col gap-1.5">
      <label className="text-size-13 font-medium text-ink-soft">{label}</label>
      {children}
    </div>
  );
}

function InputContrasena({ value, onChange, required, placeholder, ...rest }) {
  const [visible, setVisible] = useState(false);
  return (
    <div className="relative">
      <Input
        type={visible ? 'text' : 'password'}
        value={value}
        onChange={onChange}
        required={required}
        placeholder={placeholder}
        className="pr-10"
        {...rest}
      />
      <Button
        type="button"
        variant="subtle"
        size="inline"
        onClick={() => setVisible((v) => !v)}
        tabIndex={-1}
        aria-label={visible ? 'Ocultar contraseña' : 'Ver contraseña'}
        className="absolute right-3 top-1/2 -translate-y-1/2"
      >
        {visible ? <EyeOff size={15} /> : <Eye size={15} />}
      </Button>
    </div>
  );
}

function AvatarUpload() {
  const { data: perfil } = usePerfilPropio();
  const { data: avatarUrl } = useAvatar(perfil?.hasAvatar);
  const subir = useSubirAvatar();
  const fileRef = useRef(null);

  function iniciales(nombre, apellido) {
    return `${nombre?.[0] ?? ''}${apellido?.[0] ?? ''}`.toUpperCase();
  }

  async function onFileChange(e) {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;
    if (!AVATAR_TYPES.includes(file.type) || file.size > AVATAR_MAX_BYTES) {
      toast.error(AVATAR_RULE_MESSAGE);
      return;
    }
    try {
      await subir.mutateAsync(file);
    } catch (err) {
      toast.error(
        err.code === 'UNSUPPORTED_FILE_TYPE' || err.code === 'MAX_UPLOAD_SIZE_EXCEEDED'
          ? AVATAR_RULE_MESSAGE
          : 'No pudimos subir la foto. Probá de nuevo.',
      );
    }
  }

  return (
    <div className="flex items-center gap-4">
      <Button
        type="button"
        variant="ghost"
        size="inline"
        onClick={() => fileRef.current?.click()}
        disabled={subir.isPending}
        className="group relative size-16 shrink-0 overflow-hidden rounded-control hover:bg-transparent hover:opacity-90"
      >
        {avatarUrl ? (
          <img src={avatarUrl} alt="Avatar" className="h-full w-full object-cover" />
        ) : (
          <div className="flex h-full w-full items-center justify-center bg-primary font-heading text-size-20 font-bold text-on-accent">
            {iniciales(perfil?.nombre, perfil?.apellido)}
          </div>
        )}
        <div className="absolute inset-0 flex items-center justify-center bg-(--overlay-bg) opacity-0 transition-opacity group-hover:opacity-100">
          <Camera size={18} className="text-on-overlay" />
        </div>
      </Button>
      <div>
        <p className="text-size-13 font-medium text-ink">Foto de perfil</p>
        <p className="text-size-12 text-ink-faint">JPG o PNG, máx. 5 MB</p>
        {subir.isPending && <p className="text-size-12 text-ink-faint">Subiendo...</p>}
      </div>
      <input
        ref={fileRef}
        type="file"
        accept="image/jpeg,image/png"
        className="hidden"
        onChange={onFileChange}
      />
    </div>
  );
}

function buildProfilePayload(valores, reauth) {
  return {
    email: valores.email,
    telefono: valores.telefono,
    sexo: valores.sexo,
    dni: valores.dni,
    documentType: valores.documentType ?? 'DNI',
    street: valores.street,
    number: valores.number,
    floor: valores.floor,
    city: valores.city,
    state: valores.state,
    postalCode: valores.postalCode,
    country: valores.country,
    ...(reauth?.currentPassword ? { currentPassword: reauth.currentPassword } : {}),
    ...(reauth?.googleIdToken ? { googleIdToken: reauth.googleIdToken } : {}),
  };
}

function sensitiveChanges(perfil, valores) {
  const rows = [];
  const hadDocument = Boolean(perfil?.dni);
  const documentChanged =
    hadDocument && (valores.dni !== perfil.dni || (valores.documentType ?? 'DNI') !== (perfil.documentType ?? 'DNI'));
  if (documentChanged) {
    rows.push({
      key: 'document',
      label: 'Documento',
      today: `${perfil.documentType ?? 'DNI'} ${perfil.dni}`,
      next: `${valores.documentType ?? 'DNI'} ${valores.dni}`,
    });
  }
  const emailChanged = Boolean(perfil?.email) && !sameEmail(valores.email, perfil.email);
  if (emailChanged) {
    rows.push({ key: 'email', label: 'Email', today: perfil.email, next: valores.email.trim() });
  }
  return rows;
}

function TabDatosPropios() {
  const { data: perfil, isError, error, refetch } = usePerfilPropio();

  if (perfil) return <TabDatosPropiosForm key={perfil.id} perfil={perfil} />;

  if (isError) return <LoadErrorState bare error={error} onRetry={refetch} resource="tus datos" />;

  return (
    <div className="flex flex-col gap-3">
      {[...Array(6)].map((_, i) => (
        <Skeleton key={i} className="h-10 w-full" />
      ))}
    </div>
  );
}

function TabDatosPropiosForm({ perfil }) {
  const actualizar = useActualizarPerfil();

  const [form, setForm] = useState(null);
  const [guardado, setGuardado] = useState(false);
  const [error, setError] = useState('');
  const [confirmRows, setConfirmRows] = useState(null);
  const [currentPassword, setCurrentPassword] = useState('');
  const [passwordError, setPasswordError] = useState('');
  const [pendingEmail, setPendingEmail] = useState(null);
  const [resendOpen, setResendOpen] = useState(false);
  const [resendPassword, setResendPassword] = useState('');
  const [resendError, setResendError] = useState('');

  const valores = form ?? perfil ?? {};
  const reauthWithGoogle = perfil?.reauthenticatesWithGoogle === true;

  function set(campo, valor) {
    setGuardado(false);
    setError('');
    setForm((prev) => ({ ...(prev ?? perfil ?? {}), [campo]: valor }));
  }

  function closeConfirm() {
    setConfirmRows(null);
    setCurrentPassword('');
    setPasswordError('');
  }

  function guardar(e) {
    e.preventDefault();
    setError('');
    const rows = sensitiveChanges(perfil, valores);
    if (rows.length > 0) {
      setConfirmRows(rows);
      return;
    }
    submit(null);
  }

  async function submit(reauth) {
    try {
      await actualizar.mutateAsync(buildProfilePayload(valores, reauth));
      const sentTo = confirmRows?.find((row) => row.key === 'email')?.next ?? null;
      if (sentTo) {
        setPendingEmail({ email: sentTo, deadline: confirmationDeadlineLabel() });
      }
      closeConfirm();
      setForm(null);
      setGuardado(true);
      return true;
    } catch (err) {
      if (err.code === 'INVALID_CURRENT_PASSWORD') {
        setPasswordError(PASSWORD_ERROR_MESSAGES.INVALID_CURRENT_PASSWORD);
      } else if (err.code === 'GOOGLE_REAUTHENTICATION_EXPIRED') {
        setPasswordError(GOOGLE_REAUTH_EXPIRED_MESSAGE);
      } else if (err.code === 'GOOGLE_REAUTHENTICATION_FAILED') {
        setPasswordError(GOOGLE_REAUTH_FAILED_MESSAGE);
      } else {
        setError(err.message ?? 'No se pudo guardar.');
        closeConfirm();
      }
      return false;
    }
  }

  async function confirmChanges() {
    if (!currentPassword) {
      setPasswordError('Ingresá tu contraseña actual.');
      return;
    }
    setPasswordError('');
    await submit({ currentPassword });
  }

  async function confirmWithGoogle(credentialResponse) {
    if (!credentialResponse?.credential) {
      setPasswordError(GOOGLE_REAUTH_FAILED_MESSAGE);
      return;
    }
    setPasswordError('');
    await submit({ googleIdToken: credentialResponse.credential });
  }

  async function resendLink(googleCredentialResponse) {
    const googleIdToken = googleCredentialResponse?.credential;
    if (reauthWithGoogle ? !googleIdToken : !resendPassword) {
      setResendError(reauthWithGoogle ? GOOGLE_REAUTH_FAILED_MESSAGE : 'Ingresá tu contraseña actual.');
      return;
    }
    setResendError('');
    try {
      await actualizar.mutateAsync(
        buildProfilePayload({ ...perfil, email: pendingEmail.email }, reauthWithGoogle ? { googleIdToken } : { currentPassword: resendPassword }),
      );
      setPendingEmail({ email: pendingEmail.email, deadline: confirmationDeadlineLabel() });
      setResendOpen(false);
      setResendPassword('');
      toast.success(`Enlace reenviado a ${pendingEmail.email}`);
    } catch (err) {
      if (err.code === 'INVALID_CURRENT_PASSWORD') {
        setResendError(PASSWORD_ERROR_MESSAGES.INVALID_CURRENT_PASSWORD);
      } else if (err.code === 'GOOGLE_REAUTHENTICATION_EXPIRED') {
        setResendError(GOOGLE_REAUTH_EXPIRED_MESSAGE);
      } else if (err.code === 'GOOGLE_REAUTHENTICATION_FAILED') {
        setResendError(GOOGLE_REAUTH_FAILED_MESSAGE);
      } else {
        setResendError(err.message ?? 'No se pudo reenviar el enlace.');
      }
    }
  }

  return (
    <form onSubmit={guardar} className="flex flex-col gap-5">
      {pendingEmail && (
        <Notice tone="warning" role="status" className="flex flex-col gap-2">
          <p>
            <b>Te enviamos un enlace a {pendingEmail.email};</b> hasta confirmarlo seguís usando el actual. Vence en 48 h ({pendingEmail.deadline}). Si guardás otro email, reemplaza este pedido.
          </p>
          {!resendOpen && (
            <div>
              <Button type="button" variant="outline" size="sm" onClick={() => setResendOpen(true)}>
                Reenviar enlace
              </Button>
            </div>
          )}
          {resendOpen && reauthWithGoogle && (
            <div className="flex flex-col items-start gap-2">
              <p className="text-size-13 text-ink-soft">Confirmá que sos vos con tu cuenta de Google para reenviar el enlace.</p>
              <GoogleLogin onSuccess={resendLink} onError={() => setResendError(GOOGLE_REAUTH_FAILED_MESSAGE)} />
              {resendError && (
                <FieldError>
                  {resendError}
                </FieldError>
              )}
            </div>
          )}
          {resendOpen && !reauthWithGoogle && (
            <div className="flex flex-wrap items-end gap-2">
              <div className="min-w-[200px] flex-1">
                <label htmlFor="resend-password" className="mb-1 block text-size-12 font-semibold uppercase tracking-wider text-ink-faint">
                  Contraseña actual
                </label>
                <InputContrasena
                  id="resend-password"
                  autoComplete="current-password"
                  value={resendPassword}
                  onChange={(e) => setResendPassword(e.target.value)}
                  aria-invalid={resendError ? 'true' : undefined}
                  aria-describedby={resendError ? 'resend-password-error' : undefined}
                />
                {resendError && (
                  <FieldError id="resend-password-error" className="mt-1">
                    {resendError}
                  </FieldError>
                )}
              </div>
              <Button type="button" onClick={resendLink} disabled={actualizar.isPending}>
                Reenviar
              </Button>
            </div>
          )}
        </Notice>
      )}
      <AvatarUpload />
      {perfil?.legajo && (
        <div className="flex items-center gap-2">
          <span className="text-size-12 font-medium uppercase tracking-wider text-ink-faint">Legajo</span>
          <span className="rounded-full bg-accent-soft px-3 py-0.5 text-size-13 font-semibold text-primary">
            #{perfil.legajo}
          </span>
        </div>
      )}
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
        <CampoFormulario label="Nombre">
          <Input value={valores.nombre ?? ''} disabled className="bg-neutral-bg/50" />
        </CampoFormulario>
        <CampoFormulario label="Apellido">
          <Input value={valores.apellido ?? ''} disabled className="bg-neutral-bg/50" />
        </CampoFormulario>
        <CampoFormulario label="Documento">
          <DocumentField
            type={valores.documentType}
            number={valores.dni}
            onTypeChange={(v) => set('documentType', v)}
            onNumberChange={(v) => set('dni', v)}
          />
        </CampoFormulario>
        <CampoFormulario label="Sexo">
          <Select value={valores.sexo ?? ''} onValueChange={(v) => set('sexo', v)}>
            <SelectTrigger>
              <SelectValue placeholder="Seleccioná" />
            </SelectTrigger>
            <SelectContent>
              {Object.entries(SEX_LABEL).map(([value, label]) => (
                <SelectItem key={value} value={value}>
                  {label}
                </SelectItem>
              ))}
            </SelectContent>
          </Select>
        </CampoFormulario>
        <CampoFormulario label="Email">
          <div className="flex flex-wrap items-center gap-2">
            <Input
              type="email"
              value={valores.email ?? ''}
              onChange={(e) => set('email', e.target.value)}
              placeholder="tu@email.com"
              className="min-w-[220px] flex-1"
            />
            {pendingEmail && <StatusPill tone="warning">Pendiente: {pendingEmail.email}</StatusPill>}
          </div>
        </CampoFormulario>
        <CampoFormulario label="Teléfono">
          <Input
            value={valores.telefono ?? ''}
            onChange={(e) => set('telefono', e.target.value)}
            placeholder="+54 11 ..."
          />
        </CampoFormulario>
      </div>

      <div className="border-t border-border pt-4">
        <p className="mb-3 text-size-13 font-medium text-ink-soft">Domicilio</p>
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <CampoFormulario label="Calle">
            <Input
              value={valores.street ?? ''}
              onChange={(e) => set('street', e.target.value)}
              placeholder="Av. Ejemplo"
            />
          </CampoFormulario>
          <div className="grid grid-cols-2 gap-4">
            <CampoFormulario label="Número">
              <Input
                value={valores.number ?? ''}
                onChange={(e) => set('number', e.target.value)}
                placeholder="123"
              />
            </CampoFormulario>
            <CampoFormulario label="Piso / Dpto">
              <Input
                value={valores.floor ?? ''}
                onChange={(e) => set('floor', e.target.value)}
                placeholder="2B"
              />
            </CampoFormulario>
          </div>
          <CampoFormulario label="Ciudad">
            <Input
              value={valores.city ?? ''}
              onChange={(e) => set('city', e.target.value)}
              placeholder="Buenos Aires"
            />
          </CampoFormulario>
          <CampoFormulario label="Provincia">
            <Input
              value={valores.state ?? ''}
              onChange={(e) => set('state', e.target.value)}
              placeholder="CABA"
            />
          </CampoFormulario>
          <CampoFormulario label="Código postal">
            <Input
              value={valores.postalCode ?? ''}
              onChange={(e) => set('postalCode', e.target.value)}
              placeholder="1234"
            />
          </CampoFormulario>
          <CampoFormulario label="País">
            <Input
              value={valores.country ?? ''}
              onChange={(e) => set('country', e.target.value)}
              placeholder="Argentina"
            />
          </CampoFormulario>
        </div>
      </div>

      {error && <p className="text-size-13 text-danger">{error}</p>}
      {guardado && <p className="text-size-13 text-success">Datos guardados.</p>}

      {confirmRows ? (
        <Card className="flex flex-col gap-3 bg-neutral-bg/30 p-4 shadow-none">
          <h3 className="font-heading text-size-15 font-semibold text-ink">Confirmá los cambios sensibles</h3>
          <ChangeDiffTable rows={confirmRows} />
          {reauthWithGoogle ? (
            <div className="flex flex-col items-start gap-2">
              <p className="text-size-13 text-ink-soft">
                Tu cuenta ingresa con Google y no tiene contraseña: para confirmar los cambios, volvé a ingresar con Google.
              </p>
              <GoogleLogin onSuccess={confirmWithGoogle} onError={() => setPasswordError(GOOGLE_REAUTH_FAILED_MESSAGE)} />
              {passwordError && (
                <FieldError>
                  {passwordError}
                </FieldError>
              )}
            </div>
          ) : (
            <div>
              <label htmlFor="current-password" className="mb-1 block text-size-12 font-semibold uppercase tracking-wider text-ink-faint">
                Contraseña actual
              </label>
              <InputContrasena
                id="current-password"
                autoComplete="current-password"
                value={currentPassword}
                onChange={(e) => {
                  setCurrentPassword(e.target.value);
                  setPasswordError('');
                }}
                aria-invalid={passwordError ? 'true' : undefined}
                aria-describedby={passwordError ? 'current-password-error' : undefined}
              />
              {passwordError && (
                <FieldError id="current-password-error" className="mt-1">
                  {passwordError}
                </FieldError>
              )}
            </div>
          )}
          <p className="text-size-13 text-ink-soft">
            {confirmRows.some((row) => row.key === 'email')
              ? 'El email nuevo no rige hasta que lo confirmes con el enlace que te enviamos. Mientras tanto seguís ingresando con el actual.'
              : 'El documento se actualiza en el momento.'}
          </p>
          <div className="flex flex-wrap justify-end gap-2">
            <Button type="button" variant="outline" onClick={closeConfirm}>
              Volver a editar
            </Button>
            {!reauthWithGoogle && (
              <Button type="button" onClick={confirmChanges} disabled={actualizar.isPending}>
                {actualizar.isPending ? 'Guardando...' : 'Confirmar cambios'}
              </Button>
            )}
          </div>
        </Card>
      ) : (
        <div className="flex justify-end">
          <Button type="submit" disabled={actualizar.isPending}>
            {actualizar.isPending ? 'Guardando...' : 'Guardar cambios'}
          </Button>
        </div>
      )}
    </form>
  );
}

export function TabSeguridad() {
  const { data: sesiones, isLoading: cargandoSesiones } = useSesionesActivas();
  const revocar = useRevocarTodasLasSesiones();
  const cambiarContrasena = useCambiarContrasena();
  const { logout } = useAuth();

  const [pass, setPass] = useState({ actual: '', nueva: '', confirmar: '' });
  const [errorPass, setErrorPass] = useState('');
  const [errorSesiones, setErrorSesiones] = useState('');
  const [sesionesRevocadas, setSesionesRevocadas] = useState(false);

  async function guardarContrasena(e) {
    e.preventDefault();
    setErrorPass('');
    if (pass.nueva !== pass.confirmar) {
      setErrorPass('Las contraseñas nuevas no coinciden.');
      return;
    }
    try {
      await cambiarContrasena.mutateAsync({ currentPassword: pass.actual, newPassword: pass.nueva });
    } catch (err) {
      setErrorPass(PASSWORD_ERROR_MESSAGES[err.code] ?? err.message ?? 'No se pudo cambiar la contraseña.');
      return;
    }
    toast.success('Contraseña actualizada. Por seguridad cerramos todas tus sesiones: ingresá de nuevo con tu nueva contraseña.');
    await logout();
  }

  async function cerrarTodasLasSesiones() {
    setErrorSesiones('');
    setSesionesRevocadas(false);
    try {
      await revocar.mutateAsync();
      setSesionesRevocadas(true);
    } catch (err) {
      setErrorSesiones(err.message ?? 'No se pudieron cerrar las sesiones.');
    }
  }

  return (
    <div className="flex flex-col gap-8">
      <div className="flex flex-col gap-4">
        <h3 className="text-size-14 font-semibold text-ink">Cambiar contraseña</h3>
        <form onSubmit={guardarContrasena} className="flex flex-col gap-4">
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <CampoFormulario label="Contraseña actual">
              <InputContrasena
                aria-label="Contraseña actual"
                value={pass.actual}
                onChange={(e) => setPass((p) => ({ ...p, actual: e.target.value }))}
                required
              />
            </CampoFormulario>
            <div />
            <CampoFormulario label="Nueva contraseña">
              <InputContrasena
                aria-label="Nueva contraseña"
                value={pass.nueva}
                onChange={(e) => setPass((p) => ({ ...p, nueva: e.target.value }))}
                required
              />
              <span className="text-size-12 text-ink-faint">Mínimo 8 caracteres, con una mayúscula y un número.</span>
            </CampoFormulario>
            <CampoFormulario label="Confirmar nueva contraseña">
              <InputContrasena
                aria-label="Confirmar nueva contraseña"
                value={pass.confirmar}
                onChange={(e) => setPass((p) => ({ ...p, confirmar: e.target.value }))}
                required
              />
            </CampoFormulario>
          </div>
          {errorPass && <p className="text-size-13 text-danger">{errorPass}</p>}
          <div className="flex justify-end">
            <Button type="submit" disabled={cambiarContrasena.isPending}>
              {cambiarContrasena.isPending ? 'Guardando...' : 'Cambiar contraseña'}
            </Button>
          </div>
        </form>
      </div>

      <div className="border-t border-border pt-6">
        <MfaSettingsSection />
      </div>

      <div className="border-t border-border pt-6 empty:hidden">
        <PasskeySettingsSection />
      </div>

      <div className="border-t border-border pt-6">
        <h3 className="mb-3 text-size-14 font-semibold text-ink">Sesiones activas</h3>
        {cargandoSesiones ? (
          <div className="flex flex-col gap-2">
            {[...Array(2)].map((_, i) => (
              <Skeleton key={i} className="h-12 w-full" />
            ))}
          </div>
        ) : sesiones?.length ? (
          <div className="flex flex-col gap-2">
            {sesiones.map((s) => (
              <div key={s.id} className="flex items-center justify-between rounded-control border border-border px-4 py-2.5">
                <div>
                  <div className="text-size-13 font-medium text-ink">
                    Sesión #{s.id}
                  </div>
                  <div className="text-size-12 text-ink-faint">
                    Iniciada: {new Date(s.createdAt).toLocaleString('es-AR')}
                  </div>
                </div>
              </div>
            ))}
          </div>
        ) : (
          <p className="text-size-13 text-ink-faint">No hay sesiones activas.</p>
        )}
        {errorSesiones && <p className="mt-2 text-size-13 text-danger">{errorSesiones}</p>}
        {sesionesRevocadas && <p className="mt-2 text-size-13 text-success">Todas las sesiones fueron cerradas.</p>}
        <div className="mt-4 flex justify-end">
          <Button
            variant="outline"
            onClick={cerrarTodasLasSesiones}
            disabled={revocar.isPending}
            className="text-danger hover:border-danger hover:text-danger"
          >
            {revocar.isPending ? 'Cerrando...' : 'Cerrar todas las sesiones'}
          </Button>
        </div>
      </div>
    </div>
  );
}


export function MiPerfil() {
  return (
    <PageContainer title="Mi perfil" description="Administrá tus datos personales, seguridad y notificaciones.">
      <InstallPrompt />

      <Card className="flex flex-col gap-6 p-5 sm:p-7">
        <Tabs defaultValue="datos">
          <TabsList variant="line" className="mb-6">
            <TabsTrigger value="datos">Mis datos</TabsTrigger>
            <TabsTrigger value="seguridad">Seguridad</TabsTrigger>
            <TabsTrigger value="notificaciones">Notificaciones</TabsTrigger>
            <TabsTrigger value="legales">Mis aceptaciones</TabsTrigger>
          </TabsList>
          <TabsContent value="datos">
            <TabDatosPropios />
          </TabsContent>
          <TabsContent value="seguridad">
            <TabSeguridad />
          </TabsContent>
          <TabsContent value="notificaciones">
            <div className="flex flex-col gap-8">
              <NotificationMatrix />
              <ContactConsentMatrix />
            </div>
          </TabsContent>
          <TabsContent value="legales">
            <LegalAcceptancesTab />
          </TabsContent>
        </Tabs>
      </Card>

      <RoleEntryPreference />
    </PageContainer>
  );
}
