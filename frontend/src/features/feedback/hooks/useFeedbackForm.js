import { useState } from 'react';
import { describeError } from '@/api/describeError';
import { toast } from '@/components/ui/toast-store';
import { useOnlineStatus } from '@/pwa/useOnlineStatus';
import { currentAppVersion, currentFeedbackContext } from '../lib/feedbackClientSource';
import { buildFeedbackFormData, buildFeedbackMeta, fieldErrorsFromSubmitError, validateFeedbackText } from '../lib/feedbackSubmission';
import { useFeedbackImages } from './useFeedbackImages';
import { useSubmitFeedback } from './useSubmitFeedback';

function limitsOf(config) {
  return { maxImages: config.maxImages, maxImageBytes: config.maxImageBytes, maxTotalBytes: config.maxTotalBytes };
}

function sendLabelOf({ isPending, isError }) {
  if (isPending) return 'Enviando…';
  if (isError) return 'Reintentar';
  return 'Enviar';
}

export function useFeedbackForm({ config, screen, activeRole, onSent }) {
  const [title, setTitle] = useState('');
  const [detail, setDetail] = useState('');
  const [aboutScreenChoice, setAboutScreenChoice] = useState(true);
  const [attempted, setAttempted] = useState(false);
  const online = useOnlineStatus();
  const submission = useSubmitFeedback();
  const attachments = useFeedbackImages(limitsOf(config));

  const screenDetected = Boolean(screen?.name);
  const aboutScreen = screenDetected && aboutScreenChoice;
  const textErrors = attempted ? validateFeedbackText({ title, detail }) : {};
  const fieldErrors = { ...textErrors, ...fieldErrorsFromSubmitError(submission.error) };
  const isDirty = title.length > 0 || detail.length > 0 || attachments.images.length > 0;

  function reset() {
    setTitle('');
    setDetail('');
    setAboutScreenChoice(true);
    setAttempted(false);
    attachments.clearImages();
    submission.reset();
  }

  function sendFeedback() {
    const meta = buildFeedbackMeta({
      title,
      detail,
      activeRole,
      aboutScreen,
      screen,
      context: currentFeedbackContext(),
      appVersion: currentAppVersion(),
    });
    submission.mutate(buildFeedbackFormData(meta, attachments.imageFiles), {
      onSuccess: () => {
        toast.success('Gracias, lo recibimos.');
        reset();
        onSent();
      },
    });
  }

  function send() {
    setAttempted(true);
    const errors = validateFeedbackText({ title, detail });
    if (errors.title) return 'title';
    if (errors.detail) return 'detail';
    if (online) sendFeedback();
    return null;
  }

  return {
    title,
    setTitle,
    detail,
    setDetail,
    aboutScreenChoice,
    setAboutScreenChoice,
    screenDetected,
    fieldErrors,
    isDirty,
    online,
    images: attachments.images,
    imageError: attachments.error,
    canAddImage: attachments.canAddImage,
    addImage: attachments.addImage,
    removeImage: attachments.removeImage,
    isSending: submission.isPending,
    sendDisabled: !online || submission.isPending,
    sendLabel: sendLabelOf({ isPending: submission.isPending, isError: submission.isError }),
    submitErrorMessage: submission.isError ? describeError(submission.error).message : null,
    send,
    reset,
  };
}
