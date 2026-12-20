import { useState } from 'react';
import { Navigate, useNavigate } from 'react-router-dom';
import { AuthCardTitle } from '@/components/AuthCardTitle';
import { Card } from '@/components/Card';
import { Notice } from '@/components/Notice';
import { Button } from '@/components/ui/button';
import { PasswordInput } from '@/components/ui/password-input';
import { apiFetch } from '@/api/client';
import { describeError } from '@/api/describeError';
import { useAuth } from '@/context/AuthContext';
import { postLoginPathFor } from '@/lib/activeRole';
import { PASSWORD_MIN_LENGTH, validateNewPassword } from '@/features/identity/lib/newPasswordValidation';

export function ForcedPasswordChange() {
  const { usuario, logout } = useAuth();
  const navigate = useNavigate();
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [repeatedPassword, setRepeatedPassword] = useState('');
  const [error, setError] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  if (!usuario) return <Navigate to="/login" replace />;
  if (!usuario.mustChangePassword) return <Navigate to={postLoginPathFor(usuario)} replace />;

  async function handleSubmit(event) {
    event.preventDefault();
    setError(null);
    const validationError = validateNewPassword({ currentPassword, newPassword, repeatedPassword });
    if (validationError) {
      setError(validationError);
      return;
    }
    setSubmitting(true);
    try {
      await apiFetch('/me/password', { method: 'PUT', body: JSON.stringify({ currentPassword, newPassword }) });
    } catch (err) {
      setError(describeError(err, { fallback: 'No pudimos cambiar la contraseña. Probá de nuevo.' }).message);
      setSubmitting(false);
      return;
    }
    await logout();
    navigate('/login', { replace: true, state: { passwordChanged: true } });
  }

  return (
    <div className="flex min-h-screen items-center justify-center px-4 py-8">
      <Card className="w-full max-w-[436px] p-6 pb-7 sm:p-10 sm:pb-9">
        <AuthCardTitle
          title="Elegí tu contraseña"
          subtitle="Entraste con una contraseña temporal. Antes de seguir, elegí una propia."
        />
        <form onSubmit={handleSubmit} className="flex flex-col gap-3.5">
          <div>
            <div className="mb-1.5 text-size-12 font-semibold text-ink-soft">Contraseña temporal</div>
            <PasswordInput
              autoFocus
              autoComplete="current-password"
              placeholder="La que te llegó por email"
              value={currentPassword}
              onChange={(e) => setCurrentPassword(e.target.value)}
              required
              disabled={submitting}
            />
          </div>
          <div>
            <div className="mb-1.5 text-size-12 font-semibold text-ink-soft">Nueva contraseña</div>
            <PasswordInput
              autoComplete="new-password"
              placeholder="Nueva contraseña"
              value={newPassword}
              onChange={(e) => setNewPassword(e.target.value)}
              required
              disabled={submitting}
            />
          </div>
          <div>
            <div className="mb-1.5 text-size-12 font-semibold text-ink-soft">Repetir contraseña</div>
            <PasswordInput
              autoComplete="new-password"
              placeholder="Repetir contraseña"
              value={repeatedPassword}
              onChange={(e) => setRepeatedPassword(e.target.value)}
              required
              disabled={submitting}
            />
          </div>
          <div className="-mt-1.5 text-size-12 text-ink-faint">
            Mínimo {PASSWORD_MIN_LENGTH} caracteres, con una mayúscula y un número.
          </div>

          {error && <Notice tone="danger" role="alert">{error}</Notice>}

          <Button
            type="submit"
            disabled={submitting}
            className="w-full rounded-control bg-primary py-6 text-size-14-5 font-bold text-on-accent"
          >
            {submitting ? 'Guardando…' : 'Guardar contraseña'}
          </Button>

          <Button
            type="button"
            variant="text"
            size="inline"
            onClick={() => logout()}
            className="text-center text-size-12 font-semibold text-primary"
          >
            Salir
          </Button>
        </form>
      </Card>
    </div>
  );
}
