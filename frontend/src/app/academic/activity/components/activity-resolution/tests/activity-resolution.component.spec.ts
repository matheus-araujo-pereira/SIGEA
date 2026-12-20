import { ComponentFixture, TestBed, fakeAsync, tick } from '@angular/core/testing';
import { ActivatedRoute, Router } from '@angular/router';
import { of, throwError } from 'rxjs';
import { ActivityResolutionComponent } from '../activity-resolution.component';
import { ActivityService } from '../../../services/activity.service';
import { GttTriggerService } from '../../../../../gtt/trigger/services/gtt-trigger.service';
import { HarmSeverityService } from '../../../../../gtt/severity/services/harm-severity.service';
import { ToastService } from '../../../../../common/services/toast.service';
import { ActivityDetailDTO, ClinicalCaseData } from '../../../models/activity.model';

describe('ActivityResolutionComponent', () => {
  let component: ActivityResolutionComponent;
  let fixture: ComponentFixture<ActivityResolutionComponent>;
  let activityServiceSpy: jest.Mocked<ActivityService>;
  let triggerServiceSpy: jest.Mocked<GttTriggerService>;
  let severityServiceSpy: jest.Mocked<HarmSeverityService>;
  let toastSpy: jest.Mocked<ToastService>;
  let routerSpy: jest.Mocked<Router>;

  const mockActivity: ActivityDetailDTO = {
    id: 'a1',
    title: 'Caso Clínico 1',
    description: 'Instruções',
    classId: 'c1',
    className: 'Enfermagem - T01 - 2026.1',
    academicClassId: 'c1',
    academicClassName: 'Enfermagem - T01 - 2026.1',
    createdAt: '2026-09-01T00:00:00Z',
    deadline: '2099-12-31T23:59:00Z',
    isExpired: false,
    submissionCount: 1,
    clinicalCaseData: {
      patientName: 'Severino Silva',
      patientDays: 3,
    },
    studentSubmission: {
      id: 'sub1',
      activityId: 'a1',
      activityTitle: 'Caso Clínico 1',
      studentId: 'st1',
      studentName: 'Matheus Araujo',
      studentEmail: 'matheus@academico.ufs.br',
      submissionDate: '2026-09-10T12:00:00Z',
      isGraded: false,
      identifiedTriggers: [
        { triggerCode: 'M1', triggerName: 'Naloxona', isHarm: true, harmCategory: 'E' }
      ],
      qualityToolsData: {
        ishikawa: {
          centralProblem: 'Problema Teste',
          methodCauses: ['Causa Método'],
          manpowerCauses: ['Causa Mão de Obra'],
          materialCauses: ['Causa Material'],
          machineCauses: ['Causa Máquina'],
          environmentCauses: ['Causa Ambiente'],
          measurementCauses: ['Causa Medida']
        }
      } as any,
    }
  };

  const mockTriggers = [
    { id: 't1', code: 'M1', name: 'Naloxona', moduleCode: 'MED', active: true }
  ];

  const mockSeverities = [
    { id: 's1', letter: 'E', name: 'Categoria E', active: true }
  ];

  beforeEach(async () => {
    localStorage.clear();
    activityServiceSpy = {
      getActivityById: jest.fn().mockReturnValue(of({ success: true, message: 'OK', data: mockActivity })),
      submitActivity: jest.fn(),
    } as unknown as jest.Mocked<ActivityService>;

    triggerServiceSpy = {
      listTriggers: jest.fn().mockReturnValue(of({ success: true, message: 'OK', data: { content: mockTriggers } })),
    } as unknown as jest.Mocked<GttTriggerService>;

    severityServiceSpy = {
      listHarmSeverities: jest.fn().mockReturnValue(of({ success: true, message: 'OK', data: { content: mockSeverities } })),
    } as unknown as jest.Mocked<HarmSeverityService>;

    toastSpy = {
      success: jest.fn(),
      error: jest.fn(),
      info: jest.fn(),
      warning: jest.fn(),
    } as unknown as jest.Mocked<ToastService>;

    routerSpy = {
      navigate: jest.fn(),
    } as unknown as jest.Mocked<Router>;

    await TestBed.configureTestingModule({
      imports: [ActivityResolutionComponent],
      providers: [
        { provide: ActivityService, useValue: activityServiceSpy },
        { provide: GttTriggerService, useValue: triggerServiceSpy },
        { provide: HarmSeverityService, useValue: severityServiceSpy },
        { provide: ToastService, useValue: toastSpy },
        { provide: Router, useValue: routerSpy },
        {
          provide: ActivatedRoute,
          useValue: {
            snapshot: {
              paramMap: {
                get: jest.fn().mockReturnValue('a1'),
              },
            },
          },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(ActivityResolutionComponent);
    component = fixture.componentInstance;
  });

  afterEach(() => {
    component.ngOnDestroy();
  });

  it('deve inicializar e carregar detalhes da atividade e submissão do aluno', () => {
    component.ngOnInit();
    expect(activityServiceSpy.getActivityById).toHaveBeenCalledWith('a1');
    expect(triggerServiceSpy.listTriggers).toHaveBeenCalled();
    expect(severityServiceSpy.listHarmSeverities).toHaveBeenCalled();
    expect(component.activity()).toEqual(mockActivity);
    expect(component.identifiedTriggers().length).toBe(1);
    expect(component.qualityTools.ishikawa?.centralProblem).toBe('Problema Teste');
    expect(component.patientInitial()).toBe('S');
  });

  it('deve retornar P padrão caso o nome do paciente esteja indefinido', () => {
    component.activity.set({
      ...mockActivity,
      clinicalCaseData: undefined as unknown as ClinicalCaseData,
    });
    expect(component.patientInitial()).toBe('P');
  });

  it('deve tratar erro ao carregar atividade', () => {
    activityServiceSpy.getActivityById.mockReturnValue(throwError(() => new Error('Error')));
    component.loadActivity('a1');
    expect(toastSpy.error).toHaveBeenCalledWith('Erro ao carregar detalhes da atividade.');
    expect(routerSpy.navigate).toHaveBeenCalledWith(['/academic/student/activities']);

    activityServiceSpy.getActivityById.mockReturnValue(
      throwError(() => ({ error: { message: 'Prazo expirado pelo servidor.' } }))
    );
    component.loadActivity('a1');
    expect(toastSpy.error).toHaveBeenCalledWith('Prazo expirado pelo servidor.');
  });

  it('deve gerenciar o cronômetro regressivo de 20 minutos', fakeAsync(() => {
    component.startTimer();
    expect(component.timerSeconds()).toBe(1200);
    expect(component.formattedTime()).toBe('20:00');

    tick(1000);
    expect(component.timerSeconds()).toBe(1199);
    expect(component.formattedTime()).toBe('19:59');

    component.toggleTimer();
    expect(component.isTimerPaused()).toBe(true);
    tick(1000);
    expect(component.timerSeconds()).toBe(1199);

    component.toggleTimer();
    expect(component.isTimerPaused()).toBe(false);
    component.ngOnDestroy();
  }));

  it('deve adicionar e remover gatilhos identificados', () => {
    component.availableTriggers.set(mockTriggers as any);

    // Sem trigger selecionado
    component.selectedTriggerCode = '';
    component.addIdentifiedTrigger();

    component.selectedTriggerCode = 'M1';
    component.isHarmSelected = true;
    component.selectedHarmSeverityLetter = 'F';
    component.triggerNotes = 'Gatilho medicamentoso de dano';

    component.addIdentifiedTrigger();
    expect(component.identifiedTriggers().length).toBe(1);
    expect(component.identifiedTriggers()[0].harmSeverityLetter).toBe('F');
    expect(component.selectedTriggerCode).toBe('');

    component.removeIdentifiedTrigger(0);
    expect(component.identifiedTriggers().length).toBe(0);
  });

  it('deve adicionar gatilho a partir do evento do painel onAddTriggerFromPanel', () => {
    component.onAddTriggerFromPanel({
      triggerCode: 'S1',
      triggerName: 'Hemorragia',
      isHarm: false
    });
    expect(component.identifiedTriggers().length).toBe(1);
    expect(component.identifiedTriggers()[0].triggerCode).toBe('S1');
  });

  it('deve gerenciar causas no Diagrama de Ishikawa', () => {
    component.addIshikawaCause('method');
    expect(component.qualityTools.ishikawa?.methodCauses?.length).toBe(2);

    component.removeIshikawaCause('method', 0);
    expect(component.qualityTools.ishikawa?.methodCauses?.length).toBe(1);
  });

  it('deve gerenciar itens na Matriz GUT e calcular o score ponderado', () => {
    component.addGutItem();
    expect(component.qualityTools.gutItems?.length).toBe(1);

    const score = component.calculateGutScore({ problem: 'Falha', gravity: 4, urgency: 3, trend: 5 });
    expect(score).toBe(60);

    const defaultScore = component.calculateGutScore({ problem: 'Falha' } as any);
    expect(defaultScore).toBe(1);

    component.removeGutItem(0);
    expect(component.qualityTools.gutItems?.length).toBe(0);
  });

  it('deve gerenciar itens no plano 5W2H', () => {
    component.addFiveWTwoHItem();
    expect(component.qualityTools.fiveWTwoHItems?.length).toBe(1);

    component.removeFiveWTwoHItem(0);
    expect(component.qualityTools.fiveWTwoHItems?.length).toBe(0);
  });

  it('deve gerenciar itens na Matriz SWOT', () => {
    component.addSwotItem('strengths');
    expect(component.qualityTools.swot?.strengths?.length).toBe(2);

    component.removeSwotItem('strengths', 0);
    expect(component.qualityTools.swot?.strengths?.length).toBe(1);
  });

  it('deve gerenciar anotações de Brainstorming', () => {
    component.addBrainstormingNote();
    expect(component.qualityTools.brainstormingNotes?.length).toBe(1);

    component.removeBrainstormingNote(0);
    expect(component.qualityTools.brainstormingNotes?.length).toBe(0);
  });

  it('deve submeter a resolução com sucesso', () => {
    component.activityId = 'a1';
    component.confirmSubmit();
    expect(component.isConfirmSubmitOpen()).toBe(true);

    activityServiceSpy.submitActivity.mockReturnValue(of({ success: true, message: 'OK', data: {} as any, timestamp: '2026-09-14T00:00:00Z' } as any));
    component.submitResolution();

    expect(activityServiceSpy.submitActivity).toHaveBeenCalled();
    expect(toastSpy.success).toHaveBeenCalledWith('Resolução enviada com sucesso!');
    expect(routerSpy.navigate).toHaveBeenCalledWith(['/academic/student/activities']);
    expect(component.isConfirmSubmitOpen()).toBe(false);
  });

  it('deve tratar loadActivity quando studentSubmission não tiver gatilhos ou qualidade', () => {
    activityServiceSpy.getActivityById.mockReturnValue(of({
      success: true,
      message: 'OK',
      data: {
        ...mockActivity,
        studentSubmission: {
          id: 'sub2',
          activityId: 'a1',
          studentId: 'st1',
          studentName: 'Aluno',
          studentEmail: 'aluno@academico.ufs.br',
          submissionDate: '2026-09-10',
          isGraded: false,
          identifiedTriggers: undefined as any,
          qualityToolsData: undefined as any,
        }
      },
      timestamp: '2026-09-14T00:00:00Z'
    } as any));
    component.loadActivity('a1');
    expect(component.identifiedTriggers()).toEqual([]);
  });

  it('deve adicionar gatilho sem dano (isHarm = false)', () => {
    component.availableTriggers.set(mockTriggers as any);
    component.selectedTriggerCode = 'M1';
    component.isHarmSelected = false;
    component.triggerNotes = 'Gatilho sem dano';

    component.addIdentifiedTrigger();
    expect(component.identifiedTriggers().length).toBe(1);
    expect(component.identifiedTriggers()[0].isHarm).toBe(false);
    expect(component.identifiedTriggers()[0].harmSeverityLetter).toBeUndefined();
  });

  it('deve tratar erro ao submeter com e sem mensagem', () => {
    component.activityId = 'a1';
    activityServiceSpy.submitActivity.mockReturnValue(throwError(() => ({ error: { message: 'Erro na submissão' } })));
    component.submitResolution();
    expect(toastSpy.error).toHaveBeenCalledWith('Erro na submissão');

    activityServiceSpy.submitActivity.mockReturnValue(throwError(() => ({})));
    component.submitResolution();
    expect(toastSpy.error).toHaveBeenCalledWith('Erro ao submeter resolução.');
  });

  it('não deve submeter se activityId for nulo', () => {
    component.activityId = null;
    component.submitResolution();
    expect(activityServiceSpy.submitActivity).not.toHaveBeenCalled();
    expect(toastSpy.error).toHaveBeenCalledWith('Identificador de atividade não encontrado.');
  });

  it('deve navegar de volta em goBack', () => {
    component.goBack();
    expect(routerSpy.navigate).toHaveBeenCalledWith(['/academic/student/activities']);
  });

  it('deve se inscrever em route.paramMap caso snapshot retorne nulo', () => {
    const routeMock = {
      snapshot: { paramMap: { get: () => null } },
      paramMap: of({ get: (key: string) => (key === 'id' ? 'a1' : null) }),
    };
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({
      imports: [ActivityResolutionComponent],
      providers: [
        { provide: ActivityService, useValue: activityServiceSpy },
        { provide: GttTriggerService, useValue: triggerServiceSpy },
        { provide: HarmSeverityService, useValue: severityServiceSpy },
        { provide: ToastService, useValue: toastSpy },
        { provide: Router, useValue: routerSpy },
        { provide: ActivatedRoute, useValue: routeMock },
      ],
    });
    const fix = TestBed.createComponent(ActivityResolutionComponent);
    fix.detectChanges();
    expect(fix.componentInstance.activityId).toBe('a1');
  });

  it('deve ativar modo somente leitura quando submissão definitiva ou avaliada for carregada e limpar rascunho local', () => {
    localStorage.setItem('sigea_activity_draft_a1', JSON.stringify({ identifiedTriggers: [] }));
    activityServiceSpy.getActivityById.mockReturnValue(of({
      success: true,
      message: 'OK',
      data: {
        ...mockActivity,
        studentSubmission: {
          ...mockActivity.studentSubmission!,
          isDraft: false,
          qualityToolsData: {
            gutItems: [{ problem: 'P', gravity: 3, urgency: 3, trend: 3 }],
            fiveWTwoHItems: [{ what: 'W', why: '', where: '', when: '', who: '', how: '', howMuch: '' }],
            brainstormingNotes: ['Ideia']
          } as any
        }
      }
    } as any));

    component.loadActivity('a1');
    expect(component.isReadOnly()).toBe(true);
    expect(localStorage.getItem('sigea_activity_draft_a1')).toBeNull();
    expect(component.qualityTools.gutItems?.length).toBe(1);
    expect(component.qualityTools.fiveWTwoHItems?.length).toBe(1);
    expect(component.qualityTools.brainstormingNotes?.length).toBe(1);

    activityServiceSpy.getActivityById.mockReturnValue(of({
      success: true,
      message: 'OK',
      data: { ...mockActivity, studentSubmission: undefined }
    } as any));
    component.loadActivity('a1');
    expect(component.isReadOnly()).toBe(false);
  });

  it('deve salvar rascunho em localStorage e sincronizar com backend via auto-save com debounce', fakeAsync(() => {
    activityServiceSpy.submitActivity.mockReturnValue(of({ success: true, message: 'OK', data: {} } as any));
    component.activityId = 'a1';
    component.isReadOnly.set(false);

    component.onTriggerFormStateChange({
      selectedModuleCode: 'M',
      selectedTriggerCode: 'M1',
      isHarmSelected: true,
      selectedHarmSeverityLetter: 'E',
      triggerNotes: 'Nota persistida',
      editingIndex: null
    });
    expect(component.autoSaveStatus()).toBe('SAVING');
    expect(localStorage.getItem('sigea_activity_draft_a1')).toContain('Nota persistida');

    component.scheduleAutoSave();
    tick(1000);
    expect(component.autoSaveStatus()).toBe('SAVED');

    activityServiceSpy.submitActivity.mockReturnValue(throwError(() => new Error('Network error')));
    component.scheduleAutoSave();
    tick(1000);
    expect(component.autoSaveStatus()).toBe('ERROR');
  }));

  it('deve restaurar rascunho local válido, tolerar ausência de campos opcionais e limpar JSON corrompido', () => {
    localStorage.setItem('sigea_activity_draft_a1', JSON.stringify({
      identifiedTriggers: [{ triggerCode: 'M1', triggerName: 'Naloxona', clinicalJustification: 'Ok' }],
      qualityTools: { pdca: { plan: 'Plano salvo' } },
      triggerFormState: {
        selectedModuleCode: 'M',
        selectedTriggerCode: 'M1',
        isHarmSelected: false,
        selectedHarmSeverityLetter: 'E',
        triggerNotes: 'Rascunho parcial',
        editingIndex: 0
      }
    }));

    (component as any).restoreLocalDraft('a1');
    expect(component.identifiedTriggers().length).toBe(1);
    expect(component.qualityTools.pdca?.plan).toBe('Plano salvo');
    expect(component.triggerNotes).toBe('Rascunho parcial');
    expect(component.autoSaveStatus()).toBe('SAVED');

    localStorage.setItem('sigea_activity_draft_a1', JSON.stringify({}));
    (component as any).restoreLocalDraft('a1');

    localStorage.setItem('sigea_activity_draft_a1', '{json-invalido');
    (component as any).restoreLocalDraft('a1');
    expect(localStorage.getItem('sigea_activity_draft_a1')).toBeNull();
  });

  it('deve adicionar, atualizar gatilho do painel e validar evidência obrigatória', () => {
    component.activityId = 'a1';
    component.isReadOnly.set(false);
    component.identifiedTriggers.set([]);

    component.onAddTriggerFromPanel({ triggerCode: 'M1', triggerName: 'Naloxona', clinicalJustification: 'Evidência 1', isHarm: false });
    component.onAddTriggerFromPanel({ triggerCode: 'M2', triggerName: 'Flumazenil', clinicalJustification: 'Evidência 2', isHarm: true });
    expect(component.identifiedTriggers().length).toBe(2);

    component.onUpdateTriggerFromPanel({
      index: 1,
      trigger: { triggerCode: 'M2', triggerName: 'Flumazenil', clinicalJustification: 'Evidência corrigida', isHarm: true }
    });
    expect(component.identifiedTriggers()[1].clinicalJustification).toBe('Evidência corrigida');

    component.availableTriggers.set(mockTriggers as any);
    component.selectedTriggerCode = 'M1';
    component.triggerNotes = '   ';
    component.addIdentifiedTrigger();
    expect(toastSpy.error).toHaveBeenCalledWith('A evidência clínica encontrada no prontuário é obrigatória.');

    component.identifiedTriggers.set([{ triggerCode: 'M1', triggerName: 'Naloxona', notes: '  ', isHarm: true }]);
    component.submitResolution();
    expect(toastSpy.error).toHaveBeenCalledWith(
      'Todos os gatilhos identificados devem possuir evidência clínica preenchida antes do envio.'
    );
    expect(component.activeMainTab()).toBe('TRIGGERS');
  });

  it('deve bloquear todas as mutações, auto-save e submissão quando estiver em modo somente leitura', () => {
    component.activityId = 'a1';
    component.identifiedTriggers.set([{ triggerCode: 'M1', triggerName: 'Naloxona', clinicalJustification: 'Ok' }]);
    component.qualityTools.gutItems = [{ problem: 'P', gravity: 2, urgency: 2, trend: 2 }];
    component.qualityTools.fiveWTwoHItems = [{ what: 'W', why: '', where: '', when: '', who: '', how: '', howMuch: '' }];
    component.qualityTools.brainstormingNotes = ['N1'];
    component.isReadOnly.set(true);

    component.onAddTriggerFromPanel({ triggerCode: 'M2', clinicalJustification: 'X' });
    component.onUpdateTriggerFromPanel({ index: 0, trigger: { triggerCode: 'M1', clinicalJustification: 'Alt' } });
    component.selectedTriggerCode = 'M1';
    component.triggerNotes = 'Nova';
    component.addIdentifiedTrigger();
    component.removeIdentifiedTrigger(0);
    component.addIshikawaCause('method');
    component.removeIshikawaCause('method', 0);
    component.addGutItem();
    component.removeGutItem(0);
    component.addFiveWTwoHItem();
    component.removeFiveWTwoHItem(0);
    component.addSwotItem('strengths');
    component.removeSwotItem('strengths', 0);
    component.addBrainstormingNote();
    component.removeBrainstormingNote(0);
    component.scheduleAutoSave();
    (component as any).persistDraftToBackend();
    component.confirmSubmit();
    component.submitResolution();

    expect(component.identifiedTriggers().length).toBe(1);
    expect(component.identifiedTriggers()[0].clinicalJustification).toBe('Ok');
    expect(component.qualityTools.gutItems.length).toBe(1);
    expect(component.qualityTools.fiveWTwoHItems.length).toBe(1);
    expect(component.qualityTools.brainstormingNotes.length).toBe(1);
    expect(component.isConfirmSubmitOpen()).toBe(false);
    expect(activityServiceSpy.submitActivity).not.toHaveBeenCalled();
  });

  it('deve bloquear acesso e redirecionar quando atividade expirada não tiver submissão definitiva', () => {
    activityServiceSpy.getActivityById.mockReturnValue(of({
      success: true,
      message: 'OK',
      data: {
        ...mockActivity,
        deadline: '2020-01-01T00:00:00Z',
        isExpired: true,
        studentSubmission: { ...mockActivity.studentSubmission!, isDraft: true, isGraded: false },
      },
    } as any));

    component.loadActivity('a1');
    expect(toastSpy.error).toHaveBeenCalledWith(
      'O prazo limite para entrega desta atividade já expirou. O acesso foi bloqueado.'
    );
    expect(routerSpy.navigate).toHaveBeenCalledWith(['/academic/student/activities']);

    // Deve permitir modo somente leitura quando já submetida definitivamente mesmo após expiração
    routerSpy.navigate.mockClear();
    activityServiceSpy.getActivityById.mockReturnValue(of({
      success: true,
      message: 'OK',
      data: {
        ...mockActivity,
        deadline: '2020-01-01T00:00:00Z',
        isExpired: false,
        studentSubmission: { ...mockActivity.studentSubmission!, isDraft: false, isGraded: false },
      },
    } as any));
    component.loadActivity('a1');
    expect(component.isReadOnly()).toBe(true);
    expect(routerSpy.navigate).not.toHaveBeenCalled();

    // Deve bloquear auto-save caso o prazo expire com a página aberta
    component.activityId = 'a1';
    component.isReadOnly.set(false);
    component.activity.set({ ...mockActivity, isExpired: false, deadline: '' });
    component.scheduleAutoSave();
    expect(routerSpy.navigate).not.toHaveBeenCalled();

    component.activity.set({ ...mockActivity, isExpired: true, deadline: '2020-01-01T00:00:00Z' });
    component.scheduleAutoSave();
    expect(routerSpy.navigate).toHaveBeenCalledWith(['/academic/student/activities']);
  });

  it('deve propagar e atualizar version no auto-save e no envio definitivo', fakeAsync(() => {
    activityServiceSpy.getActivityById.mockReturnValue(of({
      success: true,
      message: 'OK',
      data: {
        ...mockActivity,
        studentSubmission: {
          ...mockActivity.studentSubmission!,
          isDraft: true,
          version: 2,
          identifiedTriggers: [
            { triggerCode: 'M1', triggerName: 'Naloxona', clinicalJustification: 'Evidência válida', isHarm: true, harmSeverityLetter: 'E' },
          ],
        },
      },
    } as any));

    component.activityId = 'a1';
    component.loadActivity('a1');
    expect(component.submissionVersion()).toBe(2);

    activityServiceSpy.submitActivity.mockReturnValue(of({
      success: true,
      message: 'OK',
      data: { ...mockActivity.studentSubmission!, isDraft: true, version: 3 },
    } as any));

    component.scheduleAutoSave();
    tick(1000);

    expect(activityServiceSpy.submitActivity).toHaveBeenCalledWith(
      'a1',
      expect.objectContaining({ isDraft: true, version: 2 }),
      true
    );
    expect(component.submissionVersion()).toBe(3);
    expect(component.autoSaveStatus()).toBe('SAVED');

    activityServiceSpy.submitActivity.mockReturnValue(of({
      success: true,
      message: 'OK',
      data: { ...mockActivity.studentSubmission!, isDraft: false, version: 4 },
    } as any));

    component.submitResolution();

    expect(activityServiceSpy.submitActivity).toHaveBeenLastCalledWith(
      'a1',
      expect.objectContaining({ isDraft: false, version: 3 }),
      true
    );
    expect(component.submissionVersion()).toBe(4);
  }));

  it('deve pausar auto-saves ao receber HTTP 409, exibir aviso e permitir recarregar rascunho atualizado', fakeAsync(() => {
    component.activityId = 'a1';
    component.isReadOnly.set(false);
    component.submissionVersion.set(1);

    // HTTP 409 durante auto-save com mensagem do servidor
    activityServiceSpy.submitActivity.mockReturnValue(
      throwError(() => ({ status: 409, error: { message: 'Conflito de versão: rascunho atualizado em outra aba.' } }))
    );

    component.scheduleAutoSave();
    tick(1000);

    expect(component.hasVersionConflict()).toBe(true);
    expect(component.autoSaveStatus()).toBe('CONFLICT');
    expect(component.conflictMessage()).toBe('Conflito de versão: rascunho atualizado em outra aba.');
    expect(toastSpy.warning).toHaveBeenCalledWith(
      'Conflito de Versão',
      'Conflito de versão: rascunho atualizado em outra aba.'
    );

    // Novos auto-saves, confirmSubmit e submitResolution devem permanecer bloqueados
    activityServiceSpy.submitActivity.mockClear();
    component.scheduleAutoSave();
    tick(1000);
    (component as any).persistDraftToBackend();
    component.confirmSubmit();
    component.submitResolution();
    expect(component.isConfirmSubmitOpen()).toBe(false);
    expect(activityServiceSpy.submitActivity).not.toHaveBeenCalled();

    // Recarregar rascunho atualizado limpa conflito, remove rascunho local obsoleto e busca versão nova
    localStorage.setItem('sigea_activity_draft_a1', JSON.stringify({ identifiedTriggers: [] }));
    activityServiceSpy.getActivityById.mockReturnValue(of({
      success: true,
      message: 'OK',
      data: {
        ...mockActivity,
        studentSubmission: {
          ...mockActivity.studentSubmission!,
          isDraft: true,
          version: 5,
          identifiedTriggers: [
            { triggerCode: 'M1', triggerName: 'Naloxona', clinicalJustification: 'Atualizada no servidor', isHarm: true, harmSeverityLetter: 'E' },
          ],
        },
      },
    } as any));

    component.reloadLatestDraft();
    expect(localStorage.getItem('sigea_activity_draft_a1')).toBeNull();
    expect(component.hasVersionConflict()).toBe(false);
    expect(component.submissionVersion()).toBe(5);

    // HTTP 409 durante envio definitivo (sem mensagem do servidor -> fallback)
    activityServiceSpy.submitActivity.mockReturnValue(throwError(() => ({ status: 409 })));
    component.submitResolution();
    expect(component.hasVersionConflict()).toBe(true);
    expect(component.autoSaveStatus()).toBe('CONFLICT');
    expect(component.conflictMessage()).toContain('versão mais recente');

    // reloadLatestDraft sem activityId não deve disparar requisição
    activityServiceSpy.getActivityById.mockClear();
    component.activityId = null;
    component.reloadLatestDraft();
    expect(activityServiceSpy.getActivityById).not.toHaveBeenCalled();
  }));

  it('deve renderizar os rótulos "Sim, Submeter" e "Revisar Prontuário" no diálogo de confirmação', () => {
    component.isConfirmSubmitOpen.set(true);
    fixture.detectChanges();

    const dialogText = fixture.nativeElement.textContent as string;
    expect(dialogText).toContain('Confirmar Envio da Resolução');
    expect(dialogText).toContain('Sim, Submeter');
    expect(dialogText).toContain('Revisar Prontuário');
  });
});
