import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { CircleCheck, TriangleAlert } from 'lucide-react';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { Notice } from '@/components/Notice';
import { OptionalMark } from '@/components/OptionalMark';
import { validateBrandingFile } from '@/lib/brandingSlots';
import { CredentialDialog } from '@/features/platform/components/CredentialDialog';
import { InstituteAdminFields } from '@/features/platform/components/InstituteAdminFields';
import { NewInstituteLogos } from '@/features/platform/components/NewInstituteLogos';
import { useRegisterInstitute } from '@/features/platform/hooks/useRegisterInstitute';
import { EMPTY_ADMIN, adminRequestOf, validateAdmin } from '@/features/platform/lib/instituteAdmins';
import { INSTITUTE_BRANDING_SLOTS } from '@/features/platform/lib/instituteBranding';
import { missingLogoErrors, missingLogoSlots, uploadLogos } from '@/features/platform/lib/newInstituteLogos';
import { ENVIRONMENT_LABELS, HOST_LABEL_MAX_LENGTH, PLATFORM_BASE_PATH, instituteErrorMessage, instituteFormErrors, instituteRequestOf } from '@/features/platform/lib/instituteView';

const DEFAULT_ENVIRONMENT = 'PROD';
const INSTITUTES_PATH = `${PLATFORM_BASE_PATH}/institutos`;

function slotTitleOf(kind) {
  return INSTITUTE_BRANDING_SLOTS.find((slot) => slot.kind === kind).title.toLowerCase();
}

function Section({ title, children }) {
  return (
    <section className="flex flex-col gap-3">
      <h2 className="font-heading text-size-16 font-bold text-ink">{title}</h2>
      {children}
    </section>
  );
}

function FieldMessage({ id, children }) {
  if (!children) return null;
  return (
    <span id={id} role="alert" className="text-size-12 font-semibold text-danger">
      {children}
    </span>
  );
}

function RegistrationResult({ registered, failedLogos, retrying, onRetry, onDone }) {
  const partial = failedLogos.length > 0;
  return (
    <Card className="flex flex-col gap-4 p-5">
      <Notice tone={partial ? 'warning' : 'success'} icon={partial ? TriangleAlert : CircleCheck} title={partial ? 'Instituto registrado, pero faltan logos' : 'Instituto registrado'} role="status">
        {partial
          ? `No pudimos enviar: ${failedLogos.map((failure) => slotTitleOf(failure.kind)).join(', ')}. El instituto ya existe; reintentá el envío o cargalos después desde su detalle.`
          : 'El ADMIN se crea cuando el servidor del instituto se conecte (hasta 5 min). Después le llega un mail con la clave temporal y el link de ingreso.'}
      </Notice>
      <dl className="grid gap-3 sm:grid-cols-2">
        <div>
          <dt className="text-size-12 text-ink-soft">Instituto</dt>
          <dd className="font-bold text-ink">{registered.institute.name}</dd>
        </div>
      </dl>
      <div className="flex flex-wrap gap-2">
        {partial && (
          <Button type="button" variant="outline" className="min-h-11" loading={retrying} onClick={onRetry}>
            Reintentar el envío de logos
          </Button>
        )}
        <Button type="button" className="min-h-11" onClick={onDone}>
          Ir a Institutos
        </Button>
      </div>
    </Card>
  );
}

export function NuevoInstituto() {
  const navigate = useNavigate();
  const mutation = useRegisterInstitute();
  const [name, setName] = useState('');
  const [environment, setEnvironment] = useState(DEFAULT_ENVIRONMENT);
  const [webAddress, setWebAddress] = useState('');
  const [hostLabel, setHostLabel] = useState('');
  const [admin, setAdmin] = useState(EMPTY_ADMIN);
  const [logos, setLogos] = useState({});
  const [logoErrors, setLogoErrors] = useState({});
  const [errors, setErrors] = useState({});
  const [registered, setRegistered] = useState(null);
  const [credentialShown, setCredentialShown] = useState(true);
  const [failedLogos, setFailedLogos] = useState([]);
  const [uploading, setUploading] = useState(false);
  const pending = mutation.isPending || uploading;
  const missing = missingLogoSlots(logos).map((slot) => slot.title.toLowerCase());

  function pickLogo(slot, file) {
    const problem = validateBrandingFile(slot, file);
    setLogoErrors((current) => ({ ...current, [slot.kind]: problem }));
    if (!problem) setLogos((current) => ({ ...current, [slot.kind]: file }));
  }

  function clearLogo(kind) {
    setLogos((current) => ({ ...current, [kind]: undefined }));
  }

  async function sendLogos(instituteId) {
    setUploading(true);
    const failed = await uploadLogos(instituteId, logos);
    setUploading(false);
    setFailedLogos(failed);
  }

  async function submit(event) {
    event.preventDefault();
    const nextErrors = instituteFormErrors({ name, webAddress, hostLabel });
    const adminErrors = validateAdmin(admin);
    const logoProblems = missingLogoErrors(logos);
    setErrors({ ...nextErrors, admin: adminErrors });
    setLogoErrors((current) => ({ ...current, ...logoProblems }));
    const invalid = Object.keys(nextErrors).length > 0 || Object.keys(adminErrors).length > 0 || missing.length > 0;
    if (invalid) return;
    try {
      const institute = instituteRequestOf({ name, webAddress, environment, hostLabel });
      const result = await mutation.mutateAsync({ ...institute, firstAdmin: adminRequestOf(admin) });
      setRegistered(result);
      await sendLogos(result.institute.id);
    } catch {
      return;
    }
  }

  if (registered) {
    return (
      <PageContainer title="Instituto registrado">
        <RegistrationResult registered={registered} failedLogos={failedLogos} retrying={uploading} onRetry={() => sendLogos(registered.institute.id)} onDone={() => navigate(INSTITUTES_PATH)} />
        <CredentialDialog registered={credentialShown ? registered : null} onClose={() => setCredentialShown(false)} />
      </PageContainer>
    );
  }

  const barText = pending ? 'Creando, no cierres esta pantalla' : missing.length > 0 ? `Para crear falta: ${missing.join(', ')}` : 'Listo para crear';

  return (
    <PageContainer title="Nuevo instituto" description="Se crea el instituto con su primer ADMIN.">
      <form onSubmit={submit} noValidate aria-busy={pending} className="flex flex-col gap-6">
        <Card className="flex flex-col gap-6 p-5">
          {mutation.isError && <Notice tone="danger" role="alert">{instituteErrorMessage(mutation.error)}</Notice>}
          <Section title="Instituto">
            <div className="grid gap-3 sm:grid-cols-2">
              <div className="flex flex-col gap-1.5">
                <Label htmlFor="institute-name">Nombre del instituto</Label>
                <Input id="institute-name" className="min-h-11" value={name} maxLength={150} onChange={(event) => setName(event.target.value)} aria-invalid={Boolean(errors.name)} aria-describedby={errors.name ? 'institute-name-error' : undefined} />
                <FieldMessage id="institute-name-error">{errors.name}</FieldMessage>
              </div>
              <div className="flex flex-col gap-1.5">
                <Label htmlFor="institute-web">Dirección web</Label>
                <Input id="institute-web" className="min-h-11" type="url" inputMode="url" placeholder="https://" value={webAddress} maxLength={255} onChange={(event) => setWebAddress(event.target.value)} aria-invalid={Boolean(errors.webAddress)} aria-describedby={errors.webAddress ? 'institute-web-error' : undefined} />
                <FieldMessage id="institute-web-error">{errors.webAddress}</FieldMessage>
              </div>
              <div className="flex flex-col gap-1.5">
                <Label htmlFor="institute-environment">Ambiente</Label>
                <NativeSelect id="institute-environment" className="[&_select]:h-11 md:[&_select]:h-8" value={environment} onChange={(event) => setEnvironment(event.target.value)} aria-describedby="institute-environment-hint">
                  {Object.entries(ENVIRONMENT_LABELS).map(([value, label]) => (
                    <NativeSelectOption key={value} value={value}>
                      {label}
                    </NativeSelectOption>
                  ))}
                </NativeSelect>
                <p id="institute-environment-hint" className="text-size-12-5 text-ink-faint">El mismo instituto puede registrarse en los dos ambientes; cada uno tiene su propia credencial.</p>
              </div>
              <div className="flex flex-col gap-1.5">
                <Label htmlFor="institute-host-label">
                  Servidor
                  <OptionalMark />
                </Label>
                <Input id="institute-host-label" className="min-h-11" placeholder="pc-servidor" value={hostLabel} maxLength={HOST_LABEL_MAX_LENGTH} onChange={(event) => setHostLabel(event.target.value)} aria-invalid={Boolean(errors.hostLabel)} aria-describedby={errors.hostLabel ? 'institute-host-label-hint institute-host-label-error' : 'institute-host-label-hint'} />
                <p id="institute-host-label-hint" className="text-size-12-5 text-ink-faint">Sirve para agrupar instalaciones que comparten máquina, por ejemplo Desarrollo y Producción.</p>
                <FieldMessage id="institute-host-label-error">{errors.hostLabel}</FieldMessage>
              </div>
            </div>
          </Section>
          <Section title="Logos">
            <NewInstituteLogos files={logos} errors={logoErrors} name={name} onPick={pickLogo} onClear={clearLogo} />
            <p className="text-size-12-5 text-ink-faint">Después los cambia el ADMIN en Ajustes del instituto.</p>
          </Section>
          <Section title="Primer ADMIN">
            <InstituteAdminFields idPrefix="first-admin" admin={admin} errors={errors.admin ?? {}} onChange={setAdmin} />
            <Notice tone="accent" role="note">Se le enviará un mail con la clave temporal y el link de ingreso. Debe cambiarla al entrar.</Notice>
          </Section>
        </Card>
        <div className="sticky bottom-0 flex flex-wrap items-center justify-between gap-3 rounded-card border border-border bg-surface p-3">
          <p role="status" aria-live="polite" className="text-size-13 font-bold text-ink-soft">{barText}</p>
          <div className="flex gap-2">
            <Button type="button" variant="outline" className="min-h-11" disabled={pending} onClick={() => navigate(INSTITUTES_PATH)}>
              Cancelar
            </Button>
            <Button type="submit" className="min-h-11" loading={pending}>
              Registrar instituto
            </Button>
          </div>
        </div>
      </form>
    </PageContainer>
  );
}
