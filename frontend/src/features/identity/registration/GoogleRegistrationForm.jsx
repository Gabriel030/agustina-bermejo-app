import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { CircleAlert } from 'lucide-react';
import { AuthCardTitle } from '@/components/AuthCardTitle';
import { Card } from '@/components/Card';
import { Notice } from '@/components/Notice';
import { Button } from '@/components/ui/button';
import { useAuth } from '@/context/AuthContext';
import { describeError } from '@/api/describeError';
import { postLoginPathFor } from '@/lib/activeRole';
import { InstitutionalNoticesCheckbox } from '@/features/identity/consent/InstitutionalNoticesCheckbox';
import { useCurrentLegalDocuments } from '@/features/identity/hooks/useLegal';
import { messageForAuthError } from '@/features/identity/lib/loginErrors';
import { formatLegalDate, isMinorOn } from '@/features/identity/lib/legalDocuments';
import { BirthDateAndGuardianFields } from '@/features/identity/registration/BirthDateAndGuardianFields';
import { BIRTH_DATE_MISSING, LEGAL_CODES } from '@/features/identity/registration/registrationErrors';
import { useRegistrationInstitution } from '@/features/identity/registration/useRegistrationInstitution';

const EMPTY_VALUES = { birthDate: '', guardianName: '', guardianEmail: '', guardianRelationship: '' };

export function GoogleRegistrationForm({ idToken, profile }) {
  const [values, setValues] = useState(EMPTY_VALUES);
  const [accepted, setAccepted] = useState(false);
  const [error, setError] = useState(null);
  const [expired, setExpired] = useState(false);
  const [sending, setSending] = useState(false);
  const { usuario, registerWithGoogle } = useAuth();
  const navigate = useNavigate();
  const { institutionId, failed: institutionFailed } = useRegistrationInstitution();
  const { data: legalDocuments } = useCurrentLegalDocuments();
  const termsVersion = legalDocuments?.documents?.find((document) => document.type === 'TERMS')?.version;
  const onChange = Object.fromEntries(
    Object.keys(EMPTY_VALUES).map((field) => [field, (value) => setValues((current) => ({ ...current, [field]: value }))]),
  );

  useEffect(() => {
    if (usuario) {
      navigate(postLoginPathFor(usuario), { replace: true });
    }
  }, [usuario, navigate]);

  async function handleSubmit(event) {
    event.preventDefault();
    setError(null);
    if (!values.birthDate) {
      setError({ message: BIRTH_DATE_MISSING });
      return;
    }
    setSending(true);
    const { birthDate, ...guardian } = values;
    try {
      await registerWithGoogle({
        idToken,
        institutionId,
        birthDate,
        acceptedTerms: accepted,
        acceptedPrivacy: accepted,
        acceptedInstitutionalNotices: accepted,
        ...(isMinorOn(birthDate) && guardian),
      });
    } catch (err) {
      if (err.status === 401) {
        setExpired(true);
      } else if (err.status === 409) {
        setError({ message: 'Ese email ya está registrado.', offerLogin: true });
      } else if (LEGAL_CODES.includes(err.code)) {
        setError({ message: describeError(err).message });
      } else {
        setError({ message: messageForAuthError(err, { fallback: 'No pudimos crear tu cuenta. Probá de nuevo.' }) });
      }
    } finally {
      setSending(false);
    }
  }

  return (
    <div className="flex min-h-screen items-center justify-center px-4 py-8">
      <Card className="w-full max-w-[480px] p-6 pb-7 sm:p-10 sm:pb-8">
        {expired ? (
          <div className="flex flex-col gap-3.5">
            <AuthCardTitle
              title="Creá tu cuenta"
              subtitle="Registrate para solicitar una carrera o anotarte a un curso"
              className="mb-2.5"
            />
            <Notice tone="danger" role="alert">
              Tu ingreso con Google venció. Volvé a ingresar con Google para terminar; los datos del formulario se
              cargan de nuevo.
            </Notice>
            <Button asChild variant="primary" className="w-full rounded-control py-6 text-size-14-5 font-bold">
              <Link to="/login">Volver al ingreso</Link>
            </Button>
            <p className="text-center text-size-12 text-ink-faint">
              O{' '}
              <Link to="/registrarse" replace className="font-semibold text-primary">
                completá el formulario con email y contraseña
              </Link>
              .
            </p>
          </div>
        ) : (
          <>
            <AuthCardTitle title="Completá tu cuenta" subtitle="Nos faltan unos datos antes de crearla" className="mb-6" />
            <form onSubmit={handleSubmit} className="flex flex-col gap-3.5">
              <div className="rounded-control border border-border bg-accent-soft/40 p-3">
                <div className="text-size-13 font-bold text-ink">{profile.name}</div>
                <div className="text-size-12 break-all text-ink-soft">{profile.email} · cuenta de Google</div>
                <Link to="/login" className="inline-flex min-h-11 items-center text-size-12 font-semibold text-primary">
                  Usar otra cuenta
                </Link>
              </div>

              <BirthDateAndGuardianFields values={values} onChange={onChange} disabled={sending} />

              <InstitutionalNoticesCheckbox
                id="accepted-institutional-notices"
                checked={accepted}
                onCheckedChange={setAccepted}
                disabled={sending}
                termsVersion={termsVersion && (formatLegalDate(termsVersion) || termsVersion)}
              />

              {institutionFailed && (
                <Notice tone="danger" role="alert">
                  No pudimos preparar el registro. Probá de nuevo más tarde o consultá en Secretaría.
                </Notice>
              )}
              {error && (
                <Notice tone="danger" role="alert" className="flex items-start gap-2">
                  <CircleAlert className="mt-0.5 size-4 shrink-0" aria-hidden="true" />
                  <span>
                    {error.message}
                    {error.offerLogin && (
                      <>
                        {' '}
                        <Link to="/login" className="font-semibold underline">
                          Ingresá
                        </Link>
                      </>
                    )}
                  </span>
                </Notice>
              )}

              <p id="register-submit-hint" className="text-size-12 text-ink-soft empty:hidden">
                {accepted ? '' : 'Marcá la casilla de aceptación para crear la cuenta.'}
              </p>

              <Button
                type="submit"
                disabled={sending || !institutionId || !accepted}
                aria-describedby="register-submit-hint"
                variant="primary"
                className="w-full rounded-control py-6 text-size-14-5 font-bold"
              >
                {sending ? 'Creando cuenta…' : 'Crear cuenta'}
              </Button>
            </form>
            <div className="mt-6 text-center text-size-12 text-ink-faint">
              ¿Ya tenés cuenta?{' '}
              <Link to="/login" className="font-semibold text-primary">
                Ingresá
              </Link>
            </div>
          </>
        )}
      </Card>
    </div>
  );
}
