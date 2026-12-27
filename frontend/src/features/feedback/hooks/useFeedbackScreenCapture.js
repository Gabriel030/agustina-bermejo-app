import { useEffect, useRef, useState } from 'react';
import { captureScreenAsFile } from '@/lib/screenCapture';
import { SCREEN_CAPTURE_FAILED_MESSAGE } from '../lib/feedbackImageMessages';

function nextPaint() {
  return new Promise((resolve) => requestAnimationFrame(() => requestAnimationFrame(resolve)));
}

export function useFeedbackScreenCapture({ onCapturingChange }) {
  const [capture, setCapture] = useState(null);
  const [captureError, setCaptureError] = useState(null);
  const captureButtonRef = useRef(null);

  useEffect(() => {
    if (!capture) return undefined;
    return () => URL.revokeObjectURL(capture.previewUrl);
  }, [capture]);

  async function captureScreen() {
    setCaptureError(null);
    onCapturingChange(true);
    try {
      await nextPaint();
      const file = await captureScreenAsFile();
      setCapture({ file, previewUrl: URL.createObjectURL(file) });
    } catch {
      setCaptureError(SCREEN_CAPTURE_FAILED_MESSAGE);
    } finally {
      onCapturingChange(false);
    }
  }

  function discardCapture() {
    setCapture(null);
    captureButtonRef.current?.focus();
  }

  function clearCapture() {
    setCapture(null);
    setCaptureError(null);
  }

  return {
    capturedFile: capture?.file ?? null,
    capturePreviewUrl: capture?.previewUrl ?? null,
    captureError,
    captureButtonRef,
    captureScreen,
    discardCapture,
    clearCapture,
  };
}
