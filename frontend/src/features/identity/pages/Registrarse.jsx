import { useEffect, useState } from 'react';
import { postLoginPathFor } from '@/lib/activeRole';
import { Link, useNavigate } from 'react-router-dom';
import { CircleAlert } from 'lucide-react';
import { AuthCardTitle } from '@/components/AuthCardTitle';
import { Card } from '@/components/Card';
import { Notice } from '@/components/Notice';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { PasswordInput } from '@/components/ui/password-input';
import { InstitutionalNoticesCheckbox } from '@/features/identity/consent/InstitutionalNoticesCheckbox';
import { useAuth } from '@/context/AuthContext';
import { apiFetch } from '@/api/client';
import { describeError } from '@/api/describeError';
import { messageForAuthError } from '@/features/identity/lib/loginErrors';
import { useCurrentLegalDocuments } from '@/features/identity/hooks/useLegal';
import { isMinorOn, formatLegalDate } from '@/features/identity/lib/legalDocuments';

const LEGAL_CODES = ['LEGAL_ACCEPTANCE_REQUIRED', 'BIRTH_DATE_REQUIRED', 'MINOR_GUARDIAN_REQUIRED', 'GUARDIAN_EMAIL_SAME_AS_STUDENT'];

const PASSWORD_MIN_LENGTH = 8;
// Mismo criterio que auth.password.require-letter-and-digit/require-uppercase del
// backend (RF-AUTH-05) — se valida temprano en el cliente para no hacerle esperar
// el viaje de red por un error que ya se puede saber acá, pero la fuente de
// verdad sigue siendo el backend (ver docs/context/frontend.md, manejo de errores).
const PASSWORD_TIENE_MAYUSCULA_Y_DIGITO = /(?=.*[A-Z])(?=.*\d)/;

// Mapeo 1:1 a Registrarse.dc.html. Sin verificación de email (decisión del
// usuario: se descartó por complejidad) y sin institutionId visible — el
// sistema es de una sola institución por despliegue, se resuelve solo.
export function Registrarse() {
  const [nombre, setNombre] = useState('');
  const [apellido, setApellido] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [repetirPassword, setRepetirPassword] = useState('');
  const [birthDate, setBirthDate] = useState('');
  const [guardianName, setGuardianName] = useState('');
  const [guardianEmail, setGuardianEmail] = useState('');
  const [guardianRelationship, setGuardianRelationship] = useState('');
  const [acceptedInstitutionalNotices, setAcceptedInstitutionalNotices] = useState(false);
  const [institutionId, setInstitutionId] = useState(null);
  const [errorInstitucion, setErrorInstitucion] = useState(false);
  const [error, setError] = useState(null);
  const [enviando, setEnviando] = useState(false);
  const { usuario, register } = useAuth();
  const navigate = useNavigate();
  const { data: legalDocuments } = useCurrentLegalDocuments();
  const isMinor = isMinorOn(birthDate);
  const termsVersion = legalDocuments?.documents?.find((document) => document.type === 'TERMS')?.version;

  useEffect(() => {
    if (usuario) {
      navigate(postLoginPathFor(usuario), { replace: true });
    }
  }, [usuario, navigate]);

  useEffect(() => {
    apiFetch('/institutions')
      .then((instituciones) => {
        if (instituciones?.length) {
          setInstitutionId(instituciones[0].id);
        } else {
          setErrorInstitucion(true);
        }
      })
      .catch(() => setErrorInstitucion(true));
  }, []);

  function validar() {
    if (password !== repetirPassword) return 'Las contraseñas no coinciden.';
    if (password.length < PASSWORD_MIN_LENGTH) return `La contraseña debe tener al menos ${PASSWORD_MIN_LENGTH} caracteres.`;
    if (!PASSWORD_TIENE_MAYUSCULA_Y_DIGITO.test(password)) return 'La contraseña debe tener al menos una mayúscula y un número.';
    return null;
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setError(null);

    const errorValidacion = validar();
    if (errorValidacion) {
      setError(errorValidacion);
      return;
    }

    setEnviando(true);
    try {
      await register({
        nombre,
        apellido,
        email,
        username: email,
        password,
        institutionId,
        birthDate,
        acceptedTerms: acceptedInstitutionalNotices,
        acceptedPrivacy: acceptedInstitutionalNotices,
        acceptedInstitutionalNotices,
        ...(isMinor && { guardianName, guardianEmail, guardianRelationship }),
      });
    } catch (err) {
      if (LEGAL_CODES.includes(err.code)) {
        setError(describeError(err).message);
        return;
      }
      setError(
        err.code === 'EMAIL_ALREADY_EXISTS'
          ? 'Ese email ya está registrado.'
          : messageForAuthError(err, { fallback: 'No pudimos crear tu cuenta. Revisá los datos e intentá de nuevo.' }),
      );
    } finally {
      setEnviando(false);
    }
  }

  return (
    <div className="flex min-h-screen items-center justify-center px-4 py-8">
      <Card className="w-full max-w-[480px] p-6 pb-7 sm:p-10 sm:pb-8">
        <AuthCardTitle
          title="Creá tu cuenta"
          subtitle="Registrate para solicitar una carrera o anotarte a un curso"
          className="mb-6"
        />

        <form onSubmit={handleSubmit} className="flex flex-col gap-3.5">
          <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-2">
            <div>
              <div className="mb-1.5 text-size-12 font-semibold text-ink-soft">Nombre</div>
              <Input
                autoFocus
                placeholder="Nombre"
                value={nombre}
                onChange={(e) => setNombre(e.target.value)}
                required
                disabled={enviando}
              />
            </div>
            <div>
              <div className="mb-1.5 text-size-12 font-semibold text-ink-soft">Apellido</div>
              <Input
                placeholder="Apellido"
                value={apellido}
                onChange={(e) => setApellido(e.target.value)}
                required
                disabled={enviando}
              />
            </div>
          </div>

          <div>
            <div className="mb-1.5 text-size-12 font-semibold text-ink-soft">Email</div>
            <Input
              type="email"
              placeholder="tu@email.com"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              required
              disabled={enviando}
            />
            <div className="mt-1 text-size-12 text-ink-faint">Este email va a ser tu usuario para ingresar.</div>
          </div>

          <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-2">
            <div>
              <div className="mb-1.5 text-size-12 font-semibold text-ink-soft">Contraseña</div>
              <PasswordInput
                placeholder="Contraseña"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                required
                disabled={enviando}
              />
            </div>
            <div>
              <div className="mb-1.5 text-size-12 font-semibold text-ink-soft">Repetir contraseña</div>
              <PasswordInput
                placeholder="Repetir contraseña"
                value={repetirPassword}
                onChange={(e) => setRepetirPassword(e.target.value)}
                required
                disabled={enviando}
              />
            </div>
          </div>
          <div className="-mt-1.5 text-size-12 text-ink-faint">Mínimo {PASSWORD_MIN_LENGTH} caracteres, con una mayúscula y un número.</div>

          <div>
            <label htmlFor="birth-date" className="mb-1.5 block text-size-12 font-semibold text-ink-soft">
              Fecha de nacimiento
            </label>
            <Input
              id="birth-date"
              type="date"
              value={birthDate}
              onChange={(e) => setBirthDate(e.target.value)}
              max={new Date().toISOString().slice(0, 10)}
              required
              disabled={enviando}
            />
          </div>

          {isMinor && (
            <fieldset className="flex flex-col gap-3.5 rounded-control border border-border p-3">
              <legend className="px-1.5 text-size-13 font-bold text-ink">Responsable (obligatorio para menores de 18)</legend>
              <div>
                <label htmlFor="guardian-name" className="mb-1.5 block text-size-12 font-semibold text-ink-soft">
                  Nombre del responsable
                </label>
                <Input
                  id="guardian-name"
                  value={guardianName}
                  maxLength={255}
                  onChange={(e) => setGuardianName(e.target.value)}
                  required
                  disabled={enviando}
                />
              </div>
              <div>
                <label htmlFor="guardian-email" className="mb-1.5 block text-size-12 font-semibold text-ink-soft">
                  Correo del responsable
                </label>
                <Input
                  id="guardian-email"
                  type="email"
                  value={guardianEmail}
                  maxLength={255}
                  onChange={(e) => setGuardianEmail(e.target.value)}
                  required
                  disabled={enviando}
                />
              </div>
              <div>
                <label htmlFor="guardian-relationship" className="mb-1.5 block text-size-12 font-semibold text-ink-soft">
                  Vínculo con el responsable
                </label>
                <Input
                  id="guardian-relationship"
                  placeholder="Madre, padre, tutor…"
                  value={guardianRelationship}
                  maxLength={60}
                  onChange={(e) => setGuardianRelationship(e.target.value)}
                  required
                  disabled={enviando}
                />
              </div>
              <p className="text-size-12 text-ink-faint">
                La aceptación de los documentos la confirma tu responsable desde el correo que le enviamos.
              </p>
            </fieldset>
          )}

          <InstitutionalNoticesCheckbox
            id="accepted-institutional-notices"
            checked={acceptedInstitutionalNotices}
            onCheckedChange={setAcceptedInstitutionalNotices}
            disabled={enviando}
            termsVersion={termsVersion && (formatLegalDate(termsVersion) || termsVersion)}
          />

          {errorInstitucion && (
            <Notice tone="danger" role="alert">
              No pudimos preparar el registro. Probá de nuevo más tarde o consultá en Secretaría.
            </Notice>
          )}
          {error && (
            <Notice tone="danger" role="alert" className="flex items-start gap-2">
              <CircleAlert className="mt-0.5 size-4 shrink-0" aria-hidden="true" />
              <span>{error}</span>
            </Notice>
          )}

          <p id="register-submit-hint" className="text-size-12 text-ink-soft empty:hidden">
            {acceptedInstitutionalNotices ? '' : 'Marcá la casilla de aceptación para crear la cuenta.'}
          </p>

          <Button
            type="submit"
            disabled={enviando || !institutionId || !acceptedInstitutionalNotices}
            aria-describedby="register-submit-hint"
            variant="primary"
            className="w-full rounded-control py-6 text-size-14-5 font-bold"
          >
            {enviando ? 'Creando cuenta…' : 'Crear cuenta'}
          </Button>

          <div className="-mt-1 text-center text-size-12 text-ink-faint">
            Al crear tu cuenta entrás directo. Te enviamos un enlace para verificar tu email: lo necesitás para reservar charlas o pedir una carrera.
          </div>
        </form>

        <div className="mt-6 text-center text-size-12 text-ink-faint">
          ¿Ya tenés cuenta?{' '}
          <Link to="/login" className="font-semibold text-primary">
            Ingresá
          </Link>
        </div>
      </Card>
    </div>
  );
}
