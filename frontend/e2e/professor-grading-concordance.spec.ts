import { expect, test } from '@playwright/test';
import { jsonOk, PROFESSOR_USER, seedAuthSession } from './support/api-mocks';

test.describe('Jornada 3 — Correção docente com Card de Concordância Diagnóstica', () => {
  test('exibe Análise de Concordância com o Padrão-Ouro (VP, FP, FN, Precisão, Sensibilidade, F1 e NCC MERP)', async ({
    page,
  }) => {
    await seedAuthSession(page, PROFESSOR_USER);

    const submissionId = 'sub-e2e-grade-1';

    await page.route('**/api/**', async (route) => {
      const url = route.request().url();
      if (url.endsWith(`/api/academic/submissions/${submissionId}`)) {
        await route.fulfill(
          jsonOk({
            id: submissionId,
            activityId: 'act-e2e-1',
            activityTitle: 'Auditoria GTT — Nefrotoxicidade em UTI',
            classId: 'class-e2e-1',
            className: 'Enfermagem Hospitalar - T01',
            studentId: '11111111-1111-4111-8111-111111111111',
            studentName: 'Matheus Araujo Pereira',
            studentEmail: 'matheus.e2e@academico.ufs.br',
            studentRegistrationNumber: '202100114080',
            isDraft: false,
            isGraded: false,
            submissionDate: '2026-12-19T18:00:00Z',
            identifiedTriggers: [
              {
                triggerCode: 'M5',
                triggerName: 'Elevação de creatinina sérica',
                moduleCode: 'M',
                isHarm: true,
                harmSeverityLetter: 'F',
                clinicalJustification: 'Creatinina > 2x após vancomicina.',
              },
              {
                triggerCode: 'S1',
                triggerName: 'Retorno ao centro cirúrgico',
                moduleCode: 'S',
                isHarm: true,
                harmSeverityLetter: 'E',
                clinicalJustification: 'Falso positivo registrado para revisão.',
              },
            ],
            diagnosticConcordance: {
              expectedCount: 2,
              submittedCount: 2,
              truePositiveCount: 1,
              falsePositiveCount: 1,
              falseNegativeCount: 1,
              severityMatchCount: 1,
              severityConcordancePercent: 100,
              precisionPercent: 50,
              recallPercent: 50,
              f1ScorePercent: 50,
              truePositives: [
                {
                  triggerCode: 'M5',
                  expectedSeverityCode: 'F',
                  submittedSeverityCode: 'F',
                  severityMatched: true,
                  clinicalRationale: 'Lesão renal aguda associada a nefrotóxico.',
                },
              ],
              falsePositives: [
                {
                  triggerCode: 'S1',
                  expectedSeverityCode: null,
                  submittedSeverityCode: 'E',
                  severityMatched: false,
                  clinicalRationale: null,
                },
              ],
              falseNegatives: [
                {
                  triggerCode: 'C7',
                  expectedSeverityCode: 'E',
                  submittedSeverityCode: null,
                  severityMatched: false,
                  clinicalRationale: 'Queda registrada na evolução de enfermagem.',
                },
              ],
            },
          })
        );
        return;
      }

      await route.fulfill(jsonOk({}));
    });

    await page.goto(`/academic/submissions/${submissionId}/grade`);

    const concordanceCard = page.locator('app-grading-concordance-card');
    await expect(
      concordanceCard.getByText('Análise de Concordância com o Padrão-Ouro')
    ).toBeVisible();
    await expect(concordanceCard.getByText('Precisão', { exact: true })).toBeVisible();
    await expect(concordanceCard.getByText('Sensibilidade', { exact: true })).toBeVisible();
    await expect(concordanceCard.getByText('F1-Score', { exact: true })).toBeVisible();
    await expect(concordanceCard.getByText('Gravidade NCC MERP', { exact: true })).toBeVisible();
    await expect(concordanceCard.getByText('100%')).toBeVisible();
    await expect(concordanceCard.getByText('50%')).toHaveCount(3);

    await expect(concordanceCard.getByText('Acertos (VP)')).toBeVisible();
    await expect(concordanceCard.getByText('Extras (FP)')).toBeVisible();
    await expect(concordanceCard.getByText('Omitidos (FN)')).toBeVisible();
    await expect(concordanceCard.getByText('M5', { exact: true })).toBeVisible();
    await expect(concordanceCard.getByText('S1', { exact: true })).toBeVisible();
    await expect(concordanceCard.getByText('C7', { exact: true })).toBeVisible();
  });
});
