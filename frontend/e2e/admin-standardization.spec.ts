import { expect, Page, test } from '@playwright/test';
import {
  ADMIN_USER,
  jsonOk,
  MOCK_GTT_MODULES,
  MOCK_GTT_TRIGGERS,
  MOCK_HARM_SEVERITIES,
  PROFESSOR_USER,
  seedAuthSession,
  STUDENT_USER,
} from './support/api-mocks';

const buildPage = <T>(content: T[]) => ({
  content,
  page: 0,
  size: 10,
  totalElements: content.length,
  totalPages: 1,
  first: true,
  last: true,
});

const MOCK_CLASSES = [
  {
    id: 'class-e2e-1',
    subjectName: 'Enfermagem Hospitalar',
    classCode: 'T01',
    academicPeriod: '2026.2',
    formattedName: 'Enfermagem Hospitalar - T01 - 2026.2',
    professorId: PROFESSOR_USER.id,
    professorName: PROFESSOR_USER.fullName,
    professorEmail: PROFESSOR_USER.email,
    studentCount: 1,
    isClosed: false,
    createdAt: '2026-09-01T00:00:00Z',
  },
];

const assertNoHorizontalOverflow = async (page: Page) => {
  const hasOverflow = await page.evaluate(
    () => document.documentElement.scrollWidth > window.innerWidth + 1
  );
  expect(hasOverflow).toBe(false);
};

test.describe('Jornada 5 — Padronização UI, Páginas Dedicadas e Paridade Mobile/Desktop (ADMIN)', () => {
  test.beforeEach(async ({ page }) => {
    await seedAuthSession(page, ADMIN_USER);

    await page.route('**/api/**', async (route) => {
      const url = route.request().url();

      if (url.includes('/api/profile')) {
        await route.fulfill(jsonOk(ADMIN_USER));
        return;
      }
      if (url.includes('/api/gtt/modules/catalog')) {
        await route.fulfill(jsonOk(MOCK_GTT_MODULES));
        return;
      }
      if (url.includes('/api/gtt/modules')) {
        await route.fulfill(jsonOk(buildPage(MOCK_GTT_MODULES)));
        return;
      }
      if (url.includes('/api/gtt/triggers')) {
        await route.fulfill(jsonOk(buildPage(MOCK_GTT_TRIGGERS)));
        return;
      }
      if (url.includes('/api/gtt/severities')) {
        await route.fulfill(
          jsonOk(
            buildPage(
              MOCK_HARM_SEVERITIES.map((s) => ({
                ...s,
                name: `Categoria ${s.categoryLetter}`,
              }))
            )
          )
        );
        return;
      }
      if (url.includes('/api/users')) {
        await route.fulfill(jsonOk(buildPage([ADMIN_USER, PROFESSOR_USER, STUDENT_USER])));
        return;
      }
      if (url.includes('/api/academic/classes')) {
        await route.fulfill(jsonOk(buildPage(MOCK_CLASSES)));
        return;
      }

      await route.fulfill(jsonOk({}));
    });
  });

  test('navega pelas telas administrativas e formulários dedicados com zero overflow e paridade mobile', async ({
    page,
  }, testInfo) => {
    const isMobile = testInfo.project.name !== 'desktop-chromium';

    // 1. Módulos GTT + fluxo de página dedicada /admin/gtt/modules/new
    await page.goto('/admin/gtt/modules');
    await expect(page.getByRole('heading', { name: 'Módulos GTT' })).toBeVisible();
    await assertNoHorizontalOverflow(page);

    if (isMobile) {
      const mobileList = page.locator('.sigea-mobile-list');
      await expect(mobileList).toBeVisible();
      await expect(page.locator('.sigea-table-wrapper')).toBeHidden();
      await expect(mobileList.getByRole('button', { name: 'Editar' }).first()).toBeVisible();
      await expect(mobileList.getByRole('button', { name: 'Excluir' }).first()).toBeVisible();
    } else {
      await expect(page.locator('.sigea-table-wrapper')).toBeVisible();
      await expect(page.locator('.sigea-mobile-list')).toBeHidden();
    }

    await page.getByRole('button', { name: 'Novo Módulo' }).click();
    await expect(page).toHaveURL(/\/admin\/gtt\/modules\/new$/);
    await expect(page.locator('[role="dialog"]')).toHaveCount(0);
    await expect(page.getByRole('heading', { name: 'Novo Módulo GTT' })).toBeVisible();
    await assertNoHorizontalOverflow(page);

    await page.locator('app-page-header').getByRole('button', { name: 'Voltar' }).click();
    await expect(page).toHaveURL(/\/admin\/gtt\/modules$/);

    // 2. Gatilhos Clínicos e Gravidades NCC MERP
    await page.goto('/admin/gtt/triggers');
    await expect(page.getByRole('heading', { name: 'Gatilhos Clínicos (IHI-GTT)' })).toBeVisible();
    await assertNoHorizontalOverflow(page);

    await page.goto('/admin/gtt/severities');
    await expect(page.getByRole('heading', { name: 'Gravidades NCC MERP' })).toBeVisible();
    await assertNoHorizontalOverflow(page);

    // 3. Gestão de Usuários + fluxo de página dedicada /users/new
    await page.goto('/users');
    await expect(page.getByRole('heading', { name: 'Gestão de Usuários' })).toBeVisible();
    await assertNoHorizontalOverflow(page);

    if (isMobile) {
      const mobileList = page.locator('.sigea-mobile-list');
      await expect(mobileList).toBeVisible();
      await expect(page.locator('.sigea-table-wrapper')).toBeHidden();
      await expect(mobileList.getByRole('button', { name: 'Editar' }).first()).toBeVisible();
      await expect(mobileList.getByRole('button', { name: 'Redefinir Senha' }).first()).toBeVisible();
    }

    await page.getByRole('button', { name: 'Novo Usuário' }).click();
    await expect(page).toHaveURL(/\/users\/new$/);
    await expect(page.locator('[role="dialog"]')).toHaveCount(0);
    await expect(page.getByRole('heading', { name: 'Novo Usuário' })).toBeVisible();
    await assertNoHorizontalOverflow(page);

    await page.locator('app-page-header').getByRole('button', { name: 'Voltar' }).click();
    await expect(page).toHaveURL(/\/users$/);

    // 4. Turmas Acadêmicas + página dedicada /academic/classes/new
    await page.goto('/academic/classes');
    await expect(page.getByRole('heading', { name: 'Turmas Acadêmicas' })).toBeVisible();
    await assertNoHorizontalOverflow(page);

    if (isMobile) {
      const mobileList = page.locator('.sigea-mobile-list');
      await expect(mobileList).toBeVisible();
      await expect(page.locator('.sigea-table-wrapper')).toBeHidden();
      await expect(mobileList.getByRole('button', { name: 'Ver Turma' }).first()).toBeVisible();
      await expect(mobileList.getByRole('button', { name: 'Dashboard GTT' }).first()).toBeVisible();
      await expect(mobileList.getByRole('button', { name: 'Editar' }).first()).toBeVisible();
      await expect(mobileList.getByRole('button', { name: 'Excluir' }).first()).toBeVisible();
    }

    await page.goto('/academic/classes/new');
    await expect(page.getByRole('heading', { name: 'Nova Turma Acadêmica' })).toBeVisible();
    await assertNoHorizontalOverflow(page);

    // 5. Meu Perfil
    await page.goto('/profile');
    await expect(page.getByRole('heading', { name: 'Meu Perfil' })).toBeVisible();
    await assertNoHorizontalOverflow(page);
  });
});
