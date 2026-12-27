import { useState } from 'react';
import { useQueryClient } from '@tanstack/react-query';
import { toast } from '@/components/ui/toast-store';
import { validateBrandingFile } from '@/lib/brandingSlots';
import { useUpdateInstitute } from '@/features/platform/hooks/useUpdateInstitute';
import { instituteBrandingKey } from '@/features/platform/hooks/useInstituteBranding';
import { INSTITUTE_BRANDING_SLOTS } from '@/features/platform/lib/instituteBranding';
import { instituteErrorMessage } from '@/features/platform/lib/instituteView';
import { uploadLogos } from '@/features/platform/lib/newInstituteLogos';

const WEB_ADDRESS_PATTERN = /^https?:\/\/\S+$/;

function dataErrorsOf(name, webAddress) {
  const errors = {};
  if (!name.trim()) errors.name = 'Ingresá el nombre del instituto.';
  if (!WEB_ADDRESS_PATTERN.test(webAddress.trim())) errors.webAddress = 'Ingresá una dirección que empiece con https://';
  return errors;
}

function changesOf(institute, name, webAddress, logos) {
  const changes = [];
  if (name.trim() !== institute.name) changes.push({ label: 'Nombre', detail: `${institute.name} → ${name.trim()}` });
  if (webAddress.trim() !== institute.webAddress) changes.push({ label: 'Dirección web', detail: `${institute.webAddress} → ${webAddress.trim()}` });
  INSTITUTE_BRANDING_SLOTS.filter((slot) => logos[slot.kind]).forEach((slot) => changes.push({ label: slot.title, detail: `Archivo nuevo: ${logos[slot.kind].name}` }));
  return changes;
}

export function useInstituteDraft(institute) {
  const queryClient = useQueryClient();
  const updateInstitute = useUpdateInstitute(institute.id);
  const [name, setName] = useState(institute.name);
  const [webAddress, setWebAddress] = useState(institute.webAddress);
  const [logos, setLogos] = useState({});
  const [errors, setErrors] = useState({});
  const [logoErrors, setLogoErrors] = useState({});
  const [applyError, setApplyError] = useState(null);
  const [applying, setApplying] = useState(false);
  const changes = changesOf(institute, name, webAddress, logos);

  function stageLogo(slot, file) {
    const problem = validateBrandingFile(slot, file);
    setLogoErrors((current) => ({ ...current, [slot.kind]: problem }));
    if (!problem) setLogos((current) => ({ ...current, [slot.kind]: file }));
  }

  function unstageLogo(kind) {
    setLogos((current) => ({ ...current, [kind]: undefined }));
    setLogoErrors((current) => ({ ...current, [kind]: null }));
  }

  function discard() {
    setName(institute.name);
    setWebAddress(institute.webAddress);
    setLogos({});
    setErrors({});
    setLogoErrors({});
    setApplyError(null);
    updateInstitute.reset();
  }

  async function applyData() {
    const nextErrors = dataErrorsOf(name, webAddress);
    setErrors(nextErrors);
    if (Object.keys(nextErrors).length > 0) return false;
    const dataChanged = name.trim() !== institute.name || webAddress.trim() !== institute.webAddress;
    if (!dataChanged) return true;
    try {
      await updateInstitute.mutateAsync({ name: name.trim(), webAddress: webAddress.trim() });
      return true;
    } catch (failure) {
      setApplyError(instituteErrorMessage(failure));
      return false;
    }
  }

  async function applyLogos() {
    const failures = await uploadLogos(institute.id, logos);
    queryClient.invalidateQueries({ queryKey: instituteBrandingKey(institute.id) });
    const failedKinds = failures.map((failure) => failure.kind);
    setLogos((current) => Object.fromEntries(Object.entries(current).filter(([kind]) => failedKinds.includes(kind))));
    setLogoErrors(Object.fromEntries(failures.map((failure) => [failure.kind, failure.message])));
    return failures.length === 0;
  }

  async function apply() {
    setApplying(true);
    setApplyError(null);
    const dataApplied = await applyData();
    const logosApplied = dataApplied && (await applyLogos());
    setApplying(false);
    if (logosApplied) toast.success('Cambios enviados al instituto');
    return dataApplied && logosApplied;
  }

  return { name, setName, webAddress, setWebAddress, logos, errors, logoErrors, applyError, applying, changes, stageLogo, unstageLogo, discard, apply };
}
