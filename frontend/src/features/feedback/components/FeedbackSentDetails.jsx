const SENT_ITEMS = [
  'Tu título, detalle e imágenes.',
  'Tu nombre y el mail de tu cuenta, para que el equipo pueda escribirte.',
  'El nombre de la pantalla (si respondés «Sí») y tu rol en esta sesión.',
  'Instituto, ambiente y versión de la app.',
  'Tamaño de pantalla, si usás la app instalada o el navegador, y modo claro u oscuro.',
  'Los últimos errores técnicos de esta sesión, sin datos personales.',
];

export function FeedbackSentDetails() {
  return (
    <details open className="rounded-control border border-border px-3 py-2">
      <summary className="cursor-pointer text-size-14 font-semibold">Qué se envía</summary>
      <ul className="mt-2 flex list-disc flex-col gap-1 pl-5 text-size-13 text-ink-soft">
        {SENT_ITEMS.map((item) => (
          <li key={item}>{item}</li>
        ))}
      </ul>
      <p className="mt-2 text-size-13 text-ink-soft">No enviamos tu DNI, lo que escribiste en otros formularios ni datos de otras personas.</p>
    </details>
  );
}
