import { useEffect, useMemo, useRef } from 'react';
import { ImageUp, TriangleAlert } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { FieldError } from '@/components/FieldError';
import { Notice } from '@/components/Notice';
import { INSTITUTE_BRANDING_SLOTS } from '@/features/platform/lib/instituteBranding';

function useObjectUrls(files) {
  const urls = useMemo(
    () => Object.fromEntries(Object.entries(files).filter(([, file]) => file).map(([kind, file]) => [kind, URL.createObjectURL(file)])),
    [files],
  );
  useEffect(() => () => Object.values(urls).forEach((url) => URL.revokeObjectURL(url)), [urls]);
  return urls;
}

function LogoSlot({ slot, file, previewUrl, error, onPick, onClear }) {
  const inputRef = useRef(null);
  const errorId = `new-institute-logo-${slot.kind}-error`;

  function onFile(event) {
    const picked = event.target.files?.[0];
    event.target.value = '';
    onPick(slot, picked);
  }

  return (
    <li className="flex flex-col gap-2 rounded-card border border-border p-3">
      <span className="font-heading text-size-14 font-semibold text-ink">{slot.title}</span>
      <span className="text-size-12 text-ink-soft">{slot.subtitle}</span>
      <div className={`flex h-20 items-center justify-center rounded-control border border-border ${slot.kind === 'DARK' ? 'bg-ink' : 'bg-surface-alt'}`}>
        {previewUrl ? <img src={previewUrl} alt={`Vista previa de ${slot.title.toLowerCase()}`} className="max-h-16 max-w-full object-contain" /> : <span className="text-size-12 text-ink-faint">Sin elegir</span>}
      </div>
      <span className="text-size-12 text-ink-soft">{slot.spec}</span>
      {slot.note && <span className="text-size-12 text-ink-soft">{slot.note}</span>}
      <input ref={inputRef} type="file" accept={slot.accept} className="sr-only" aria-label={slot.title} aria-describedby={error ? errorId : undefined} onChange={onFile} tabIndex={-1} />
      <div className="flex flex-wrap gap-2">
        <Button type="button" variant="outline" className="min-h-11" onClick={() => inputRef.current?.click()}>
          <ImageUp aria-hidden="true" />
          {file ? 'Cambiar' : 'Elegir archivo'}
        </Button>
        {file && !slot.required && (
          <Button type="button" variant="outline" className="min-h-11" onClick={() => onClear(slot.kind)} aria-label={`Quitar ${slot.title.toLowerCase()}`}>
            Quitar
          </Button>
        )}
      </div>
      <FieldError id={errorId}>{error}</FieldError>
    </li>
  );
}

function PreviewBar({ label, dark, url }) {
  return (
    <div className="flex flex-col gap-1">
      <span className="text-size-12 text-ink-soft">{label}</span>
      <div className={`flex h-12 items-center rounded-control border border-border px-3 ${dark ? 'bg-ink' : 'bg-surface'}`}>
        {url ? <img src={url} alt="" className="max-h-7 max-w-40 object-contain" /> : <span className="text-size-12 text-ink-faint">—</span>}
      </div>
    </div>
  );
}

function LogoPreviews({ urls, name }) {
  const darkUrl = urls.DARK ?? null;
  return (
    <div className="flex flex-col gap-3">
      <h3 className="text-size-14 font-semibold text-ink">Vista previa</h3>
      <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <PreviewBar label="Barra clara" url={urls.LIGHT} />
        <PreviewBar label="Barra oscura" dark url={darkUrl} />
        <div className="flex flex-col gap-1">
          <span className="text-size-12 text-ink-soft">Pantalla del celular</span>
          <div className="flex h-12 items-center gap-2 rounded-control border border-border px-3">
            {urls.ICON ? <img src={urls.ICON} alt="" className="size-7 rounded-control object-cover" /> : <span className="size-7 rounded-control bg-surface-alt" />}
            <span className="truncate text-size-12 text-ink">{name.trim() || 'Instituto'}</span>
          </div>
        </div>
        <div className="flex flex-col gap-1">
          <span className="text-size-12 text-ink-soft">Pestaña</span>
          <div className="flex h-12 items-center gap-2 rounded-control border border-border px-3">
            {urls.ICON ? <img src={urls.ICON} alt="" className="size-4 object-cover" /> : <span className="size-4 rounded-sm bg-surface-alt" />}
            <span className="text-size-12 text-ink">Inicio</span>
          </div>
        </div>
      </div>
      {urls.LIGHT && !darkUrl && (
        <Notice tone="warning" icon={TriangleAlert} role="status">
          Sin logo oscuro, en modo oscuro se usa el principal sobre una chapa clara. Puede verse mal si es de letras oscuras.
        </Notice>
      )}
    </div>
  );
}

export function NewInstituteLogos({ files, errors, name, onPick, onClear }) {
  const urls = useObjectUrls(files);
  return (
    <div className="flex flex-col gap-4">
      <ul aria-label="Logos del instituto" className="grid gap-3 md:grid-cols-3">
        {INSTITUTE_BRANDING_SLOTS.map((slot) => (
          <LogoSlot key={slot.kind} slot={slot} file={files[slot.kind]} previewUrl={urls[slot.kind]} error={errors[slot.kind]} onPick={onPick} onClear={onClear} />
        ))}
      </ul>
      <LogoPreviews urls={urls} name={name} />
    </div>
  );
}
