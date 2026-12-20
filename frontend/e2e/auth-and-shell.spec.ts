import { expect, test } from '@playwright/test';
import {
  createValidFakeJwt,
  jsonOk,
  MOCK_GTT_MODULES,
  MOCK_GTT_TRIGGERS,
  MOCK_HARM_SEVERITIES,
  STUDENT_USER,
} from './support/api-mocks';

test.describe('Jornada 1 — Login e AppShell responsivo', () => {
  test.beforeEach(async ({ page }) => {
    await page.route('**/api/**', async (route) => {
      const url = route.request().url();
      if (url.includes('/api/auth/login') && route.request().method() === 'POST') {
        await route.fulfill(
          jsonOk({
            token: createValidFakeJwt(STUDENT_USER),
            user: STUDENT_USER,
          })
        );
        return;
      }
      if (url.includes('/api/profile')) {
        await route.fulfill(jsonOk(STUDENT_USER));
        return;
      }
      if (url.includes('/api/gtt/modules')) {
        await route.fulfill(jsonOk(MOCK_GTT_MODULES));
        return;
      }
      if (url.includes('/api/gtt/triggers')) {
        await route.fulfill(jsonOk(MOCK_GTT_TRIGGERS));
        return;
      }
      if (url.includes('/api/gtt/severities')) {
        await route.fulfill(jsonOk(MOCK_HARM_SEVERITIES));
        return;
      }
      await route.fulfill(jsonOk({}));
    });
  });

  test('autentica via formulário e valida comportamento da sidebar (Desktop) e drawer (Mobile)', async ({
    page,
  }, testInfo) => {
    await page.goto('/login');

    await page.fill('#email', STUDENT_USER.email);
    await page.fill('#password', 'Sigea@2026!');
    await page.getByRole('button', { name: 'Acessar SIGEA' }).click();

    await expect(page).toHaveURL(/\/(profile|gtt\/modules)/);

    if (testInfo.project.name === 'desktop-chromium') {
      const institutionalTag = page.locator('#sigea-sidebar').getByText('UFS • DCOMP • DEN');
      await expect(institutionalTag).toBeVisible();

      // Recolher sidebar e validar persistência após reload
      await page.getByRole('button', { name: 'Recolher menu' }).click();
      await expect(institutionalTag).toBeHidden();
      await expect(page.getByRole('button', { name: 'Expandir menu' })).toBeVisible();

      await page.reload();
      await expect(page.getByRole('button', { name: 'Expandir menu' })).toBeVisible();
      await expect(institutionalTag).toBeHidden();

      // Expandir novamente
      await page.getByRole('button', { name: 'Expandir menu' }).click();
      await expect(institutionalTag).toBeVisible();
    } else {
      const sidebar = page.locator('#sigea-sidebar');
      const openMenuButton = page.getByRole('button', { name: 'Abrir menu de navegação' });

      // Drawer começa fechado fora da viewport
      await expect(sidebar).toHaveClass(/-translate-x-full/);

      // 1. Abrir e fechar pelo botão interno
      await openMenuButton.click();
      await expect(sidebar).toHaveClass(/translate-x-0/);
      await page.getByRole('button', { name: 'Fechar menu', exact: true }).click();
      await expect(sidebar).toHaveClass(/-translate-x-full/);

      // 2. Abrir e fechar clicando no backdrop
      await openMenuButton.click();
      await expect(sidebar).toHaveClass(/translate-x-0/);
      await page.locator('div[aria-hidden="true"]').click({ position: { x: 340, y: 300 } });
      await expect(sidebar).toHaveClass(/-translate-x-full/);

      // 3. Abrir e fechar pela tecla Escape
      await openMenuButton.click();
      await expect(sidebar).toHaveClass(/translate-x-0/);
      await page.keyboard.press('Escape');
      await expect(sidebar).toHaveClass(/-translate-x-full/);

      // 4. Abrir e fechar ao navegar para outra rota
      await openMenuButton.click();
      await expect(sidebar).toHaveClass(/translate-x-0/);
      await sidebar.getByRole('link', { name: 'Gatilhos Clínicos' }).click();
      await expect(page).toHaveURL(/\/gtt\/triggers/);
      await expect(sidebar).toHaveClass(/-translate-x-full/);
    }
  });
});
