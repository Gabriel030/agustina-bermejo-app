import { test, expect } from '@playwright/test';
import { BackendApi } from '../../fixtures/api.js';
import {
  SEEDED_LEADS,
  SEED_WAIT_MS,
  acceptInstitutionalNotices,
  activeProspectCount,
  findProspectByLastName,
  todayIso,
  uniqueSuffix,
  waitForCrmSeed,
} from '../../fixtures/crm.js';
import { signedInPage } from '../../fixtures/session.js';

const ADMINISTRATIVE_HOME = /\/administrativo\/inicio$/;
const DIRECTOR_HOME = /\/director\/inicio$/;
const BUDGET_PERIOD = 'year=2026&quarter=4';
const STAGE_COLUMNS = ['Nuevo', 'Contactado', 'Reunión', 'Documentación', 'Solicitud enviada', 'Inscripto'];

test.describe('@flow crm', () => {
  test.describe.configure({ mode: 'serial' });

  const created = {
    lastName: `Prueba${uniqueSuffix()}`,
    firstName: 'Camila',
    contactNote: `Llamada de seguimiento ${uniqueSuffix()}`,
    taskDescription: `Enviar plan de estudios ${uniqueSuffix()}`,
    prospectId: null,
  };
  async function openAs(browser, role, home, path) {
    const session = await signedInPage(browser, role, home);
    await session.page.goto(path);
    return session;
  }

  function fullName() {
    return `${created.lastName}, ${created.firstName}`;
  }

  async function searchInTable(page, label, text) {
    await page.getByRole('searchbox', { name: label }).fill(text);
  }

  test.beforeAll(async ({ request }) => {
    test.setTimeout(SEED_WAIT_MS + 60_000);
    await waitForCrmSeed(request);
    await acceptInstitutionalNotices(await BackendApi.as(request, 'administrativo'));
    await acceptInstitutionalNotices(await BackendApi.as(request, 'director'));
  });

  test('administrativeSummaryShowsTheFunnelBuiltFromTheSeededProspects', async ({ browser, request }) => {
    const administrative = await BackendApi.as(request, 'administrativo');
    const { context, page } = await openAs(browser, 'administrativo', ADMINISTRATIVE_HOME, '/administrativo/crm/resumen');

    await expect(page.getByRole('heading', { name: 'Resumen', level: 1 })).toBeVisible();
    const active = await activeProspectCount(administrative);
    expect(active).toBeGreaterThanOrEqual(SEEDED_LEADS - 1);
    await expect(page.getByRole('link', { name: new RegExp(`^Interesados activos\\s*${active}\\b`) })).toBeVisible();
    for (const title of ['Embudo', 'Por responsable', 'Por origen', 'Nuevos por mes', 'Motivos de pérdida', 'Primer contacto']) {
      await expect(page.getByText(title, { exact: true }).first()).toBeVisible();
    }
    await expect(page.getByText('Todavía no hay interesados', { exact: true })).toHaveCount(0);
    await expect(page.getByText('Todavía no hay contactos registrados')).toHaveCount(0);
    await context.close();
  });

  test('boardShowsEveryStageAndOpensTheSeededProspectInThePanel', async ({ browser }) => {
    const { context, page } = await openAs(browser, 'administrativo', ADMINISTRATIVE_HOME, '/administrativo/crm/tablero');

    await expect(page.getByRole('heading', { name: 'Tablero', level: 1 })).toBeVisible();
    for (const column of STAGE_COLUMNS) {
      await expect(page.getByRole('heading', { name: column, level: 2, exact: true })).toBeVisible();
    }
    const contactedColumn = page.getByRole('region', { name: 'Contactado' });
    await contactedColumn.getByRole('button').first().click();
    const panel = page.getByRole('dialog');
    await expect(panel.getByLabel('Etapa')).toHaveValue('CONTACTED');
    await expect(panel.getByRole('tab', { name: 'Contactos' })).toBeVisible();
    await expect(panel.getByRole('tab', { name: 'Tareas' })).toBeVisible();
    await page.keyboard.press('Escape');
    await expect(page.getByRole('dialog')).toHaveCount(0);
    await context.close();
  });

  test('prospectListShowsTheSeededLeadsInEachStageAndFiltersBySearch', async ({ browser }) => {
    const { context, page } = await openAs(browser, 'administrativo', ADMINISTRATIVE_HOME, '/administrativo/crm/interesados');

    await expect(page.getByRole('heading', { name: 'Interesados', level: 1 })).toBeVisible();
    const expectedStages = [
      ['Benedetti', /Benedetti, Lucía/, 'Contactado'],
      ['Quiroga', /Quiroga, Matías/, 'Reunión'],
      ['Arce', /Arce, Carolina/, 'Documentación'],
      ['Salas', /Salas, Federico/, 'Solicitud enviada'],
      ['Maidana', /Maidana, Rodrigo/, 'Perdido'],
      ['Correa', /Correa, Eliana/, 'Nuevo'],
    ];
    for (const [search, name, stage] of expectedStages) {
      await searchInTable(page, 'Buscar interesados', search);
      await expect(page.getByRole('row', { name })).toContainText(stage);
      await expect(page.getByRole('row', { name: /Quiroga, Matías/ })).toHaveCount(search === 'Quiroga' ? 1 : 0);
    }
    await searchInTable(page, 'Buscar interesados', 'Benedetti');
    await page.getByRole('row', { name: /Benedetti, Lucía/ }).click();
    const panel = page.getByRole('dialog');
    await expect(panel.getByText('Primer contacto: consulta por la carrera y los horarios de cursada.').first()).toBeVisible();
    await expect(panel.getByText('Se le envió el plan de estudios y el detalle de aranceles.')).toBeVisible();
    await panel.getByRole('tab', { name: 'Tareas' }).click();
    await expect(panel.getByText('Llamar para confirmar interés en la inscripción')).toBeVisible();
    await expect(panel.getByText('Enviar documentación requerida por mail')).toBeVisible();
    await expect(panel.getByText('Vencida')).toBeVisible();
    await context.close();
  });

  test('staffCreatesAProspectThroughTheRegistrationWizardAndItAppearsAsNew', async ({ browser, request }) => {
    const administrative = await BackendApi.as(request, 'administrativo');
    const { context, page } = await openAs(browser, 'administrativo', ADMINISTRATIVE_HOME, '/administrativo/crm/interesados');

    await page.getByRole('link', { name: 'Nuevo interesado' }).click();
    await expect(page).toHaveURL(/\/administrativo\/alumnos\/nuevo$/);
    await page.getByLabel('Nombre', { exact: true }).fill(created.firstName);
    await page.getByLabel('Apellido', { exact: true }).fill(created.lastName);
    await page.getByLabel('Email', { exact: true }).fill(`${created.lastName.toLowerCase()}@interesados.e2e.local`);
    await page.getByRole('button', { name: 'Siguiente' }).click();
    await expect(page.getByRole('heading', { name: 'Documentos' })).toBeVisible();

    const prospect = await findProspectByLastName(administrative, created.lastName);
    expect(prospect).toBeTruthy();
    expect(prospect.stage).toBe('NEW');
    created.prospectId = prospect.id;

    await page.goto('/administrativo/crm/interesados');
    await searchInTable(page, 'Buscar interesados', created.lastName);
    await expect(page.getByRole('row', { name: new RegExp(created.lastName) })).toContainText('Nuevo');
    await context.close();
  });

  test('staffRegistersAContactAndTheTimelineAndTheApiKeepIt', async ({ browser, request }) => {
    const administrative = await BackendApi.as(request, 'administrativo');
    const { context, page } = await openAs(browser, 'administrativo', ADMINISTRATIVE_HOME, '/administrativo/crm/interesados');
    await searchInTable(page, 'Buscar interesados', created.lastName);
    await page.getByRole('row', { name: new RegExp(created.lastName) }).click();

    const panel = page.getByRole('dialog', { name: fullName() });
    await expect(panel.getByText('Todavía no hay contactos registrados.')).toBeVisible();
    await panel.getByRole('button', { name: 'Registrar contacto' }).click();
    const dialog = page.getByRole('dialog', { name: 'Registrar contacto' });
    await dialog.getByLabel('Tipo').selectOption('CALL');
    await dialog.getByLabel('Qué se habló').fill(created.contactNote);
    await dialog.getByRole('button', { name: 'Guardar' }).click();

    await expect(page.getByText('Contacto registrado')).toBeVisible();
    await expect(panel.getByText(created.contactNote)).toBeVisible();
    const { body: contacts } = await administrative.get(`/prospects/${created.prospectId}/contacts?page=0&size=10`);
    expect(contacts.items.map((contact) => contact.note)).toContain(created.contactNote);
    await context.close();
  });

  test('staffCreatesATaskForTodayAndItIsListedAsPending', async ({ browser, request }) => {
    const administrative = await BackendApi.as(request, 'administrativo');
    const { context, page } = await openAs(browser, 'administrativo', ADMINISTRATIVE_HOME, '/administrativo/crm/interesados');
    await searchInTable(page, 'Buscar interesados', created.lastName);
    await page.getByRole('row', { name: new RegExp(created.lastName) }).click();

    const panel = page.getByRole('dialog', { name: fullName() });
    await panel.getByRole('tab', { name: 'Tareas' }).click();
    await expect(panel.getByText('No hay tareas para este interesado.')).toBeVisible();
    await panel.getByRole('button', { name: 'Nueva tarea' }).click();
    const dialog = page.getByRole('dialog', { name: 'Nueva tarea' });
    await dialog.getByLabel('Qué hay que hacer').fill(created.taskDescription);
    await dialog.getByLabel('Fecha').fill(todayIso());
    const assignee = dialog.getByLabel('Responsable');
    if ((await assignee.inputValue()) === '') {
      await assignee.selectOption({ index: 1 });
    }
    await dialog.getByRole('button', { name: 'Guardar' }).click();

    await expect(page.getByText('Tarea creada')).toBeVisible();
    await expect(panel.getByText(created.taskDescription)).toBeVisible();
    await expect(panel.getByText('Pendiente')).toBeVisible();
    const { body: tasks } = await administrative.get(`/prospects/${created.prospectId}/tasks?page=0&size=10`);
    expect(tasks.items.find((task) => task.description === created.taskDescription).status).toBe('OPEN');
    await context.close();
  });

  test('staffMovesTheProspectToContactedAndTheStageIsPersisted', async ({ browser, request }) => {
    const administrative = await BackendApi.as(request, 'administrativo');
    const { context, page } = await openAs(browser, 'administrativo', ADMINISTRATIVE_HOME, '/administrativo/crm/interesados');
    await searchInTable(page, 'Buscar interesados', created.lastName);
    await page.getByRole('row', { name: new RegExp(created.lastName) }).click();

    const panel = page.getByRole('dialog', { name: fullName() });
    await expect(panel.getByLabel('Etapa')).toHaveValue('NEW');
    await panel.getByLabel('Etapa').selectOption('CONTACTED');
    await panel.getByRole('button', { name: 'Guardar cambios' }).click();

    await expect(page.getByText('Seguimiento guardado')).toBeVisible();
    const { body: followUp } = await administrative.get(`/prospects/${created.prospectId}/follow-up`);
    expect(followUp.stage).toBe('CONTACTED');
    await page.keyboard.press('Escape');
    await expect(page.getByRole('row', { name: new RegExp(created.lastName) })).toContainText('Contactado');
    await context.close();
  });

  test('boardNowListsTheMovedProspectUnderContacted', async ({ browser }) => {
    const { context, page } = await openAs(browser, 'administrativo', ADMINISTRATIVE_HOME, '/administrativo/crm/tablero');

    const contactedColumn = page.getByRole('region', { name: 'Contactado' });
    await expect(contactedColumn.getByRole('button', { name: new RegExp(created.lastName) })).toBeVisible();
    await expect(page.getByRole('region', { name: 'Nuevo' }).getByRole('button', { name: new RegExp(created.lastName) })).toHaveCount(0);
    await context.close();
  });

  test('myTasksListsOverdueAndTodayTasksAndCompletingOnePersistsIt', async ({ browser, request }) => {
    const administrative = await BackendApi.as(request, 'administrativo');
    const { context, page } = await openAs(browser, 'administrativo', ADMINISTRATIVE_HOME, '/administrativo/crm/mis-tareas');

    await expect(page.getByRole('heading', { name: 'Mis tareas', level: 1 })).toBeVisible();
    await expect(page.getByText('Vencida', { exact: true }).first()).toBeVisible();
    const row = page.getByRole('row', { name: new RegExp(created.taskDescription) });
    await expect(row).toContainText('Hoy');
    await row.getByRole('button', { name: `Completar: ${created.taskDescription}` }).click();

    await expect(page.getByText('Tarea marcada como hecha')).toBeVisible();
    await expect(page.getByRole('row', { name: new RegExp(created.taskDescription) })).toHaveCount(0);
    const { body: tasks } = await administrative.get(`/prospects/${created.prospectId}/tasks?page=0&size=10`);
    const completed = tasks.items.find((task) => task.description === created.taskDescription);
    expect(completed.status).toBe('DONE');
    await context.close();
  });

  test('summaryReflectsTheNewProspectAndItsContactedStage', async ({ browser, request }) => {
    const administrative = await BackendApi.as(request, 'administrativo');
    const { context, page } = await openAs(browser, 'administrativo', ADMINISTRATIVE_HOME, '/administrativo/crm/resumen');

    const active = await activeProspectCount(administrative);
    await expect(page.getByRole('link', { name: new RegExp(`^Interesados activos\\s*${active}\\b`) })).toBeVisible();
    await context.close();
  });

  test('contactsListShowsSeededAndNewContactsAndOpensTheProspect', async ({ browser }) => {
    const { context, page } = await openAs(browser, 'administrativo', ADMINISTRATIVE_HOME, '/administrativo/crm/contactos');

    await expect(page.getByRole('heading', { name: 'Contactos', level: 1 })).toBeVisible();
    await searchInTable(page, 'Buscar contactos', 'Benedetti');
    await expect(page.getByRole('row', { name: /Lucía Benedetti/ }).first()).toBeVisible();
    await searchInTable(page, 'Buscar contactos', created.lastName);
    const row = page.getByRole('row', { name: new RegExp(created.lastName) });
    await expect(row).toContainText(created.contactNote);
    await expect(row).toContainText('Llamada');
    await row.click();
    await expect(page).toHaveURL(/\/administrativo\/crm\/interesados\?open=\d+/);
    await expect(page.getByRole('dialog').filter({ hasText: created.lastName })).toBeVisible();
    await context.close();
  });

  test('administrativeBudgetIsReadOnlyAndListsTheSeededCategories', async ({ browser }) => {
    const { context, page } = await openAs(browser, 'administrativo', ADMINISTRATIVE_HOME, `/administrativo/crm/presupuesto?${BUDGET_PERIOD}`);

    await expect(page.getByRole('heading', { name: 'Presupuesto', level: 1 })).toBeVisible();
    await expect(page.getByText('Tope total')).toBeVisible();
    for (const category of ['Matrícula', 'Cuotas (beca)', 'Curso']) {
      await expect(page.getByRole('row', { name: category })).toBeVisible();
    }
    await expect(page.getByRole('button', { name: 'Cargar presupuesto' })).toHaveAttribute('aria-disabled', 'true');
    await expect(page.getByRole('button', { name: 'Editar tope de Curso' })).toBeDisabled();
    await context.close();
  });

  test('directorBudgetShowsMovementsAndEditingTheLimitIsPersisted', async ({ browser, request }) => {
    const director = await BackendApi.as(request, 'director');
    const { context, page } = await openAs(browser, 'director', DIRECTOR_HOME, `/director/crm/presupuesto?${BUDGET_PERIOD}`);

    await expect(page.getByRole('heading', { name: 'Presupuesto', level: 1 })).toBeVisible();
    await page.getByRole('link', { name: 'Ver movimientos de Matrícula' }).click();
    await expect(page).toHaveURL(/\/director\/crm\/presupuesto\/\d+/);
    for (const type of ['Reserva', 'Consumo', 'Liberación']) {
      await expect(page.getByRole('row', { name: new RegExp(type) }).first()).toBeVisible();
    }

    await page.goto(`/director/crm/presupuesto?${BUDGET_PERIOD}`);
    await page.getByRole('button', { name: 'Editar tope de Curso' }).click();
    const dialog = page.getByRole('dialog', { name: 'Editar tope' });
    await dialog.getByLabel('Tope en pesos').fill('450000');
    await dialog.getByRole('button', { name: 'Guardar' }).click();

    await expect(page.getByText('Tope actualizado')).toBeVisible();
    const { body: budgets } = await director.get('/discount-budgets?page=0&size=50');
    const course = budgets.items.find((budget) => budget.category === 'COURSE' && budget.year === 2026 && budget.quarter === 4);
    expect(Number(course.limit.amount)).toBe(450000);
    await context.close();
  });

  test('directorSeesEveryCrmScreenWithSeededData', async ({ browser }) => {
    const { context, page } = await openAs(browser, 'director', DIRECTOR_HOME, '/director/crm/resumen');
    await expect(page.getByRole('heading', { name: 'Resumen', level: 1 })).toBeVisible();
    await expect(page.getByText('Interesados activos')).toBeVisible();

    await page.goto('/director/crm/tablero');
    await expect(page.getByRole('region', { name: 'Contactado' }).getByRole('button').first()).toBeVisible();

    await page.goto('/director/crm/interesados');
    await searchInTable(page, 'Buscar interesados', 'Salas');
    await expect(page.getByRole('row', { name: /Salas, Federico/ })).toContainText('Solicitud enviada');

    await page.goto('/director/crm/mis-tareas');
    await expect(page.getByRole('heading', { name: 'Mis tareas', level: 1 })).toBeVisible();
    await expect(page.getByText('Solo las que te asignaron a vos.')).toBeVisible();

    await page.goto('/director/crm/contactos');
    await searchInTable(page, 'Buscar contactos', 'Bustos');
    await expect(page.getByRole('row', { name: /Natalia Bustos/ }).first()).toBeVisible();

    await page.goto(`/director/crm/presupuesto?${BUDGET_PERIOD}`);
    await expect(page.getByRole('row', { name: /Matrícula/ })).toBeVisible();
    await expect(page.getByRole('button', { name: 'Cargar presupuesto' })).not.toHaveAttribute('aria-disabled', 'true');
    await context.close();
  });
});
