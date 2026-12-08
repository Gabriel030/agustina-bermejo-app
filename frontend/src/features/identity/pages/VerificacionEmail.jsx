import { useEffect, useRef, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { m } from 'motion/react';
import { CheckCircle2, XCircle, Loader2 } from 'lucide-react';
import { AuthCardTitle } from '@/components/AuthCardTitle';
import { GlassCard } from '@/components/GlassCard';
import { apiFetch } from '@/api/client';

export function VerificacionEmail() {
  const [searchParams] = useSearchParams();
  const token = searchParams.get('token');
  const [resultado, setResultado] = useState('verificando');
  const estado = token ? resultado : 'error';
  const requestedTokenRef = useRef(null);

  useEffect(() => {
    if (!token) return;
    if (requestedTokenRef.current === token) return;
    requestedTokenRef.current = token;
    apiFetch(`/verify-email?token=${encodeURIComponent(token)}`)
      .then(() => setResultado('ok'))
      .catch(() => setResultado('error'));
  }, [token]);

  return (
    <div className="relative flex min-h-screen flex-col items-center justify-center p-4">
      <m.div
        initial={{ opacity: 0, y: 12 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.25 }}
        className="w-full max-w-sm"
      >

        <GlassCard className="p-8 flex flex-col items-center gap-4 text-center">
          {estado === 'verificando' && (
            <>
              <Loader2 size={40} className="text-primary animate-spin" />
              <p className="text-size-14 text-ink-soft">Confirmando tu email…</p>
            </>
          )}

          {estado === 'ok' && (
            <>
              <div className="flex h-16 w-16 items-center justify-center rounded-full bg-success-bg">
                <CheckCircle2 size={36} className="text-success" />
              </div>
              <AuthCardTitle
                title="Email confirmado"
                subtitle="Tu email quedó confirmado. Desde ahora lo usás para ingresar."
                className="mb-0"
              />
              <Link to="/login" className="text-size-13 font-semibold text-primary">
                Ir a ingresar
              </Link>
            </>
          )}

          {estado === 'error' && (
            <>
              <div className="flex h-16 w-16 items-center justify-center rounded-full bg-danger-bg">
                <XCircle size={36} className="text-danger" />
              </div>
              <AuthCardTitle
                title="El enlace venció o ya se usó"
                subtitle="Los enlaces duran 48 horas y sirven una sola vez. Si todavía no confirmaste tu email, entrá a Mi perfil y pedí un enlace nuevo; si ya lo confirmaste, no hace falta hacer nada más."
                className="mb-0"
              />
              <div className="flex flex-wrap justify-center gap-4">
                <Link to="/perfil" className="text-size-13 font-semibold text-primary">
                  Ir a Mi perfil
                </Link>
                <Link to="/login" className="text-size-13 font-semibold text-primary">
                  Ir a ingresar
                </Link>
              </div>
            </>
          )}
        </GlassCard>
      </m.div>
    </div>
  );
}
