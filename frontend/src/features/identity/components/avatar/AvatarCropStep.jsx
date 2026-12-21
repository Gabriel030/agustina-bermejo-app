import { useEffect, useMemo, useRef, useState } from 'react';
import { Minus, Plus } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { clampCropOffset, computeCropRect } from '@/features/identity/lib/avatarImage';

const ZOOM_MIN = 1;
const ZOOM_MAX = 3;
const ZOOM_STEP = 0.25;
const KEY_STEP = 0.02;

export function AvatarCropStep({ file, onPickAnother, onContinue }) {
  const url = useMemo(() => URL.createObjectURL(file), [file]);
  const [size, setSize] = useState(null);
  const [zoom, setZoom] = useState(1);
  const [offset, setOffset] = useState({ offsetX: 0, offsetY: 0 });
  const drag = useRef(null);

  useEffect(() => () => URL.revokeObjectURL(url), [url]);

  function move(next, nextZoom = zoom) {
    if (!size) return;
    setOffset(clampCropOffset({ imageWidth: size.width, imageHeight: size.height, zoom: nextZoom, ...next }));
  }

  function changeZoom(value) {
    const next = Math.min(ZOOM_MAX, Math.max(ZOOM_MIN, value));
    setZoom(next);
    move(offset, next);
  }

  function onPointerDown(event) {
    event.currentTarget.setPointerCapture?.(event.pointerId);
    drag.current = { x: event.clientX, y: event.clientY, width: event.currentTarget.getBoundingClientRect().width, ...offset };
  }

  function onPointerMove(event) {
    if (!drag.current) return;
    const { x, y, width, offsetX, offsetY } = drag.current;
    move({ offsetX: offsetX + (event.clientX - x) / width, offsetY: offsetY + (event.clientY - y) / width });
  }

  function onKeyDown(event) {
    const delta = { ArrowLeft: [-KEY_STEP, 0], ArrowRight: [KEY_STEP, 0], ArrowUp: [0, -KEY_STEP], ArrowDown: [0, KEY_STEP] }[event.key];
    if (!delta) return;
    event.preventDefault();
    move({ offsetX: offset.offsetX + delta[0], offsetY: offset.offsetY + delta[1] });
  }

  const rect = size ? computeCropRect({ imageWidth: size.width, imageHeight: size.height, zoom, ...offset }) : null;
  const scale = rect ? 100 / rect.size : 1;

  return (
    <div className="flex flex-col gap-3">
      <div className="flex items-baseline justify-between">
        <p className="text-size-12 text-ink-faint">Paso 1 de 2</p>
      </div>
      <div
        role="group"
        tabIndex={0}
        aria-label="Recuadro de la foto. Usá las flechas para moverla"
        onPointerDown={onPointerDown}
        onPointerMove={onPointerMove}
        onPointerUp={() => (drag.current = null)}
        onPointerCancel={() => (drag.current = null)}
        onKeyDown={onKeyDown}
        className="relative aspect-square w-full max-w-72 cursor-grab touch-none self-center overflow-hidden rounded-control bg-surface"
      >
        <img
          src={url}
          alt=""
          draggable={false}
          onLoad={(event) => setSize({ width: event.currentTarget.naturalWidth, height: event.currentTarget.naturalHeight })}
          className="absolute max-w-none select-none"
          style={rect ? { width: `${size.width * scale}%`, left: `${-rect.sx * scale}%`, top: `${-rect.sy * scale}%` } : { visibility: 'hidden' }}
        />
        <div aria-hidden="true" className="pointer-events-none absolute inset-0 rounded-control border border-border" />
      </div>
      <p className="text-center text-size-12 text-ink-faint">Arrastrá para mover o usá las flechas. Acercá con el control.</p>
      <div className="flex items-center gap-1">
        <Button type="button" variant="ghost" size="icon" aria-label="Alejar" onClick={() => changeZoom(zoom - ZOOM_STEP)}>
          <Minus />
        </Button>
        <Input
          type="range"
          min={ZOOM_MIN}
          max={ZOOM_MAX}
          step={0.05}
          value={zoom}
          aria-label="Zoom"
          aria-valuetext={`Zoom ${Math.round(zoom * 100)} %`}
          onChange={(event) => changeZoom(Number(event.target.value))}
          className="h-11 min-w-0 flex-1 border-0 bg-transparent p-0 accent-(--accent) dark:bg-transparent"
        />
        <Button type="button" variant="ghost" size="icon" aria-label="Acercar" onClick={() => changeZoom(zoom + ZOOM_STEP)}>
          <Plus />
        </Button>
      </div>
      <div className="flex gap-2">
        <Button type="button" variant="outline" className="flex-1" onClick={onPickAnother}>
          Elegir otra
        </Button>
        <Button
          type="button"
          variant="primary"
          className="flex-1"
          disabled={!size}
          onClick={() => onContinue({ zoom, ...offset })}
        >
          Continuar
        </Button>
      </div>
    </div>
  );
}
