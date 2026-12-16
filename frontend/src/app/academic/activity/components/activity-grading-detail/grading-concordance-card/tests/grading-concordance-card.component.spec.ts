import { ComponentFixture, TestBed } from '@angular/core/testing';
import { GradingConcordanceCardComponent } from '../grading-concordance-card.component';
import { DiagnosticConcordanceDTO } from '../../../../models/activity.model';

describe('GradingConcordanceCardComponent', () => {
  let component: GradingConcordanceCardComponent;
  let fixture: ComponentFixture<GradingConcordanceCardComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [GradingConcordanceCardComponent]
    }).compileComponents();

    fixture = TestBed.createComponent(GradingConcordanceCardComponent);
    component = fixture.componentInstance;
  });

  it('deve renderizar métricas e listas de acertos, extras e omitidos', () => {
    const concordance: DiagnosticConcordanceDTO = {
      expectedCount: 3,
      submittedCount: 3,
      truePositiveCount: 2,
      falsePositiveCount: 1,
      falseNegativeCount: 1,
      severityMatchCount: 1,
      severityConcordancePercent: 50,
      precisionPercent: 66.67,
      recallPercent: 66.67,
      f1ScorePercent: 66.67,
      truePositives: [
        {
          triggerCode: 'M5',
          expectedSeverityCode: 'F',
          submittedSeverityCode: 'F',
          severityMatched: true,
          clinicalRationale: 'Nefrotoxicidade comprovada'
        },
        {
          triggerCode: 'M1',
          expectedSeverityCode: 'F',
          submittedSeverityCode: 'E',
          severityMatched: false,
          clinicalRationale: null
        }
      ],
      falsePositives: [
        {
          triggerCode: 'S1',
          expectedSeverityCode: null,
          submittedSeverityCode: 'E',
          severityMatched: false
        }
      ],
      falseNegatives: [
        {
          triggerCode: 'C7',
          expectedSeverityCode: 'E',
          submittedSeverityCode: null,
          severityMatched: false,
          clinicalRationale: 'Queda registrada na evolução'
        }
      ]
    };

    component.concordance = concordance;
    fixture.detectChanges();

    const text = fixture.nativeElement.textContent as string;
    expect(text).toContain('Análise de Concordância com o Padrão-Ouro');
    expect(text).toContain('66.67%');
    expect(text).toContain('1/2 acerto(s)');
    expect(text).toContain('M5');
    expect(text).toContain('NCC MERP F OK');
    expect(text).toContain('Esperado: F | Aluno: E');
    expect(text).toContain('S1');
    expect(text).toContain('C7');
    expect(text).toContain('Queda registrada na evolução');
  });

  it('deve exibir mensagens de vazio quando não houver itens em alguma categoria', () => {
    component.concordance = {
      expectedCount: 1,
      submittedCount: 0,
      truePositiveCount: 0,
      falsePositiveCount: 0,
      falseNegativeCount: 1,
      severityMatchCount: 0,
      severityConcordancePercent: 0,
      precisionPercent: 0,
      recallPercent: 0,
      f1ScorePercent: 0,
      truePositives: [],
      falsePositives: [],
      falseNegatives: [
        {
          triggerCode: 'C1',
          expectedSeverityCode: null,
          submittedSeverityCode: null,
          severityMatched: false
        }
      ]
    };
    fixture.detectChanges();

    const text = fixture.nativeElement.textContent as string;
    expect(text).toContain('Nenhum gatilho do gabarito foi identificado.');
    expect(text).toContain('Nenhum gatilho extra submetido.');
    expect(text).toContain('Esperado: -');
  });
});
