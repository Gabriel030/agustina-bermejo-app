export const SECTION_TITLES = {
  HOW_IT_IS_STUDIED: 'Así se cursa',
  STUDY_PLAN: 'Plan de estudio',
  CERTIFICATE_AND_OUTCOMES: 'Certificado y salida laboral',
  FAQ: 'Preguntas frecuentes',
};

export const SLUG_PATTERN = /^[a-z0-9]+(-[a-z0-9]+)*$/;

const TEXT_FIELDS = [
  ['tagline', 'Frase corta'],
  ['slug', 'Dirección de la página'],
  ['howItIsStudied', 'Así se cursa'],
  ['practicePlaces', 'Lugares de práctica'],
  ['planNote', 'Aclaración del plan'],
];

const FLAG_FIELDS = [
  ['featured', 'Destacar en la portada'],
  ['showSeats', 'Mostrar cupos'],
];

export function toWebDraft(content) {
  return {
    ...content,
    ...Object.fromEntries(TEXT_FIELDS.map(([key]) => [key, content[key] ?? ''])),
    faqs: content.faqs.map((faq) => ({ ...faq })),
    sections: content.sections.map((section) => ({ ...section })),
  };
}

export function toWebPayload(draft) {
  return {
    ...draft,
    ...Object.fromEntries(TEXT_FIELDS.map(([key]) => [key, draft[key].trim() || null])),
    faqs: draft.faqs
      .map(({ question, answer }) => ({ question: question.trim(), answer: answer.trim() }))
      .filter((faq) => faq.question || faq.answer),
  };
}

export function validateWebDraft(draft) {
  const errors = {};
  const slug = draft.slug.trim();
  if (slug && !SLUG_PATTERN.test(slug)) {
    errors.slug = 'Usá minúsculas sin acentos, números y guiones.';
  }
  if (draft.faqs.some((faq) => !faq.question.trim() !== !faq.answer.trim())) {
    errors.faqs = 'Cada pregunta necesita su respuesta.';
  }
  return errors;
}

const yesNo = (value) => (value ? 'Sí' : 'No');
const faqText = (faqs) => faqs.map((faq) => `${faq.question} ${faq.answer}`).join(' · ') || null;
const sectionOrder = (sections) => sections.map((section) => SECTION_TITLES[section.key]).join(' · ');
const visibleSections = (sections) =>
  sections.filter((section) => section.visible).map((section) => SECTION_TITLES[section.key]).join(' · ') || 'Ninguna';

export function buildWebChangeRows(content, draft) {
  const before = toWebPayload(toWebDraft(content));
  const after = toWebPayload(draft);
  const candidates = [
    ...TEXT_FIELDS.map(([key, label]) => ({ key, label, today: before[key], next: after[key] })),
    ...FLAG_FIELDS.map(([key, label]) => ({ key, label, today: yesNo(before[key]), next: yesNo(after[key]) })),
    { key: 'faqs', label: 'Preguntas frecuentes', today: faqText(before.faqs), next: faqText(after.faqs) },
    { key: 'order', label: 'Orden de las secciones', today: sectionOrder(before.sections), next: sectionOrder(after.sections) },
    { key: 'visibility', label: 'Secciones visibles', today: visibleSections(before.sections), next: visibleSections(after.sections) },
  ];
  return candidates.filter((row) => row.today !== row.next);
}
