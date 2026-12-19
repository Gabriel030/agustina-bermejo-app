import { useRef, useState } from 'react';
import { ImageUp, Trash2 } from 'lucide-react';
import defaultLogoUrl from '@/assets/default-institute-logo.png';
import { Button } from '@/components/ui/button';
import { describeError } from '@/api/describeError';
import { validateLogoFile } from '@/features/graduation/certificates/lib/certificateTemplate';
import { useTemplateImageUrl, useUploadTemplateLogo } from '@/features/graduation/certificates/hooks/useCertificateTemplate';
import { FieldError } from '@/components/FieldError';

export function TemplateLogoField({ templateKey, logoImageId, readOnly, onChange }) {
  const inputRef = useRef(null);
  const [error, setError] = useState(null);
  const upload = useUploadTemplateLogo(templateKey);
  const imageUrl = useTemplateImageUrl(templateKey, logoImageId);
  const hasLogo = logoImageId != null;

  async function handleFile(event) {
    const file = event.target.files?.[0];
    event.target.value = '';
    if (!file) return;
    const invalid = validateLogoFile(file);
    if (invalid) {
      setError(invalid);
      return;
    }
    setError(null);
    try {
      const image = await upload.mutateAsync(file);
      onChange(image.id);
    } catch (failure) {
      setError(describeError(failure).message);
    }
  }

  return (
    <div className="flex flex-col gap-2">
      <span className="text-size-13 font-semibold text-ink-soft">Logo del instituto</span>
      <div className="flex flex-wrap items-center gap-3">
        <div className="flex h-16 w-28 shrink-0 items-center justify-center overflow-hidden rounded-card border border-dashed border-border bg-muted text-ink-faint">
          {!hasLogo && (
            <img src={defaultLogoUrl} alt="Logo del instituto por defecto" className="h-14 w-auto object-contain" />
          )}
          {hasLogo && imageUrl && (
            <img src={imageUrl} alt="Logo actual del certificado" className="h-14 w-auto object-contain" />
          )}
          {hasLogo && !imageUrl && (
            <ImageUp className="size-5" aria-hidden="true" />
          )}
        </div>
        <div className="flex min-w-0 flex-1 flex-col gap-2">
          <span className="text-size-12-5 text-ink-faint">
            {hasLogo ? 'Logo cargado.' : 'Logo del instituto (por defecto). Subí un PNG de hasta 2 MB para reemplazarlo.'}
          </span>
          {!readOnly && (
            <div className="flex flex-wrap gap-2">
              <input
                ref={inputRef}
                type="file"
                accept="image/png"
                aria-label="Archivo del logo"
                className="sr-only"
                tabIndex={-1}
                onChange={handleFile}
              />
              <Button type="button" variant="outline" size="sm" className="min-h-11 md:min-h-7" loading={upload.isPending} onClick={() => inputRef.current?.click()}>
                {hasLogo ? 'Reemplazar logo' : 'Subir logo'}
              </Button>
              {hasLogo && (
                <Button type="button" variant="ghost" size="sm" className="min-h-11 md:min-h-7" onClick={() => {
                    setError(null);
                    onChange(null);
                  }}>
                  <Trash2 className="size-4" aria-hidden="true" />
                  Quitar logo
                </Button>
              )}
            </div>
          )}
        </div>
      </div>
      {error && (
        <FieldError className="font-medium">
          {error}
        </FieldError>
      )}
    </div>
  );
}
