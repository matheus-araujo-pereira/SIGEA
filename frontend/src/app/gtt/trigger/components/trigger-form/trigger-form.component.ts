/**
 * @file trigger-form.component.ts
 * @description Página dedicada de cadastro e edição de Gatilhos Clínicos do IHI Global Trigger Tool (IHI-GTT).
 * @module TriggerFormComponent
 */

import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { GttTriggerService } from '../../services/gtt-trigger.service';
import { GttModuleService } from '../../../module/services/gtt-module.service';
import { ToastService } from '../../../../common/services/toast.service';
import { GttModule } from '../../../module/models/gtt-module.model';
import { PageHeaderComponent } from '../../../../common/components/page-header/page-header.component';
import { FormActionsFooterComponent } from '../../../../common/components/form-actions-footer/form-actions-footer.component';
import { SkeletonLoaderComponent } from '../../../../common/components/skeleton-loader/skeleton-loader.component';

/**
 * Página dedicada reativa para cadastro e atualização de gatilhos clínicos vinculados a módulos assistenciais.
 */
@Component({
  selector: 'app-trigger-form',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    PageHeaderComponent,
    FormActionsFooterComponent,
    SkeletonLoaderComponent,
  ],
  templateUrl: './trigger-form.component.html',
})
export class TriggerFormComponent implements OnInit {
  /** Fábrica de formulários reativos */
  private readonly fb = inject(FormBuilder);
  /** Rota ativa para leitura do parâmetro `:id` */
  private readonly route = inject(ActivatedRoute);
  /** Roteador para retorno à listagem */
  private readonly router = inject(Router);
  /** Serviço de comunicação com API de gatilhos */
  private readonly triggerService = inject(GttTriggerService);
  /** Serviço de consulta de módulos ativos */
  private readonly moduleService = inject(GttModuleService);
  /** Serviço de notificações visuais */
  private readonly toastService = inject(ToastService);

  /** Identificador do gatilho em edição (`null` quando em modo criação) */
  readonly triggerId = signal<string | null>(null);
  /** Indica se a página está operando em modo de edição */
  readonly isEditing = computed<boolean>(() => this.triggerId() !== null);
  /** Lista de módulos ativos para o dropdown de vínculo */
  readonly modules = signal<GttModule[]>([]);
  /** Indicador de carregamento inicial do registro em edição */
  readonly isLoading = signal<boolean>(false);
  /** Indicador de operação de salvamento em andamento */
  readonly isSaving = signal<boolean>(false);

  /** Formulário reativo de dados cadastrais do gatilho */
  readonly form = this.fb.group({
    moduleId: ['', [Validators.required]],
    code: ['', [Validators.required, Validators.maxLength(10)]],
    name: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(150)]],
    description: ['', [Validators.required]],
  });

  /**
   * Inicializa a página carregando os módulos ativos e, se houver `:id`, o gatilho em edição.
   */
  ngOnInit(): void {
    this.loadModules();
    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.triggerId.set(id);
      this.loadTrigger(id);
    }
  }

  /**
   * Carrega o catálogo de módulos ativos para preenchimento do select `moduleId`.
   */
  loadModules(): void {
    this.moduleService.getCatalog().subscribe({
      next: (res) => this.modules.set(res.data),
    });
  }

  /**
   * Carrega os dados do gatilho clínico pelo identificador da rota.
   *
   * @param id UUID do gatilho clínico
   */
  loadTrigger(id: string): void {
    this.isLoading.set(true);
    this.triggerService.getTriggerById(id).subscribe({
      next: (res) => {
        this.form.patchValue({
          moduleId: res.data.moduleId,
          code: res.data.code,
          name: res.data.name,
          description: res.data.description,
        });
        this.isLoading.set(false);
      },
      error: () => {
        this.isLoading.set(false);
        this.toastService.error('Erro', 'Não foi possível carregar os dados do gatilho clínico.');
        void this.router.navigate(['/admin/gtt/triggers']);
      },
    });
  }

  /**
   * Cancela a operação e retorna à listagem administrativa de gatilhos.
   */
  onCancel(): void {
    void this.router.navigate(['/admin/gtt/triggers']);
  }

  /**
   * Submete os dados do formulário para criação ou atualização de gatilho clínico.
   */
  onSubmit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.isSaving.set(true);
    const raw = this.form.getRawValue();
    const id = this.triggerId();

    if (id) {
      this.triggerService
        .updateTrigger(id, {
          moduleId: raw.moduleId!,
          code: raw.code!,
          name: raw.name!,
          description: raw.description!,
        })
        .subscribe({
          next: () => {
            this.isSaving.set(false);
            this.toastService.success('Sucesso', 'Gatilho GTT atualizado com sucesso.');
            void this.router.navigate(['/admin/gtt/triggers']);
          },
          error: () => this.isSaving.set(false),
        });
    } else {
      this.triggerService
        .createTrigger({
          moduleId: raw.moduleId!,
          code: raw.code!,
          name: raw.name!,
          description: raw.description!,
        })
        .subscribe({
          next: () => {
            this.isSaving.set(false);
            this.toastService.success('Sucesso', 'Gatilho GTT cadastrado com sucesso.');
            void this.router.navigate(['/admin/gtt/triggers']);
          },
          error: () => this.isSaving.set(false),
        });
    }
  }
}
