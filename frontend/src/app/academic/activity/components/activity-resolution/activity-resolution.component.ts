import { Component, DestroyRef, OnDestroy, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterModule } from '@angular/router';
import { ActivityService } from '../../services/activity.service';
import { GttTriggerService } from '../../../../gtt/trigger/services/gtt-trigger.service';
import { HarmSeverityService } from '../../../../gtt/severity/services/harm-severity.service';
import { ToastService } from '../../../../common/services/toast.service';
import {
  ActivityDetailDTO,
  ClinicalCaseData,
  FiveWTwoHItemData,
  GutItemData,
  IdentifiedTriggerData,
  IshikawaData,
  PdcaData,
  QualityToolsData,
  SubmissionCreateDTO,
  SwotData,
  TriggerDraftFormState,
} from '../../models/activity.model';
import { GttTrigger } from '../../../../gtt/trigger/models/gtt-trigger.model';
import { HarmSeverity } from '../../../../gtt/severity/models/harm-severity.model';
import { getTriggerEvidenceText } from '../../utils/quality-tools-display.util';
import { ConfirmDialogComponent } from '../../../../common/components/confirm-dialog/confirm-dialog.component';
import { ResolutionHeaderComponent } from './resolution-header/resolution-header.component';
import { PatientRecordViewerComponent } from './patient-record-viewer/patient-record-viewer.component';
import { TriggerDetectorPanelComponent } from './trigger-detector-panel/trigger-detector-panel.component';
import { IshikawaToolComponent } from './quality-tools/ishikawa-tool/ishikawa-tool.component';
import { GutMatrixToolComponent } from './quality-tools/gut-matrix-tool/gut-matrix-tool.component';
import { FiveWTwoHToolComponent } from './quality-tools/five-w-two-h-tool/five-w-two-h-tool.component';
import { PdcaToolComponent } from './quality-tools/pdca-tool/pdca-tool.component';
import { SwotToolComponent } from './quality-tools/swot-tool/swot-tool.component';
import { SkeletonLoaderComponent } from '../../../../common/components/skeleton-loader/skeleton-loader.component';

/**
 * Interface interativa do estudante para resolução de Atividade Avaliativa,
 * com visualizador de prontuário simulado, cronômetro IHI de 20 min, rastreador de gatilhos
 * e suíte de Ferramentas da Qualidade (Ishikawa 6M, GUT, 5W2H, PDCA, SWOT e Brainstorming).
 */
@Component({
  selector: 'app-activity-resolution',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    RouterModule,
    ConfirmDialogComponent,
    ResolutionHeaderComponent,
    PatientRecordViewerComponent,
    TriggerDetectorPanelComponent,
    IshikawaToolComponent,
    GutMatrixToolComponent,
    FiveWTwoHToolComponent,
    PdcaToolComponent,
    SwotToolComponent,
    SkeletonLoaderComponent
  ],
  templateUrl: './activity-resolution.component.html'
})
export class ActivityResolutionComponent implements OnInit, OnDestroy {
  /** Rota ativa para identificação da atividade avaliativa */
  private readonly route = inject(ActivatedRoute);
  /** Serviço de navegação de rotas SPA */
  private readonly router = inject(Router);
  /** Serviço de gestão de atividades */
  private readonly activityService = inject(ActivityService);
  /** Serviço de catálogo de gatilhos clínicos GTT */
  private readonly triggerService = inject(GttTriggerService);
  /** Serviço de gravidade de dano NCC MERP */
  private readonly severityService = inject(HarmSeverityService);
  /** Serviço de notificações de toast */
  private readonly toast = inject(ToastService);
  /** Referência de destruição para ciclo de vida do componente */
  private readonly destroyRef = inject(DestroyRef);

  /**
   * Detalhes da atividade avaliativa carregada.
   */
  readonly activity = signal<ActivityDetailDTO | null>(null);

  /**
   * Indica se a atividade e o prontuário simulado estão sendo carregados.
   */
  readonly isLoading = signal<boolean>(true);

  /**
   * Catálogo de gatilhos clínicos disponíveis para auditoria.
   */
  readonly availableTriggers = signal<GttTrigger[]>([]);

  /**
   * Classificações de severidade de dano NCC MERP.
   */
  readonly harmSeverities = signal<HarmSeverity[]>([]);

  /**
   * Aba principal ativa: RECORD (Prontuário), TRIGGERS (Gatilhos) ou QUALITY (Ferramentas da Qualidade).
   */
  readonly activeMainTab = signal<'RECORD' | 'TRIGGERS' | 'QUALITY'>('RECORD');

  /**
   * Ferramenta da qualidade atualmente ativa na visualização.
   */
  readonly activeQualityTool = signal<'ISHIKAWA' | 'GUT' | '5W2H' | 'PDCA' | 'SWOT'>('ISHIKAWA');

  /**
   * Tempo restante em segundos (iniciando em 20 minutos / 1200 segundos).
   */
  readonly timerSeconds = signal(1200);

  /**
   * Indica se o cronômetro está em pausa.
   */
  readonly isTimerPaused = signal(false);
  /** Handle do setInterval para controle do cronômetro */
  private timerInterval: any = null;
  /** Handle do timer de debounce para auto-save */
  private autoSaveTimeout: ReturnType<typeof setTimeout> | null = null;

  /**
   * Estado visual discreto do salvamento automático de rascunho.
   */
  readonly autoSaveStatus = signal<'IDLE' | 'SAVING' | 'SAVED' | 'ERROR' | 'CONFLICT'>('IDLE');

  /**
   * Versão atual da submissão para controle de concorrência otimista (Optimistic Locking).
   */
  readonly submissionVersion = signal<number | undefined>(undefined);

  /**
   * Indica conflito de concorrência otimista (HTTP 409), pausando novos auto-saves até recarregar.
   */
  readonly hasVersionConflict = signal(false);

  /**
   * Mensagem explicativa exibida no banner de conflito de versão (HTTP 409).
   */
  readonly conflictMessage = signal('');

  /**
   * Bloqueia edições quando a atividade já foi submetida definitivamente ou avaliada.
   */
  readonly isReadOnly = signal(false);

  /**
   * Lista de gatilhos clínicos identificados pelo estudante na auditoria.
   */
  readonly identifiedTriggers = signal<IdentifiedTriggerData[]>([]);
  /** Módulo GTT selecionado no filtro do painel de gatilhos */
  selectedModuleCode = '';
  /** Código do gatilho clínico atualmente selecionado no formulário */
  selectedTriggerCode = '';
  /** Flag indicando se o gatilho ocasionou dano ao paciente (NCC MERP E a I) */
  isHarmSelected = false;
  /** Letra de gravidade de dano NCC MERP selecionada */
  selectedHarmSeverityLetter = 'E';
  /** Anotações e justificativa clínica do discente para o gatilho detectado */
  triggerNotes = '';
  /** Índice do gatilho atualmente em edição durante o rascunho */
  editingTriggerIndex: number | null = null;

  /**
   * Dados estruturados das Ferramentas da Qualidade preenchidas pelo aluno.
   */
  qualityTools: QualityToolsData = {
    ishikawa: {
      centralProblem: '',
      methodCauses: [''],
      manpowerCauses: [''],
      materialCauses: [''],
      machineCauses: [''],
      environmentCauses: [''],
      measurementCauses: [''],
    },
    gutItems: [],
    fiveWTwoHItems: [],
    pdca: { plan: '', doPhase: '', checkPhase: '', actPhase: '' },
    swot: { strengths: [''], weaknesses: [''], opportunities: [''], threats: [''] },
    brainstormingNotes: [],
  };

  /**
   * Lista de opções de ferramentas da qualidade para navegação por abas.
   */
  readonly toolsList = [
    { key: 'ISHIKAWA' as const, name: 'Ishikawa (6M)' },
    { key: 'GUT' as const, name: 'Matriz GUT' },
    { key: '5W2H' as const, name: '5W2H' },
    { key: 'PDCA' as const, name: 'PDCA / PDSA' },
    { key: 'SWOT' as const, name: 'SWOT & Brainstorming' },
  ];

  /**
   * Controle de abertura do diálogo de confirmação de envio da submissão.
   */
  readonly isConfirmSubmitOpen = signal(false);

  /**
   * Identificador da atividade atual.
   */
  activityId: string | null = null;

  /**
   * Ciclo de inicialização: obtém o ID da atividade, carrega triggers, severidades e inicia o timer.
   */
  ngOnInit(): void {
    this.loadTriggersAndSeverities();

    const directId = this.route.snapshot?.paramMap?.get('activityId') || this.route.snapshot?.paramMap?.get('id');
    if (directId) {
      this.activityId = directId;
      this.loadActivity(directId);
      this.startTimer();
    } else if (this.route.paramMap) {
      this.route.paramMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((params) => {
        const id = params.get('activityId') || params.get('id');
        if (id && id !== this.activityId) {
          this.activityId = id;
          this.loadActivity(id);
          this.startTimer();
        }
      });
    }
  }

  /**
   * Limpeza de timers e assinaturas ao destruir o componente.
   */
  ngOnDestroy(): void {
    this.stopTimer();
    this.cancelPendingAutoSave();
  }

  /**
   * Acesso aos dados do prontuário simulado.
   */
  clinicalCase(): ClinicalCaseData | undefined {
    return this.activity()?.clinicalCaseData;
  }

  /**
   * Inicial do paciente para avatar.
   */
  patientInitial(): string {
    const name = this.clinicalCase()?.patientName;
    return name ? name.charAt(0).toUpperCase() : 'P';
  }

  /**
   * Retorna o estado atual do formulário de gatilho para persistência entre abas.
   */
  getTriggerFormState(): TriggerDraftFormState {
    return {
      selectedModuleCode: this.selectedModuleCode,
      selectedTriggerCode: this.selectedTriggerCode,
      isHarmSelected: this.isHarmSelected,
      selectedHarmSeverityLetter: this.selectedHarmSeverityLetter,
      triggerNotes: this.triggerNotes,
      editingIndex: this.editingTriggerIndex,
    };
  }

  /**
   * Atualiza o estado persistido do formulário de gatilho e dispara auto-save local/remoto.
   */
  onTriggerFormStateChange(state: TriggerDraftFormState): void {
    this.applyTriggerFormState(state);
    this.scheduleAutoSave();
  }

  /**
   * Carrega os dados da atividade avaliativa e eventual submissão prévia (rascunho ou definitiva).
   */
  loadActivity(id: string): void {
    this.isLoading.set(true);
    this.activityService.getActivityById(id).subscribe({
      next: (res) => {
        this.isLoading.set(false);
        const sub = res.data.studentSubmission;
        const hasFinalSubmission = Boolean(sub && (sub.isDraft === false || sub.isGraded));
        if (this.isActivityExpired(res.data) && !hasFinalSubmission) {
          this.blockExpiredAccess();
          return;
        }
        this.activity.set(res.data);
        this.hasVersionConflict.set(false);
        this.conflictMessage.set('');
        if (sub) {
          this.submissionVersion.set(sub.version);
          this.identifiedTriggers.set(sub.identifiedTriggers || []);
          if (sub.qualityToolsData) {
            this.qualityTools = this.mergeQualityTools(sub.qualityToolsData);
          }
          if (hasFinalSubmission) {
            this.isReadOnly.set(true);
            this.clearLocalDraft(id);
            return;
          }
          this.isReadOnly.set(false);
        } else {
          this.submissionVersion.set(undefined);
          this.isReadOnly.set(false);
        }
        this.restoreLocalDraft(id);
      },
      error: (err) => {
        this.isLoading.set(false);
        this.stopTimer();
        this.cancelPendingAutoSave();
        this.toast.error(err?.error?.message || 'Erro ao carregar detalhes da atividade.');
        this.router.navigate(['/academic/student/activities']);
      },
    });
  }

  /**
   * Carrega o catálogo de gatilhos GTT e severidades NCC MERP.
   */
  loadTriggersAndSeverities(): void {
    this.triggerService.listTriggers(undefined, undefined, true, 0, 100).subscribe({
      next: (res) => this.availableTriggers.set(res.data.content),
    });
    this.severityService.listHarmSeverities(undefined, true, 0, 20).subscribe({
      next: (res) => this.harmSeverities.set(res.data.content),
    });
  }

  /**
   * Inicializa o cronômetro regressivo IHI.
   */
  startTimer(): void {
    this.timerInterval = setInterval(() => {
      if (!this.isTimerPaused() && this.timerSeconds() > 0) {
        this.timerSeconds.update((s) => s - 1);
      }
    }, 1000);
  }

  /**
   * Alterna entre pausar e retomar o cronômetro.
   */
  toggleTimer(): void {
    this.isTimerPaused.update((p) => !p);
  }

  /**
   * Formata os segundos em mm:ss.
   */
  formattedTime(): string {
    const total = this.timerSeconds();
    const minutes = Math.floor(total / 60);
    const seconds = total % 60;
    return `${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}`;
  }

  /**
   * Recebe um gatilho adicionado a partir do painel de gatilhos.
   */
  onAddTriggerFromPanel(item: IdentifiedTriggerData): void {
    if (this.isReadOnly()) return;
    this.identifiedTriggers.update((items) => [...items, item]);
    this.scheduleAutoSave();
  }

  /**
   * Atualiza um gatilho previamente identificado durante o rascunho.
   */
  onUpdateTriggerFromPanel(event: { index: number; trigger: IdentifiedTriggerData }): void {
    if (this.isReadOnly()) return;
    this.identifiedTriggers.update((items) =>
      items.map((item, i) => (i === event.index ? event.trigger : item))
    );
    this.scheduleAutoSave();
  }

  /**
   * Adiciona um gatilho utilizando o estado de formulário interno.
   */
  addIdentifiedTrigger(): void {
    if (this.isReadOnly() || !this.selectedTriggerCode) return;
    const trimmedNotes = this.triggerNotes.trim();
    if (!trimmedNotes) {
      this.toast.error('A evidência clínica encontrada no prontuário é obrigatória.');
      return;
    }

    const trigger = this.availableTriggers().find((t) => t.code === this.selectedTriggerCode);

    const newItem: IdentifiedTriggerData = {
      triggerId: trigger?.id,
      triggerCode: this.selectedTriggerCode,
      triggerName: trigger?.name,
      moduleCode: trigger?.moduleCode,
      notes: trimmedNotes,
      clinicalJustification: trimmedNotes,
      isHarm: this.isHarmSelected,
      harmSeverityLetter: this.isHarmSelected ? this.selectedHarmSeverityLetter : undefined,
    };

    this.identifiedTriggers.update((items) => [...items, newItem]);
    this.selectedTriggerCode = '';
    this.triggerNotes = '';
    this.isHarmSelected = false;
    this.scheduleAutoSave();
  }

  /**
   * Remove um gatilho identificado por índice.
   */
  removeIdentifiedTrigger(index: number): void {
    if (this.isReadOnly()) return;
    this.identifiedTriggers.update((items) => items.filter((_, i) => i !== index));
    this.scheduleAutoSave();
  }

  /**
   * Adiciona causa no Diagrama de Ishikawa.
   */
  addIshikawaCause(type: 'method' | 'manpower' | 'material' | 'machine' | 'environment' | 'measurement'): void {
    if (this.isReadOnly()) return;
    const listKey = `${type}Causes` as keyof IshikawaData;
    (this.qualityTools.ishikawa![listKey] as string[]).push('');
    this.scheduleAutoSave();
  }

  /**
   * Remove causa no Diagrama de Ishikawa.
   */
  removeIshikawaCause(type: 'method' | 'manpower' | 'material' | 'machine' | 'environment' | 'measurement', index: number): void {
    if (this.isReadOnly()) return;
    const listKey = `${type}Causes` as keyof IshikawaData;
    (this.qualityTools.ishikawa![listKey] as string[]).splice(index, 1);
    this.scheduleAutoSave();
  }

  /**
   * Adiciona item na Matriz GUT.
   */
  addGutItem(): void {
    if (this.isReadOnly()) return;
    this.qualityTools.gutItems!.push({ problem: '', gravity: 3, urgency: 3, trend: 3 });
    this.scheduleAutoSave();
  }

  /**
   * Remove item da Matriz GUT.
   */
  removeGutItem(index: number): void {
    if (this.isReadOnly()) return;
    this.qualityTools.gutItems!.splice(index, 1);
    this.scheduleAutoSave();
  }

  /**
   * Calcula a pontuação GUT (G × U × T).
   */
  calculateGutScore(item: GutItemData): number {
    const g = item.gravity || 1;
    const u = item.urgency || 1;
    const t = item.trend || 1;
    return g * u * t;
  }

  /**
   * Adiciona ação na Matriz 5W2H.
   */
  addFiveWTwoHItem(): void {
    if (this.isReadOnly()) return;
    this.qualityTools.fiveWTwoHItems!.push({
      what: '',
      why: '',
      where: '',
      when: '',
      who: '',
      how: '',
      howMuch: '',
    });
    this.scheduleAutoSave();
  }

  /**
   * Remove ação da Matriz 5W2H.
   */
  removeFiveWTwoHItem(index: number): void {
    if (this.isReadOnly()) return;
    this.qualityTools.fiveWTwoHItems!.splice(index, 1);
    this.scheduleAutoSave();
  }

  /**
   * Adiciona item em quadrante da Matriz SWOT.
   */
  addSwotItem(quadrant: 'strengths' | 'weaknesses' | 'opportunities' | 'threats'): void {
    if (this.isReadOnly()) return;
    this.qualityTools.swot![quadrant]!.push('');
    this.scheduleAutoSave();
  }

  /**
   * Remove item de quadrante da Matriz SWOT.
   */
  removeSwotItem(quadrant: 'strengths' | 'weaknesses' | 'opportunities' | 'threats', index: number): void {
    if (this.isReadOnly()) return;
    this.qualityTools.swot![quadrant]!.splice(index, 1);
    this.scheduleAutoSave();
  }

  /**
   * Adiciona anotação livre de Brainstorming.
   */
  addBrainstormingNote(): void {
    if (this.isReadOnly()) return;
    this.qualityTools.brainstormingNotes!.push('');
    this.scheduleAutoSave();
  }

  /**
   * Remove anotação de Brainstorming.
   */
  removeBrainstormingNote(index: number): void {
    if (this.isReadOnly()) return;
    this.qualityTools.brainstormingNotes!.splice(index, 1);
    this.scheduleAutoSave();
  }

  /**
   * Agenda salvamento automático em cache local imediato e sincronização com o backend após debounce.
   */
  scheduleAutoSave(): void {
    if (this.isReadOnly() || this.hasVersionConflict() || !this.activityId) {
      return;
    }
    if (this.isActivityExpired(this.activity())) {
      this.blockExpiredAccess();
      return;
    }
    this.saveLocalDraft();
    this.autoSaveStatus.set('SAVING');
    this.cancelPendingAutoSave();
    this.autoSaveTimeout = setTimeout(() => {
      this.persistDraftToBackend();
    }, 1000);
  }

  /**
   * Descarta o rascunho local desatualizado, limpa o estado de conflito de versão
   * e recarrega a versão mais recente da atividade e da submissão a partir do servidor.
   */
  reloadLatestDraft(): void {
    if (!this.activityId) {
      return;
    }
    this.cancelPendingAutoSave();
    this.clearLocalDraft(this.activityId);
    this.hasVersionConflict.set(false);
    this.conflictMessage.set('');
    this.autoSaveStatus.set('IDLE');
    this.loadActivity(this.activityId);
  }

  /**
   * Abre o modal de confirmação para submeter a resolução.
   */
  confirmSubmit(): void {
    if (this.isReadOnly() || this.hasVersionConflict()) return;
    this.isConfirmSubmitOpen.set(true);
  }

  /**
   * Efetiva a submissão dos dados ao backend.
   */
  submitResolution(): void {
    this.isConfirmSubmitOpen.set(false);
    if (this.isReadOnly() || this.hasVersionConflict()) {
      return;
    }

    if (!this.activityId) {
      this.toast.error('Identificador de atividade não encontrado.');
      return;
    }

    const hasMissingEvidence = this.identifiedTriggers().some((t) => !getTriggerEvidenceText(t));
    if (hasMissingEvidence) {
      this.toast.error('Todos os gatilhos identificados devem possuir evidência clínica preenchida antes do envio.');
      this.activeMainTab.set('TRIGGERS');
      return;
    }

    this.cancelPendingAutoSave();
    const version = this.submissionVersion();
    const dto: SubmissionCreateDTO = {
      identifiedTriggers: this.identifiedTriggers(),
      qualityToolsData: this.qualityTools,
      isDraft: false,
      ...(version !== undefined ? { version } : {}),
    };

    this.activityService.submitActivity(this.activityId, dto, true).subscribe({
      next: (res) => {
        if (res?.data?.version !== undefined) {
          this.submissionVersion.set(res.data.version);
        }
        this.clearLocalDraft(this.activityId!);
        this.toast.success('Resolução enviada com sucesso!');
        this.router.navigate(['/academic/student/activities']);
      },
      error: (err) => {
        if (err?.status === 409) {
          this.handleVersionConflict(err);
          return;
        }
        this.toast.error(err?.error?.message || 'Erro ao submeter resolução.');
      },
    });
  }

  /**
   * Retorna para a página de atividades do estudante.
   */
  goBack(): void {
    this.router.navigate(['/academic/student/activities']);
  }

  private persistDraftToBackend(): void {
    if (!this.activityId || this.isReadOnly() || this.hasVersionConflict()) {
      return;
    }
    const version = this.submissionVersion();
    const dto: SubmissionCreateDTO = {
      identifiedTriggers: this.identifiedTriggers(),
      qualityToolsData: this.qualityTools,
      isDraft: true,
      ...(version !== undefined ? { version } : {}),
    };
    this.activityService.submitActivity(this.activityId, dto, true).subscribe({
      next: (res) => {
        if (res?.data?.version !== undefined) {
          this.submissionVersion.set(res.data.version);
        }
        this.autoSaveStatus.set('SAVED');
      },
      error: (err) => {
        if (err?.status === 409) {
          this.handleVersionConflict(err);
          return;
        }
        this.autoSaveStatus.set('ERROR');
      },
    });
  }

  private handleVersionConflict(err?: { error?: { message?: string } }): void {
    this.cancelPendingAutoSave();
    const message =
      err?.error?.message ||
      'Existe uma versão mais recente deste rascunho salva no servidor. Recarregue o rascunho atualizado para continuar.';
    this.hasVersionConflict.set(true);
    this.conflictMessage.set(message);
    this.autoSaveStatus.set('CONFLICT');
    this.toast.warning('Conflito de Versão', message);
  }

  private cancelPendingAutoSave(): void {
    if (this.autoSaveTimeout) {
      clearTimeout(this.autoSaveTimeout);
      this.autoSaveTimeout = null;
    }
  }

  private stopTimer(): void {
    if (this.timerInterval) {
      clearInterval(this.timerInterval);
      this.timerInterval = null;
    }
  }

  private isActivityExpired(act: ActivityDetailDTO | null): boolean {
    if (!act) {
      return false;
    }
    return Boolean(act.isExpired) || (Boolean(act.deadline) && new Date(act.deadline).getTime() < Date.now());
  }

  private blockExpiredAccess(): void {
    this.stopTimer();
    this.cancelPendingAutoSave();
    this.toast.error('O prazo limite para entrega desta atividade já expirou. O acesso foi bloqueado.');
    this.router.navigate(['/academic/student/activities']);
  }

  private getDraftKey(activityId: string): string {
    return `sigea_activity_draft_${activityId}`;
  }

  private saveLocalDraft(): void {
    const payload = {
      identifiedTriggers: this.identifiedTriggers(),
      qualityTools: this.qualityTools,
      triggerFormState: this.getTriggerFormState(),
    };
    localStorage.setItem(this.getDraftKey(this.activityId!), JSON.stringify(payload));
  }

  private restoreLocalDraft(activityId: string): void {
    const raw = localStorage.getItem(this.getDraftKey(activityId));
    if (!raw) {
      return;
    }
    try {
      const parsed = JSON.parse(raw);
      if (Array.isArray(parsed.identifiedTriggers)) {
        this.identifiedTriggers.set(parsed.identifiedTriggers);
      }
      if (parsed.qualityTools) {
        this.qualityTools = this.mergeQualityTools(parsed.qualityTools);
      }
      if (parsed.triggerFormState) {
        this.applyTriggerFormState(parsed.triggerFormState);
      }
      this.autoSaveStatus.set('SAVED');
    } catch {
      this.clearLocalDraft(activityId);
    }
  }

  private clearLocalDraft(activityId: string): void {
    localStorage.removeItem(this.getDraftKey(activityId));
  }

  private applyTriggerFormState(state: TriggerDraftFormState): void {
    this.selectedModuleCode = state.selectedModuleCode;
    this.selectedTriggerCode = state.selectedTriggerCode;
    this.isHarmSelected = state.isHarmSelected;
    this.selectedHarmSeverityLetter = state.selectedHarmSeverityLetter;
    this.triggerNotes = state.triggerNotes;
    this.editingTriggerIndex = state.editingIndex;
  }

  private mergeQualityTools(incoming: QualityToolsData): QualityToolsData {
    return {
      ishikawa: {
        ...this.qualityTools.ishikawa,
        ...incoming.ishikawa,
      },
      gutItems: incoming.gutItems || [],
      fiveWTwoHItems: incoming.fiveWTwoHItems || [],
      pdca: {
        ...this.qualityTools.pdca,
        ...incoming.pdca,
      },
      swot: {
        ...this.qualityTools.swot,
        ...incoming.swot,
      },
      brainstormingNotes: incoming.brainstormingNotes || [],
    };
  }
}
