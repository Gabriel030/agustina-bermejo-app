import { HttpResponse } from 'msw';

export function fakeRecipients(count) {
  return Array.from({ length: count }, (_, index) => {
    const number = String(index + 1).padStart(3, '0');
    return { studentId: index + 1, file: `L-${number}`, name: `Alumno ${number}`, readAt: null };
  });
}

export function recipientsPageResponse(request, allRecipients) {
  const url = new URL(request.url);
  const page = Number(url.searchParams.get('page') ?? 0);
  const size = Math.min(Number(url.searchParams.get('size') ?? 200), 500);
  const search = (url.searchParams.get('search') ?? '').toLowerCase();
  const matching = allRecipients.filter(
    (recipient) => !search || recipient.name.toLowerCase().includes(search) || recipient.file.toLowerCase().includes(search),
  );
  return HttpResponse.json(matching.slice(page * size, (page + 1) * size), {
    headers: { 'X-Total-Count': String(matching.length) },
  });
}
