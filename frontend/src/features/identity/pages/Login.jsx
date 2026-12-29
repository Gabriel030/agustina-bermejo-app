import { useCallback, useEffect, useState } from 'react';
import { postLoginPathFor } from '@/lib/activeRole';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { GoogleLogin } from '@react-oauth/google';
import { CircleAlert, Fingerprint } from 'lucide-react';
import { AuthCardTitle } from '@/components/AuthCardTitle';
import { Card } from '@/components/Card';
import { InstitutionBrand } from '@/components/InstitutionBrand';
import { LoginPasskeyOffer } from '@/features/identity/components/passkeys/LoginPasskeyOffer';
import { canOfferPasskeyAtLogin } from '@/lib/passkeyDevice';
import { Notice } from '@/components/Notice';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { PasswordInput } from '@/components/ui/password-input';
import { useAuth } from '@/context/AuthContext';
import { apiFetch } from '@/api/client';
import {
  GOOGLE_REJECTED_MESSAGE,
  INVALID_CREDENTIALS_MESSAGE,
  SESSION_EXPIRED_MESSAGE,
  cooldownSecondsFor,
  messageForAuthError,
} from '@/features/identity/lib/loginErrors';
import { useCooldown } from '@/features/identity/lib/useCooldown';
import { usePasskeyLogin } from '@/features/identity/hooks/usePasskeyLogin';
import { passkeyLoginErrorMessage, passkeyLoginErrorTone } from '@/features/identity/lib/passkeyLoginErrors';
import { MfaLoginFlow } from '@/features/identity/components/mfa/MfaLoginFlow';

// Épica 1 Fase 2: el botón de Google ya no es decorativo (era un <div
// aria-disabled> con tooltip "Próximamente"). Cuenta no encontrada (404 de
// POST /auth/google) muestra una confirmación inline en vez de un error —
// pedido explícito del usuario, mismo patrón que Google/Microsoft/la mayoría
// de los SaaS ("no encontramos tu cuenta, ¿querés crearla?").
export function Login() {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState(null);
  const sessionExpired = useLocation().state?.expired === true;
  const passwordChanged = useLocation().state?.passwordChanged === true;
  const [enviando, setEnviando] = useState(false);
  const [googleIdTokenPendiente, setGoogleIdTokenPendiente] = useState(null);
  const [institutionId, setInstitutionId] = useState(null);
  const [mfaChallenge, setMfaChallenge] = useState(null);
  const [registrandoConGoogle, setRegistrandoConGoogle] = useState(false);
  const [passkeyNotice, setPasskeyNotice] = useState(null);
  const [passwordChosen, setPasswordChosen] = useState(false);
  const [offerDone, setOfferDone] = useState(false);
  const [offerSecret, setOfferSecret] = useState(null);
  const cooldown = useCooldown();
  const { usuario, login, loginWithGoogle, registerWithGoogle } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const handlePasskeyMfaChallenge = useCallback((challenge) => setMfaChallenge(challenge), []);
  const handlePasskeyError = useCallback(
    (passkeyError) => {
      if (passkeyError?.code === 'PASSKEY_PASSWORD_REQUIRED') setPasswordChosen(true);
      setPasskeyNotice(passkeyError ? { message: passkeyLoginErrorMessage(passkeyError), tone: passkeyLoginErrorTone(passkeyError), code: passkeyError.code } : null);
    },
    [],
  );
  const passkeyLogin = usePasskeyLogin({ onMfaChallenge: handlePasskeyMfaChallenge, onError: handlePasskeyError });

  const offeringPasskey =
    Boolean(usuario) && !usuario.mustChangePassword && !offerDone && offerSecret !== null &&
    passkeyLogin.available && canOfferPasskeyAtLogin();

  useEffect(() => {
    apiFetch('/institutions')
      .then((instituciones) => {
        if (instituciones?.length) setInstitutionId(instituciones[0].id);
      })
      .catch(() => {});
  }, []);

  // Única fuente de verdad para la navegación post-login: cubre tanto "recién
  // logueado" como "ya logueado y entró a /login a mano". AppRouter no
  // duplica este redirect — dos navegaciones compitiendo por el mismo cambio
  // de `usuario` es una carrera real (una puede pisar el `from` de la otra).
  useEffect(() => {
    if (!usuario || offeringPasskey) return;
    // Un alumno recién registrado (local o vía Google) no tiene rol todavía —
    // hasta su primera aprobación (ver RegistrationService) — mismo fallback
    // que ya usa Registrarse.jsx, acá faltaba y armaba "/undefined/inicio".
    const from = location.state?.from;
    const destino = from?.pathname
      ? `${from.pathname}${from.search ?? ''}${from.hash ?? ''}`
      : postLoginPathFor(usuario);
    navigate(destino, { replace: true });
  }, [usuario, offeringPasskey, location.state, navigate]);

  async function handleSubmit(event) {
    event.preventDefault();
    setError(null);
    setPasskeyNotice(null);
    if (!username.trim() || !password.trim()) {
      setError('Ingresá tu usuario y tu contraseña.');
      return;
    }
    setEnviando(true);
    passkeyLogin.abortConditional();
    setOfferSecret(password);
    try {
      const result = await login(username, password);
      if (result?.mfaChallenge) setMfaChallenge(result.mfaChallenge);
    } catch (err) {
      setOfferSecret(null);
      setError(messageForAuthError(err, { fallback: INVALID_CREDENTIALS_MESSAGE }));
      cooldown.start(cooldownSecondsFor(err));
      passkeyLogin.resumeConditional();
    } finally {
      setEnviando(false);
    }
  }

  async function handleGoogleSuccess(credentialResponse) {
    setError(null);
    setGoogleIdTokenPendiente(null);
    const idToken = credentialResponse.credential;
    setOfferSecret('');
    try {
      const result = await loginWithGoogle(idToken);
      if (result?.mfaChallenge) setMfaChallenge(result.mfaChallenge);
    } catch (err) {
      if (err.status === 404) {
        setGoogleIdTokenPendiente(idToken);
      } else {
        setError(messageForAuthError(err, { fallback: GOOGLE_REJECTED_MESSAGE, google: true }));
        cooldown.start(cooldownSecondsFor(err));
      }
    }
  }

  async function handleRegistrarseConGoogle() {
    setError(null);
    setRegistrandoConGoogle(true);
    try {
      await registerWithGoogle(googleIdTokenPendiente, institutionId);
    } catch {
      setError('No pudimos crear tu cuenta. Probá de nuevo.');
    } finally {
      setRegistrandoConGoogle(false);
    }
  }

  function leaveMfa(message) {
    setMfaChallenge(null);
    setPassword('');
    setError(message ?? null);
  }

  if (offeringPasskey) {
    return (
      <div className="flex min-h-screen items-center justify-center px-4">
        <Card className="w-full max-w-[436px] p-10 pb-9">
          <LoginPasskeyOffer password={offerSecret} onDone={() => setOfferDone(true)} />
        </Card>
      </div>
    );
  }

  if (mfaChallenge) {
    return (
      <div className="flex min-h-screen items-center justify-center px-4">
        <Card className="w-full max-w-[436px] p-10 pb-9">
          <MfaLoginFlow challenge={mfaChallenge} onExpired={leaveMfa} onCancel={() => leaveMfa(null)} />
        </Card>
      </div>
    );
  }

  const passkeyNoticeBox = !error && passkeyNotice && (
    <Notice
      tone={passkeyNotice.tone}
      role={passkeyNotice.tone === 'danger' ? 'alert' : 'status'}
      className="flex items-start gap-2"
    >
      <CircleAlert className="mt-0.5 size-4 shrink-0" aria-hidden="true" />
      <span>{passkeyNotice.message}</span>
    </Notice>
  );

  function passkeyActions(variant) {
    const retrying = passkeyNotice?.code === 'PASSKEY_CANCELLED';
    return (
      <>
        <Button
          type="button"
          variant={variant}
          disabled={passkeyLogin.waiting || enviando}
          aria-busy={passkeyLogin.waiting || undefined}
          onClick={passkeyLogin.signInWithButton}
          className="w-full gap-2 rounded-control py-6 text-size-14-5 font-bold"
        >
          <Fingerprint aria-hidden="true" />
          {passkeyLogin.waiting ? 'Esperando tu dispositivo…' : retrying ? 'Reintentar con huella o rostro' : 'Ingresar con huella o rostro'}
        </Button>
        {passkeyLogin.waiting && (
          <>
            <p role="status" className="text-center text-size-12 text-ink-soft">
              Confirmá tu identidad con la huella, el rostro o el PIN de tu dispositivo.
            </p>
            <Button type="button" variant="ghost" onClick={passkeyLogin.cancel}>
              Cancelar
            </Button>
          </>
        )}
      </>
    );
  }

  if (passkeyLogin.asMainAction && !passwordChosen) {
    return (
      <div className="flex min-h-screen items-center justify-center px-4">
        <Card className="w-full max-w-[436px] p-10 pb-9">
          <InstitutionBrand className="mb-4" />
          <AuthCardTitle title="Ingresá a tu cuenta" />
          <div className="flex flex-col gap-3.5">
            <p className="text-center text-size-13 text-ink-soft">Este equipo tiene activado el ingreso con huella o rostro.</p>
            {passkeyNoticeBox}
            {passkeyActions('primary')}
            <Button
              type="button"
              variant="outline"
              className="w-full rounded-control py-6 text-size-14-5 font-bold"
              onClick={() => {
                passkeyLogin.cancel();
                setPasswordChosen(true);
              }}
            >
              Ingresar con contraseña
            </Button>
          </div>
        </Card>
      </div>
    );
  }

  return (
    <div className="flex min-h-screen items-center justify-center px-4">
      <Card className="w-full max-w-[436px] p-10 pb-9">
        <InstitutionBrand className="mb-4" />
        <AuthCardTitle title="Ingresá a tu cuenta" />

        <form onSubmit={handleSubmit} className="flex flex-col gap-3.5">
          <div>
            <div className="mb-1.5 text-size-12 font-semibold text-ink-soft">Usuario</div>
            <Input
              autoFocus
              autoComplete="username webauthn"
              value={username}
              onChange={(e) => setUsername(e.target.value)}
              placeholder="DNI o email"
              disabled={enviando}
            />
          </div>
          <div>
            <div className="mb-1.5 text-size-12 font-semibold text-ink-soft">Contraseña</div>
            <PasswordInput
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="••••••••"
              disabled={enviando}
            />
          </div>

          <div className="-mt-1 flex items-start justify-end gap-3">
            <Link to="/olvide-mi-contrasena" className="shrink-0 text-size-12 font-semibold text-primary">
              ¿Olvidaste tu contraseña?
            </Link>
          </div>

          {passwordChanged && !error && (
            <Notice tone="success" role="status">
              Contraseña actualizada. Ingresá con la nueva.
            </Notice>
          )}
          {sessionExpired && !error && (
            <Notice tone="warning" role="status">
              {SESSION_EXPIRED_MESSAGE}
            </Notice>
          )}
          {error && (
            <Notice tone="danger" role="alert" className="flex items-start gap-2">
              <CircleAlert className="mt-0.5 size-4 shrink-0" aria-hidden="true" />
              <span>{error}</span>
            </Notice>
          )}
          {passkeyNoticeBox}

          <Button
            type="submit"
            variant="primary"
            disabled={enviando || cooldown.active}
            className="w-full rounded-control py-6 text-size-14-5 font-bold"
          >
            {enviando ? 'Ingresando…' : cooldown.active ? `Reintentar en ${cooldown.secondsLeft} s` : 'Ingresar'}
          </Button>

          {passkeyLogin.available && passkeyLogin.remembered && passkeyActions('outline')}

          <div className="my-2 flex items-center gap-3">
            <div className="h-px flex-1 bg-border" />
            <div className="text-size-12 font-medium text-ink-faint">o continuá con</div>
            <div className="h-px flex-1 bg-border" />
          </div>

          {googleIdTokenPendiente ? (
            <div className="flex flex-col gap-2.5 rounded-control border border-border bg-accent-soft/40 p-3.5 text-center">
              <div className="text-size-13 font-medium text-ink">
                No encontramos una cuenta con ese email. ¿Querés crear una cuenta nueva?
              </div>
              <div className="flex gap-2">
                <Button
                  type="button"
                  variant="outline"
                  className="flex-1"
                  disabled={registrandoConGoogle}
                  onClick={() => setGoogleIdTokenPendiente(null)}
                >
                  Cancelar
                </Button>
                <Button
                  type="button"
                  variant="primary"
                  className="flex-1"
                  disabled={registrandoConGoogle || !institutionId}
                  onClick={handleRegistrarseConGoogle}
                >
                  {registrandoConGoogle ? 'Creando…' : 'Sí, registrarme'}
                </Button>
              </div>
            </div>
          ) : (
            <div className="flex justify-center">
              <GoogleLogin onSuccess={handleGoogleSuccess} onError={() => setError(GOOGLE_REJECTED_MESSAGE)} width="316" />
            </div>
          )}
        </form>

        <div className="mt-6 text-center text-size-12 text-ink-faint">
          ¿No tenés cuenta?{' '}
          <Link to="/registrarse" className="font-semibold text-primary">
            Registrate
          </Link>
        </div>
        <div className="mt-2 text-center text-size-12 text-ink-faint">
          ¿Problemas para ingresar? Consultá en Secretaría.
        </div>
      </Card>
    </div>
  );
}
