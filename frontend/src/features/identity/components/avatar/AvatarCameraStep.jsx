import { useEffect, useRef, useState } from 'react';
import { Loader2, SwitchCamera, X } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { cn } from '@/lib/utils';

const CAPTURE_QUALITY = 0.92;

function failureOf(error) {
  if (error?.name === 'NotAllowedError' || error?.name === 'SecurityError' || error?.name === 'PermissionDeniedError') return 'denied';
  return 'unavailable';
}

export function AvatarCameraStep({ onCancel, onCaptured, onFailed }) {
  const videoRef = useRef(null);
  const streamRef = useRef(null);
  const [facing, setFacing] = useState('user');
  const [ready, setReady] = useState(false);

  useEffect(() => {
    let cancelled = false;
    navigator.mediaDevices
      .getUserMedia({ video: { facingMode: { ideal: facing }, width: { ideal: 1280 }, height: { ideal: 1280 } }, audio: false })
      .then((stream) => {
        if (cancelled) {
          stream.getTracks().forEach((track) => track.stop());
          return;
        }
        streamRef.current = stream;
        const video = videoRef.current;
        if (video) {
          video.srcObject = stream;
          video.play?.().catch(() => {});
        }
        setReady(true);
      })
      .catch((error) => {
        if (!cancelled) onFailed(failureOf(error));
      });
    return () => {
      cancelled = true;
      streamRef.current?.getTracks().forEach((track) => track.stop());
      streamRef.current = null;
    };
  }, [facing, onFailed]);

  function capture() {
    const video = videoRef.current;
    if (!video?.videoWidth) return;
    const side = Math.min(video.videoWidth, video.videoHeight);
    const canvas = document.createElement('canvas');
    canvas.width = side;
    canvas.height = side;
    canvas
      .getContext('2d')
      .drawImage(video, (video.videoWidth - side) / 2, (video.videoHeight - side) / 2, side, side, 0, 0, side, side);
    canvas.toBlob(
      (blob) => blob && onCaptured(new File([blob], 'camera.jpg', { type: 'image/jpeg' })),
      'image/jpeg',
      CAPTURE_QUALITY,
    );
  }

  return (
    <div className="flex h-full flex-col gap-3 text-on-overlay">
      <div className="flex items-center justify-between">
        <Button type="button" variant="ghost" size="icon-lg" onClick={onCancel} aria-label="Cerrar cámara" className="hover:bg-transparent hover:text-on-overlay">
          <X size={22} />
        </Button>
        <p className="text-size-14 font-semibold">{facing === 'user' ? 'Cámara frontal' : 'Cámara trasera'}</p>
        <Button
          type="button"
          variant="ghost"
          size="icon-lg"
          onClick={() => {
            setReady(false);
            setFacing((current) => (current === 'user' ? 'environment' : 'user'));
          }}
          aria-label="Cambiar de cámara"
          className="hover:bg-transparent hover:text-on-overlay"
        >
          <SwitchCamera size={22} />
        </Button>
      </div>
      <div className="flex flex-1 items-center justify-center">
        <div className="relative aspect-square w-full max-w-85 overflow-hidden rounded-control ring-2 ring-on-overlay">
          <video
            ref={videoRef}
            playsInline
            muted
            autoPlay
            aria-label="Vista previa de la cámara"
            className={cn('h-full w-full object-cover', facing === 'user' && '-scale-x-100')}
          />
          {!ready && (
            <div role="status" className="absolute inset-0 flex flex-col items-center justify-center gap-2 text-center text-size-13">
              <Loader2 className="animate-spin" aria-hidden="true" />
              Iniciando la cámara…
              <span className="text-size-12 opacity-80">Si el navegador te lo pide, tocá «Permitir».</span>
            </div>
          )}
        </div>
      </div>
      <p className="text-center text-size-13">Encuadrá tu cara dentro del recuadro</p>
      <div className="flex justify-center pb-4">
        <Button
          type="button"
          variant="ghost"
          size="inline"
          onClick={capture}
          disabled={!ready}
          aria-label="Sacar foto"
          className="size-18 rounded-full border-4 border-on-overlay p-1 hover:bg-transparent"
        >
          <span className="block size-full rounded-full bg-on-overlay" />
        </Button>
      </div>
    </div>
  );
}
