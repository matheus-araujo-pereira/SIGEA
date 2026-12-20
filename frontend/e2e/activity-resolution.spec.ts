import { expect, test } from '@playwright/test';
import {
  jsonOk,
  MOCK_GTT_MODULES,
  MOCK_GTT_TRIGGERS,
  MOCK_HARM_SEVERITIES,
  seedAuthSession,
  STUDENT_USER,
} from './support/api-mocks';

test.describe('Jornada 2 — Resolução de atividade, auto-save, conflito 409 e submissão', () => {
  test('executa auto-save com version, trata HTTP 409, recarrega rascunho e submete via "Sim, Submeter"', async ({
    page,
  }) => {
    await seedAuthSession(page, STUDENT_USER);

    const activityId = 'act-e2e-1';
    let currentActivityGetCount = 0;
    const submissionPosts: Array<{ isDraft: boolean; version: number | null }> = [];

    const buildActivityPayload = (version: number, justification: string) => ({
      id: activityId,
      classId: 'class-e2e-1',
      className: 'Enfermagem Hospitalar - T01',
      title: 'Auditoria GTT — Caso Simulado E2E',
      description: 'Identifique os gatilhos clínicos e classifique a gravidade NCC MERP.',
      deadline: '2099-12-31T23:59:59Z',
      isExpired: false,
      clinicalCaseData: {
        patientName: 'Maria Fictícia da Silva',
        age: 68,
        gender: 'F',
        bed: 'UTI-04',
        patientDays: 7,
        admissionReason: 'Sepse de foco urinário',
        admissionNotes: 'Admitida em uso de antimicrobiano nefrotóxico.',
        evolutionNotes: [],
        prescriptions: [],
        labExams: [],
        procedures: [],
      },
      studentSubmission: {
        id: 'sub-draft-e2e-1',
        activityId,
        studentId: STUDENT_USER.id,
        isDraft: true,
        isGraded: false,
        version,
        identifiedTriggers: [
          {
            triggerId: 'trig-m5',
            triggerCode: 'M5',
            triggerName: 'Elevação de ureia ou creatinina sérica (> 2x basal)',
            moduleCode: 'M',
            isHarm: true,
            harmSeverityLetter: 'F',
            clinicalJustification: justification,
          },
        ],
        qualityToolsData: {
          ishikawa: {
            centralProblem: '',
            methodCauses: [],
            machineCauses: [],
            measurementCauses: [],
            environmentCauses: [],
            manpowerCauses: [],
            materialCauses: [],
          },
          gutItems: [],
          fiveWTwoHItems: [],
          pdca: { plan: '', doPhase: '', checkPhase: '', actPhase: '' },
          swot: { strengths: [], weaknesses: [], opportunities: [], threats: [] },
          brainstormingNotes: [],
        },
      },
    });

    await page.route('**/api/**', async (route) => {
      const req = route.request();
      const url = req.url();
      const method = req.method();

      if (url.includes('/api/gtt/triggers')) {
        await route.fulfill(
          jsonOk({ content: MOCK_GTT_TRIGGERS, totalElements: MOCK_GTT_TRIGGERS.length })
        );
        return;
      }
      if (url.includes('/api/gtt/severities')) {
        await route.fulfill(
          jsonOk({ content: MOCK_HARM_SEVERITIES, totalElements: MOCK_HARM_SEVERITIES.length })
        );
        return;
      }
      if (url.includes('/api/gtt/modules')) {
        await route.fulfill(jsonOk(MOCK_GTT_MODULES));
        return;
      }
      if (url.endsWith(`/api/academic/activities/${activityId}`) && method === 'GET') {
        currentActivityGetCount += 1;
        const payload =
          currentActivityGetCount === 1
            ? buildActivityPayload(2, 'Creatinina elevou 2,5x no 4º dia de internação.')
            : buildActivityPayload(5, 'Versão recarregada do servidor com evidência atualizada.');
        await route.fulfill(jsonOk(payload));
        return;
      }
      if (url.endsWith(`/api/academic/activities/${activityId}/submissions`) && method === 'POST') {
        const body = req.postDataJSON() as { isDraft: boolean; version: number | null };
        submissionPosts.push({ isDraft: body.isDraft, version: body.version ?? null });

        // 1º auto-save (version 2 -> 3) com sucesso
        if (body.isDraft && submissionPosts.length === 1) {
          await route.fulfill(
            jsonOk({
              id: 'sub-draft-e2e-1',
              activityId,
              isDraft: true,
              version: 3,
            })
          );
          return;
        }

        // 2º auto-save (version 3) dispara conflito otimista HTTP 409
        if (body.isDraft && submissionPosts.length === 2) {
          await route.fulfill({
            status: 409,
            contentType: 'application/json',
            body: JSON.stringify({
              success: false,
              status: 409,
              message: 'Conflito de versão: o rascunho foi atualizado em outra aba.',
            }),
          });
          return;
        }

        // Envio definitivo após reload (version 5 -> 6)
        await route.fulfill(
          jsonOk({
            id: 'sub-draft-e2e-1',
            activityId,
            isDraft: false,
            version: 6,
          })
        );
        return;
      }

      await route.fulfill(jsonOk({}));
    });

    await page.goto(`/academic/activities/${activityId}/resolve`);
    await expect(page.getByText('Auditoria GTT — Caso Simulado E2E')).toBeVisible();

    // Verifica que no modo edição as 3 abas principais aparecem claramente visíveis abaixo do header sem sobreposição
    const tablist = page.getByRole('tablist', { name: 'Seções da resolução da atividade' });
    const recordTab = page.getByRole('tab', { name: /Prontuário/ });
    const triggersTab = page.getByRole('tab', { name: /Gatilhos/ });
    const qualityTab = page.getByRole('tab', { name: /Qualidade/ });
    await expect(tablist).toBeVisible();
    await expect(recordTab).toBeVisible();
    await expect(triggersTab).toBeVisible();
    await expect(qualityTab).toBeVisible();

    const headerBox = await page.locator('app-resolution-header > div').boundingBox();
    const tablistBox = await tablist.boundingBox();
    expect(headerBox).not.toBeNull();
    expect(tablistBox).not.toBeNull();
    expect(headerBox!.y + headerBox!.height).toBeLessThanOrEqual(tablistBox!.y + 1);

    const assertNoHorizontalOverflow = async () => {
      const hasOverflow = await page.evaluate(
        () => document.documentElement.scrollWidth > window.innerWidth + 1
      );
      expect(hasOverflow).toBe(false);
    };

    // Verifica ausência de overflow horizontal nas 3 abas da resolução (Desktop e Mobile)
    await assertNoHorizontalOverflow();

    await qualityTab.click();
    await expect(page.getByText('Diagrama de Causa e Efeito (Ishikawa / 6M)')).toBeVisible();
    await assertNoHorizontalOverflow();

    // Vai para a aba de Gatilhos GTT com clique real e adiciona gatilho C7 -> dispara 1º auto-save (version: 2 -> 3)
    await triggersTab.click();
    await expect(page.locator('#gtt-trigger-select')).toBeVisible();
    await assertNoHorizontalOverflow();
    await page.selectOption('#gtt-trigger-select', 'C7');
    await page.fill('#gtt-evidence-notes', 'Queda registrada na evolução de enfermagem.');
    await page.getByRole('button', { name: 'Adicionar Gatilho ao Caso' }).click();

    await expect(page.getByText('Salvo automaticamente')).toBeVisible();
    expect(submissionPosts[0]).toEqual({ isDraft: true, version: 2 });

    // Adiciona gatilho S1 -> dispara 2º auto-save (version: 3) -> HTTP 409
    await page.selectOption('#gtt-trigger-select', 'S1');
    await page.fill('#gtt-evidence-notes', 'Retorno ao centro cirúrgico para revisão.');
    await page.getByRole('button', { name: 'Adicionar Gatilho ao Caso' }).click();

    const reloadDraftButton = page.getByRole('button', { name: 'Recarregar rascunho atualizado' });
    await expect(reloadDraftButton).toBeVisible();
    await expect(page.getByRole('button', { name: 'Submeter Resposta' })).toBeDisabled();
    expect(submissionPosts[1]).toEqual({ isDraft: true, version: 3 });

    // Recarrega rascunho atualizado (version: 5)
    await reloadDraftButton.click();
    await expect(reloadDraftButton).toBeHidden();
    await expect(
      page.getByText('Versão recarregada do servidor com evidência atualizada.')
    ).toBeVisible();

    // Abre diálogo de confirmação e valida botão "Sim, Submeter"
    await page.getByRole('button', { name: 'Submeter Resposta' }).click();
    const confirmButton = page.getByRole('button', { name: 'Sim, Submeter' });
    await expect(confirmButton).toBeVisible();
    await expect(page.getByRole('button', { name: 'Revisar Prontuário' })).toBeVisible();

    // Confirma envio definitivo
    await confirmButton.click();
    await expect(page).toHaveURL(/\/academic\/student\/activities/);
    expect(submissionPosts[2]).toEqual({ isDraft: false, version: 5 });
  });
});
