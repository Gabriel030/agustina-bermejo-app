import { useCallback, useEffect, useRef, useState } from 'react';
import { Camera, CameraOff, ChevronRight, Image as ImageIcon, Loader2, Trash2, TriangleAlert, WifiOff } from 'lucide-react';
import { toast } from '@/components/ui/toast-store';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Sheet, SheetContent, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { Notice } from '@/components/Notice';
import { ProgressBar } from '@/components/ProgressBar';
import { StatusPill } from '@/components/StatusPill';
import { cn } from '@/lib/utils';
import { usePerfilPropio, useAvatar, useSubirAvatar, useQuitarAvatar } from '@/features/identity/hooks/useMiPerfil';
import {
  AVATAR_SOURCE_TYPES,
  AvatarImageError,
  processAvatar,
  validateAvatarSource,
} from '@/features/identity/lib/avatarImage';
import { AvatarCameraStep } from './AvatarCameraStep';
import { AvatarCropStep } from './AvatarCropStep';

const MOBILE_QUERY = '(max-width: 767px)';
const ACCEPT = AVATAR_SOURCE_TYPES.join(',');

const PROBLEMS = {
  denied: {
    icon: CameraOff,
    title: 'No pudimos usar la cámara',
    text: 'El permiso de cámara está bloqueado. Habilitalo para este sitio en los ajustes del navegador (en iPhone, en Ajustes › Safari o en los ajustes de la app instalada) y probá de nuevo, o elegí una foto de la galería.',
    tone: 'danger',
    primary: 'gallery',
    retry: 'camera',
  },
  unavailable: {
    icon: CameraOff,
    title: 'No encontramos una cámara',
    text: 'No pudimos acceder a una cámara en este dispositivo. Elegí una foto de la galería.',
    tone: 'warning',
    primary: 'gallery',
  },
  big: {
    icon: TriangleAlert,
    title: 'Esa foto es demasiado grande',
    text: 'Elegí una de hasta 25 MB. La ajustamos para que quede liviana.',
    tone: 'danger',
    primary: 'gallery',
  },
  format: {
    icon: TriangleAlert,
    title: 'No podemos usar ese archivo',
    text: 'Elegí una foto en formato JPG, PNG o WebP.',
    tone: 'danger',
    primary: 'gallery',
  },
  small: {
    icon: TriangleAlert,
    title: 'Esa foto es muy chica',
    text: 'Necesitamos una foto de al menos 64 × 64 píxeles.',
    tone: 'danger',
    primary: 'gallery',
  },
  process: {
    icon: TriangleAlert,
    title: 'No pudimos preparar la foto',
    text: 'Probá con otra foto.',
    tone: 'danger',
    primary: 'gallery',
  },
  offline: {
    icon: WifiOff,
    title: 'Sin conexión',
    text: 'Tu foto sigue lista. Conectate y volvé a intentar.',
    tone: 'warning',
    primary: 'upload',
  },
  save: {
    icon: TriangleAlert,
    title: 'No pudimos guardar tu foto',
    text: 'Probá de nuevo. Si sigue fallando, elegí otra foto.',
    tone: 'danger',
    primary: 'upload',
  },
};

const PROCESS_PROBLEM = { UNSUPPORTED_FORMAT: 'format', TOO_LARGE: 'big', TOO_SMALL: 'small' };

function useIsMobile() {
  const [mobile, setMobile] = useState(() => window.matchMedia?.(MOBILE_QUERY).matches ?? false);
  useEffect(() => {
    const query = window.matchMedia?.(MOBILE_QUERY);
    if (!query) return undefined;
    const onChange = (event) => setMobile(event.matches);
    query.addEventListener?.('change', onChange);
    return () => query.removeEventListener?.('change', onChange);
  }, []);
  return mobile;
}

function isOffline(error) {
  return !navigator.onLine || error instanceof TypeError || error?.status === 0;
}

function initialsOf(perfil) {
  return `${perfil?.nombre?.[0] ?? ''}${perfil?.apellido?.[0] ?? ''}`.toUpperCase();
}

function Overlay({ open, onOpenChange, title, mobile, camera = false, children }) {
  const dark = camera ? 'border-0 bg-(--camera-bg) text-on-overlay' : '';
  if (mobile) {
    return (
      <Sheet open={open} onOpenChange={onOpenChange}>
        <SheetContent
          side="bottom"
          showCloseButton={!camera}
          aria-describedby={undefined}
          className={cn('gap-3 rounded-t-dialog p-4', camera && 'h-dvh rounded-none', dark)}
        >
          <SheetHeader className={camera ? 'sr-only' : 'p-0'}>
            <SheetTitle>{title}</SheetTitle>
          </SheetHeader>
          {children}
        </SheetContent>
      </Sheet>
    );
  }
  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent
        showCloseButton={!camera}
        aria-describedby={undefined}
        className={cn('sm:max-w-md', camera && 'h-140', dark)}
      >
        <DialogHeader className={camera ? 'sr-only' : undefined}>
          <DialogTitle>{title}</DialogTitle>
        </DialogHeader>
        {children}
      </DialogContent>
    </Dialog>
  );
}

function MenuRow({ icon: Icon, children, onClick, danger = false }) {
  return (
    <Button
      type="button"
      variant="row"
      onClick={onClick}
      className={cn('h-auto min-h-12 w-full justify-start gap-3 px-4 py-3 text-size-14', danger && 'text-danger')}
    >
      <Icon size={20} className={danger ? undefined : 'text-(--accent)'} aria-hidden="true" />
      <span className="flex-1 text-left">{children}</span>
      {!danger && <ChevronRight size={16} className="text-ink-faint" aria-hidden="true" />}
    </Button>
  );
}

export function AvatarPhotoControl() {
  const { data: perfil } = usePerfilPropio();
  const { data: avatarUrl } = useAvatar(perfil?.hasAvatar);
  const subir = useSubirAvatar();
  const quitar = useQuitarAvatar();
  const mobile = useIsMobile();
  const galleryRef = useRef(null);
  const captureRef = useRef(null);
  const triggerRef = useRef(null);
  const [step, setStep] = useState('closed');
  const [problem, setProblem] = useState(null);
  const [source, setSource] = useState(null);
  const [result, setResult] = useState(null);
  const [removing, setRemoving] = useState(false);

  const close = useCallback(() => {
    setStep('closed');
    setProblem(null);
    setSource(null);
    setResult(null);
  }, []);

  useEffect(() => {
    if (!result) return undefined;
    return () => URL.revokeObjectURL(result.url);
  }, [result]);

  const failCamera = useCallback((kind) => {
    setProblem(kind);
    setStep('problem');
  }, []);

  function openGallery() {
    galleryRef.current?.click();
  }

  function openCamera() {
    if (!navigator.mediaDevices?.getUserMedia) {
      captureRef.current?.click();
      return;
    }
    setStep('camera');
  }

  function receive(file) {
    const invalid = validateAvatarSource(file);
    if (invalid) {
      setProblem(invalid === 'TOO_LARGE' ? 'big' : 'format');
      setStep('problem');
      return;
    }
    setSource(file);
    setStep('crop');
  }

  function onFileChange(event) {
    const file = event.target.files?.[0];
    event.target.value = '';
    if (file) receive(file);
  }

  async function prepare(selection) {
    setStep('processing');
    try {
      const processed = await processAvatar(source, selection);
      setResult({ ...processed, url: URL.createObjectURL(processed.file) });
      setStep('confirm');
    } catch (error) {
      setProblem(error instanceof AvatarImageError ? (PROCESS_PROBLEM[error.code] ?? 'process') : 'process');
      setStep('problem');
    }
  }

  async function save() {
    setStep('uploading');
    try {
      await subir.mutateAsync(result.file);
      close();
      toast.success('Foto actualizada.');
    } catch (error) {
      setProblem(isOffline(error) ? 'offline' : 'save');
      setStep('problem');
    }
  }

  async function remove() {
    try {
      await quitar.mutateAsync();
      setRemoving(false);
      toast.success('Quitamos tu foto.');
    } catch {
      toast.error('No pudimos quitar la foto. Probá de nuevo.');
    }
  }

  function onProblemAction(action) {
    if (action === 'gallery') openGallery();
    else if (action === 'camera') openCamera();
    else save();
  }

  const open = step !== 'closed';
  const info = problem ? PROBLEMS[problem] : null;
  const kilobytes = result ? Math.max(1, Math.round(result.file.size / 1024)) : 0;

  const titles = {
    menu: 'Foto de perfil',
    camera: 'Sacar foto',
    crop: 'Ajustá tu foto',
    processing: 'Preparando tu foto',
    confirm: 'Así se va a ver',
    uploading: 'Guardando tu foto',
    problem: 'Foto de perfil',
  };

  return (
    <div className="flex items-center gap-4">
      <div className="size-16 shrink-0 overflow-hidden rounded-control">
        {avatarUrl ? (
          <img src={avatarUrl} alt="Avatar" className="h-full w-full object-cover" />
        ) : (
          <div className="flex h-full w-full items-center justify-center bg-primary font-heading text-size-20 font-bold text-on-accent">
            {initialsOf(perfil)}
          </div>
        )}
      </div>
      <div className="min-w-0 flex-1">
        <p className="text-size-13 font-medium text-ink">Foto de perfil</p>
        <p className="text-size-12 text-ink-faint">Se ajusta sola, de cualquier tamaño.</p>
      </div>
      <Button ref={triggerRef} type="button" variant="outline" onClick={() => setStep('menu')}>
        <Camera aria-hidden="true" />
        Cambiar foto
      </Button>
      <input ref={galleryRef} type="file" accept={ACCEPT} className="hidden" aria-label="Elegir de la galería" onChange={onFileChange} />
      <input ref={captureRef} type="file" accept="image/*" capture="user" className="hidden" aria-label="Sacar foto" onChange={onFileChange} />

      <Overlay
        open={open}
        onOpenChange={(next) => !next && step !== 'uploading' && close()}
        title={titles[step] ?? 'Foto de perfil'}
        mobile={mobile}
        camera={step === 'camera'}
      >
        {step === 'menu' && (
          <div className="flex flex-col gap-1">
            <MenuRow icon={Camera} onClick={openCamera}>Sacar foto</MenuRow>
            <MenuRow icon={ImageIcon} onClick={openGallery}>Elegir de la galería</MenuRow>
            {perfil?.hasAvatar && (
              <MenuRow
                icon={Trash2}
                danger
                onClick={() => {
                  close();
                  setRemoving(true);
                }}
              >
                Quitar foto
              </MenuRow>
            )}
          </div>
        )}
        {step === 'camera' && (
          <AvatarCameraStep
            onCancel={() => setStep('menu')}
            onFailed={failCamera}
            onCaptured={(file) => {
              setSource(file);
              setStep('crop');
            }}
          />
        )}
        {step === 'crop' && source && (
          <AvatarCropStep file={source} onPickAnother={() => setStep('menu')} onContinue={prepare} />
        )}
        {step === 'processing' && (
          <div role="status" aria-busy="true" className="flex flex-col items-center gap-3 py-6 text-center">
            <Loader2 className="animate-spin text-(--accent)" aria-hidden="true" />
            <p className="text-size-13 text-ink-soft">La estamos recortando y reduciendo.</p>
          </div>
        )}
        {(step === 'confirm' || step === 'uploading') && result && (
          <div className="flex flex-col gap-3">
            <p className="text-size-12 text-ink-faint">Paso 2 de 2</p>
            <div className="flex items-center justify-center gap-6 py-2">
              <img src={result.url} alt="Tu foto" className="size-28 rounded-control object-cover" />
              <div className="flex flex-col items-center gap-1.5">
                <img src={result.url} alt="" className="size-9 rounded-control object-cover" />
                <span className="text-size-12 text-ink-faint">Barra superior</span>
              </div>
            </div>
            {step === 'uploading' ? (
              <ProgressBar value={subir.isPending ? 60 : 100} ariaLabel="Subiendo foto" showValue={false} />
            ) : (
              <div className="flex items-center justify-center gap-2 text-size-12 text-ink-soft">
                <StatusPill tone="success">Lista para guardar</StatusPill>
                <span className="tabular-nums">
                  {result.side} × {result.side} px · {kilobytes} KB
                </span>
              </div>
            )}
            <div className="flex gap-2">
              <Button type="button" variant="outline" className="flex-1" disabled={step === 'uploading'} onClick={() => setStep('crop')}>
                Ajustar
              </Button>
              <Button type="button" variant="primary" className="flex-1" loading={step === 'uploading'} onClick={save}>
                {step === 'uploading' ? 'Guardando…' : 'Guardar foto'}
              </Button>
            </div>
          </div>
        )}
        {step === 'problem' && info && (
          <div className="flex flex-col gap-3">
            <Notice tone={info.tone} icon={info.icon} role="alert" title={info.title}>
              {info.text}
            </Notice>
            <Button type="button" variant="primary" onClick={() => onProblemAction(info.primary)}>
              {info.primary === 'gallery' ? 'Elegir de la galería' : 'Reintentar'}
            </Button>
            {info.retry && (
              <Button type="button" variant="outline" onClick={() => onProblemAction(info.retry)}>
                Reintentar
              </Button>
            )}
            <Button type="button" variant="outline" onClick={close}>
              Cancelar
            </Button>
          </div>
        )}
      </Overlay>

      <ConfirmActionDialog
        open={removing}
        onOpenChange={setRemoving}
        title="¿Quitar tu foto?"
        description="Vas a volver a ver tus iniciales en lugar de la foto."
        confirmLabel="Quitar foto"
        pending={quitar.isPending}
        onConfirm={remove}
        onCloseAutoFocus={(event) => {
          event.preventDefault();
          triggerRef.current?.focus();
        }}
      />
    </div>
  );
}
