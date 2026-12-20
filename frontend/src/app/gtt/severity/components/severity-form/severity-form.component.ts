/**
 * @file severity-form.component.ts
 * @description Página dedicada de cadastro e edição de Categorias de Gravidade de Dano (NCC MERP adaptado pelo IHI).
 * @module SeverityFormComponent
 */

import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { HarmSeverityService } from '../../services/harm-severity.service';
import { ToastService } from '../../../../common/services/toast.service';
import { PageHeaderComponent } from '../../../../common/components/page-header/page-header.component';
import { FormActionsFooterComponent } from '../../../../common/components/form-actions-footer/form-actions-footer.component';
import { SkeletonLoaderComponent } from '../../../../common/components/skeleton-loader/skeleton-loader.component';

/**
 * Página dedicada reativa para parametrização cadastral de categorias NCC MERP (A a I).
 */
@Component({
  selector: 'app-severity-form',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    PageHeaderComponent,
    FormActionsFooterComponent,
    SkeletonLoaderComponent,
  ],
  templateUrl: './severity-form.component.html',
})
export class SeverityFormComponent implements OnInit {
  /** Fábrica de formulários reativos */
  private readonly fb = inject(FormBuilder);
  /** Rota ativa para leitura do parâmetro `:id` */
  private readonly route = inject(ActivatedRoute);
  /** Roteador para retorno à listagem */
  private readonly router = inject(Router);
  /** Serviço de comunicação com API de gravidades */
  private readonly severityService = inject(HarmSeverityService);
  /** Serviço de notificações Toast */
  private readonly toastService = inject(ToastService);

  /** Identificador da gravidade em edição (`null` quando em modo criação) */
  readonly severityId = signal<string | null>(null);
  /** Indica se a página está em modo de edição */
  readonly isEditing = computed<boolean>(() => this.severityId() !== null);
  /** Indicador de carregamento inicial do registro em edição */
  readonly isLoading = signal<boolean>(false);
  /** Indicador de salvamento em andamento */
  readonly isSaving = signal<boolean>(false);

  /** Formulário reativo de gravidade */
  readonly form = this.fb.group({
    categoryLetter: ['', [Validators.required, Validators.maxLength(5)]],
    name: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(150)]],
    description: ['', [Validators.required]],
    isHarm: [false],
  });

  /**
   * Inicializa a página detectando o parâmetro `:id` da rota e carregando a categoria quando em edição.
   */
  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.severityId.set(id);
      this.loadSeverity(id);
    }
  }

  /**
   * Carrega os dados de uma categoria de gravidade existente pelo identificador da rota.
   *
   * @param id UUID da categoria de gravidade
   */
  loadSeverity(id: string): void {
    this.isLoading.set(true);
    this.severityService.getSeverityById(id).subscribe({
      next: (res) => {
        this.form.patchValue({
          categoryLetter: res.data.categoryLetter,
          name: res.data.name,
          description: res.data.description,
          isHarm: res.data.isHarm,
        });
        this.isLoading.set(false);
      },
      error: () => {
        this.isLoading.set(false);
        this.toastService.error('Erro', 'Não foi possível carregar os dados da categoria de gravidade.');
        void this.router.navigate(['/admin/gtt/severities']);
      },
    });
  }

  /**
   * Cancela a operação e retorna à listagem administrativa de gravidades.
   */
  onCancel(): void {
    void this.router.navigate(['/admin/gtt/severities']);
  }

  /**
   * Submete o formulário para cadastro ou atualização da categoria de gravidade.
   */
  onSubmit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.isSaving.set(true);
    const raw = this.form.getRawValue();
    const id = this.severityId();

    if (id) {
      this.severityService
        .updateSeverity(id, {
          categoryLetter: raw.categoryLetter!.toUpperCase().trim(),
          name: raw.name!.trim(),
          description: raw.description!.trim(),
          isHarm: !!raw.isHarm,
        })
        .subscribe({
          next: () => {
            this.isSaving.set(false);
            this.toastService.success('Sucesso', 'Categoria de gravidade atualizada com sucesso.');
            void this.router.navigate(['/admin/gtt/severities']);
          },
          error: () => this.isSaving.set(false),
        });
    } else {
      this.severityService
        .createSeverity({
          categoryLetter: raw.categoryLetter!.toUpperCase().trim(),
          name: raw.name!.trim(),
          description: raw.description!.trim(),
          isHarm: !!raw.isHarm,
        })
        .subscribe({
          next: () => {
            this.isSaving.set(false);
            this.toastService.success('Sucesso', 'Categoria de gravidade cadastrada com sucesso.');
            void this.router.navigate(['/admin/gtt/severities']);
          },
          error: () => this.isSaving.set(false),
        });
    }
  }
}
