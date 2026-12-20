/**
 * @file module-form.component.ts
 * @description Página dedicada para cadastro e edição de Módulos do IHI Global Trigger Tool (IHI-GTT).
 * @module ModuleFormComponent
 */

import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { GttModuleService } from '../../services/gtt-module.service';
import { ToastService } from '../../../../common/services/toast.service';
import { PageHeaderComponent } from '../../../../common/components/page-header/page-header.component';
import { FormActionsFooterComponent } from '../../../../common/components/form-actions-footer/form-actions-footer.component';
import { SkeletonLoaderComponent } from '../../../../common/components/skeleton-loader/skeleton-loader.component';

/**
 * Página dedicada reativa para criação e edição de Módulos GTT com suporte a recarregamento direto por URL.
 */
@Component({
  selector: 'app-module-form',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    PageHeaderComponent,
    FormActionsFooterComponent,
    SkeletonLoaderComponent,
  ],
  templateUrl: './module-form.component.html',
})
export class ModuleFormComponent implements OnInit {
  /** Fábrica de formulários reativos */
  private readonly fb = inject(FormBuilder);
  /** Rota ativa para leitura do parâmetro `:id` */
  private readonly route = inject(ActivatedRoute);
  /** Roteador para retorno à listagem */
  private readonly router = inject(Router);
  /** Serviço de comunicação com API de módulos GTT */
  private readonly moduleService = inject(GttModuleService);
  /** Serviço de notificações visuais */
  private readonly toastService = inject(ToastService);

  /** Identificador do módulo em edição (`null` quando em modo criação) */
  readonly moduleId = signal<string | null>(null);
  /** Indica se a página está em modo de edição */
  readonly isEditing = computed<boolean>(() => this.moduleId() !== null);
  /** Indicador de carregamento inicial do registro em edição */
  readonly isLoading = signal<boolean>(false);
  /** Indicador de operação de salvamento em andamento */
  readonly isSaving = signal<boolean>(false);

  /** Formulário reativo de dados cadastrais do módulo */
  readonly form = this.fb.group({
    code: ['', [Validators.required, Validators.maxLength(10)]],
    name: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(100)]],
    description: [''],
  });

  /**
   * Inicializa a página detectando o parâmetro `:id` da rota e carregando o módulo quando em edição.
   */
  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.moduleId.set(id);
      this.loadModule(id);
    }
  }

  /**
   * Carrega os dados de um módulo existente via API pelo identificador da rota.
   *
   * @param id UUID do módulo GTT
   */
  loadModule(id: string): void {
    this.isLoading.set(true);
    this.moduleService.getModuleById(id).subscribe({
      next: (res) => {
        this.form.patchValue({
          code: res.data.code,
          name: res.data.name,
          description: res.data.description || '',
        });
        this.isLoading.set(false);
      },
      error: () => {
        this.isLoading.set(false);
        this.toastService.error('Erro', 'Não foi possível carregar os dados do módulo GTT.');
        void this.router.navigate(['/admin/gtt/modules']);
      },
    });
  }

  /**
   * Cancela a edição/criação e retorna à listagem administrativa de módulos.
   */
  onCancel(): void {
    void this.router.navigate(['/admin/gtt/modules']);
  }

  /**
   * Submete os dados do formulário para criação ou atualização de módulo.
   */
  onSubmit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.isSaving.set(true);
    const raw = this.form.getRawValue();
    const id = this.moduleId();

    if (id) {
      this.moduleService
        .updateModule(id, {
          code: raw.code!,
          name: raw.name!,
          description: raw.description,
        })
        .subscribe({
          next: () => {
            this.isSaving.set(false);
            this.toastService.success('Sucesso', 'Módulo GTT atualizado com sucesso.');
            void this.router.navigate(['/admin/gtt/modules']);
          },
          error: () => this.isSaving.set(false),
        });
    } else {
      this.moduleService
        .createModule({
          code: raw.code!,
          name: raw.name!,
          description: raw.description,
        })
        .subscribe({
          next: () => {
            this.isSaving.set(false);
            this.toastService.success('Sucesso', 'Módulo GTT cadastrado com sucesso.');
            void this.router.navigate(['/admin/gtt/modules']);
          },
          error: () => this.isSaving.set(false),
        });
    }
  }
}
