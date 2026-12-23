const CAPTURE_ROOT_ID = 'root';
const FEEDBACK_UI_ATTRIBUTE = 'data-feedback-ui';
const SCREEN_CAPTURE_FILE_NAME = 'captura-de-pantalla.png';

function isNotFeedbackUi(node) {
  return !(node instanceof Element && node.hasAttribute(FEEDBACK_UI_ATTRIBUTE));
}

function pageBackgroundColor() {
  return getComputedStyle(document.body).backgroundColor;
}

export async function captureScreenAsFile() {
  const { toBlob } = await import('html-to-image');
  const blob = await toBlob(document.getElementById(CAPTURE_ROOT_ID), {
    filter: isNotFeedbackUi,
    pixelRatio: 1,
    backgroundColor: pageBackgroundColor(),
  });
  if (!blob) throw new Error('La captura salió vacía.');
  return new File([blob], SCREEN_CAPTURE_FILE_NAME, { type: 'image/png' });
}
