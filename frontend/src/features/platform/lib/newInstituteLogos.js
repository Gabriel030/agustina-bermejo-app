import { apiFetch } from '@/api/client';
import { describeError } from '@/api/describeError';
import { INSTITUTE_BRANDING_SLOTS } from '@/features/platform/lib/instituteBranding';

const UPLOAD_FAILURE_MESSAGE = 'No pudimos subir el archivo. Probá de nuevo.';

export function missingLogoSlots(files) {
  return INSTITUTE_BRANDING_SLOTS.filter((slot) => slot.required && !files[slot.kind]);
}

export function missingLogoErrors(files) {
  return Object.fromEntries(missingLogoSlots(files).map((slot) => [slot.kind, 'Elegí un archivo.']));
}

export function chosenLogos(files) {
  return INSTITUTE_BRANDING_SLOTS.filter((slot) => files[slot.kind]).map((slot) => ({ slot, file: files[slot.kind] }));
}

function uploadFailureMessage(failure) {
  return failure?.status === 400 ? describeError(failure).message : UPLOAD_FAILURE_MESSAGE;
}

async function uploadLogo(instituteId, { slot, file }) {
  const body = new FormData();
  body.append('file', file);
  try {
    await apiFetch(`/platform/institutes/${instituteId}/branding/${slot.kind}`, { method: 'PUT', body });
    return null;
  } catch (failure) {
    return { kind: slot.kind, message: uploadFailureMessage(failure) };
  }
}

export async function uploadLogos(instituteId, files) {
  const failures = [];
  for (const logo of chosenLogos(files)) {
    const failure = await uploadLogo(instituteId, logo);
    if (failure) failures.push(failure);
  }
  return failures;
}
