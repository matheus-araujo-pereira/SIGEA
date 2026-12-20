import { expect, test } from '@playwright/test';
import { jsonOk, seedAuthSession, STUDENT_USER } from './support/api-mocks';

test.describe('Jornada 4 — Questionário da Escala SUS responsivo', () => {
  test('renderiza sem rolagem horizontal, preenche os 10 itens Likert e envia avaliação', async ({
    page,
  }) => {
    await seedAuthSession(page, STUDENT_USER);

    let submittedPayload: Record<string, unknown> | null = null;

    await page.route('**/api/**', async (route) => {
      const req = route.request();
      const url = req.url();
      const method = req.method();

      if (url.includes('/api/academic/classes/my-classes')) {
        await route.fulfill(
          jsonOk({
            content: [
              {
                id: 'class-e2e-1',
                subjectName: 'Enfermagem Hospitalar',
                classCode: 'T01',
                academicPeriod: '2026.2',
              },
            ],
            totalElements: 1,
          })
        );
        return;
      }

      if (url.includes('/api/sus/my-evaluation') && method === 'GET') {
        await route.fulfill(jsonOk(null));
        return;
      }

      if (url.includes('/api/sus/preview') && method === 'POST') {
        await route.fulfill(
          jsonOk({
            score: 100.0,
            adjectiveRating: 'Melhor Imaginável',
            acceptability: 'Aceitável',
            gradeLevel: 'A',
          })
        );
        return;
      }

      if (url.endsWith('/api/sus') && method === 'POST') {
        submittedPayload = req.postDataJSON() as Record<string, unknown>;
        await route.fulfill(
          jsonOk({
            id: 'sus-eval-e2e-1',
            ...submittedPayload,
            score: 100.0,
            adjectiveRating: 'Melhor Imaginável',
            acceptability: 'Aceitável',
            gradeLevel: 'A',
            submittedAt: '2026-12-19T20:00:00Z',
          })
        );
        return;
      }

      await route.fulfill(jsonOk({}));
    });

    await page.goto('/sus/evaluation');
    await expect(page.getByText('Escala de Usabilidade do Sistema (SUS)')).toBeVisible();

    // Verifica ausência de rolagem horizontal na viewport atual (Desktop e Mobile)
    const hasHorizontalOverflow = await page.evaluate(
      () => document.documentElement.scrollWidth > window.innerWidth + 1
    );
    expect(hasHorizontalOverflow).toBe(false);

    // Preenche os 10 itens Likert (ímpares = 5, pares = 1 -> escore 100)
    const questionCards = page.locator('div.space-y-4 > div.rounded-2xl');
    await expect(questionCards).toHaveCount(10);

    // Valida exibição dos 5 rótulos Likert completos no primeiro item sem gerar overflow horizontal
    const firstQuestionButtons = questionCards.nth(0).locator('button');
    await expect(firstQuestionButtons).toHaveCount(5);
    await expect(firstQuestionButtons.nth(0)).toContainText('Discordo totalmente');
    await expect(firstQuestionButtons.nth(1)).toContainText('Discordo');
    await expect(firstQuestionButtons.nth(2)).toContainText('Neutro');
    await expect(firstQuestionButtons.nth(3)).toContainText('Concordo');
    await expect(firstQuestionButtons.nth(4)).toContainText('Concordo totalmente');

    for (let i = 0; i < 10; i++) {
      const targetButtonIndex = i % 2 === 0 ? 4 : 0; // 5 para ímpares (1,3,5,7,9), 1 para pares
      await questionCards.nth(i).locator('button').nth(targetButtonIndex).click();
    }

    await page.fill('#suggestions', 'Interface clínica clara e responsiva em todos os dispositivos.');

    const submitButton = page.getByRole('button', { name: 'Finalizar Avaliação SUS' });
    await expect(submitButton).toBeEnabled();
    await submitButton.click();

    await expect(page.getByText('Avaliação Enviada com Sucesso')).toBeVisible();
    await expect(page.getByText('Seu Diagnóstico de Usabilidade')).toBeVisible();
    await expect(page.getByText('Melhor Imaginável', { exact: true })).toBeVisible();
    expect(submittedPayload).not.toBeNull();
  });
});
