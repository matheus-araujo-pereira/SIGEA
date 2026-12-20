/**
 * @file trigger-guide.component.ts
 * @description Tela de Consulta Rápida e Guia Educacional dos 53 Gatilhos IHI-GTT.
 * @module TriggerGuideComponent
 */

import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { GttTriggerService } from '../../services/gtt-trigger.service';
import { GttModuleService } from '../../../module/services/gtt-module.service';
import { GttTrigger } from '../../models/gtt-trigger.model';
import { GttModule } from '../../../module/models/gtt-module.model';
import { SkeletonLoaderComponent } from '../../../../common/components/skeleton-loader/skeleton-loader.component';
import { PageHeaderComponent } from '../../../../common/components/page-header/page-header.component';
import { EmptyStateComponent } from '../../../../common/components/empty-state/empty-state.component';

/**
 * Guia clínico de gatilhos IHI-GTT em grade responsiva de cards abertos com busca e filtros por módulo.
 */
@Component({
  selector: 'app-trigger-guide',
  standalone: true,
  imports: [CommonModule, FormsModule, SkeletonLoaderComponent, PageHeaderComponent, EmptyStateComponent],
  templateUrl: './trigger-guide.component.html',
})
export class TriggerGuideComponent implements OnInit {
  /** Referência de destruição para ciclo de vida do componente */
  private readonly destroyRef = inject(DestroyRef);
  /** Serviço de comunicação com API de gatilhos */
  private readonly triggerService = inject(GttTriggerService);
  /** Serviço de comunicação com API de módulos */
  private readonly moduleService = inject(GttModuleService);
  /** Rota ativa para capturar parâmetro de query opcional */
  private readonly route = inject(ActivatedRoute);

  /** Lista reativa de todos os gatilhos carregados em ordem alfanumérica natural */
  readonly triggers = signal<GttTrigger[]>([]);
  /** Lista reativa de módulos disponíveis em ordem alfabética */
  readonly modules = signal<GttModule[]>([]);
  /** Indicador de carregamento em andamento */
  readonly isLoading = signal<boolean>(false);

  /** Termo de busca textual */
  searchQuery = '';
  /** ID do módulo atualmente filtrado (vazio se todos) */
  selectedModuleId = '';

  /**
   * Inicializa o componente escutando a query da URL e carregando os dados.
   */
  ngOnInit(): void {
    this.route.queryParams.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((params) => {
      if (params['moduleId']) {
        this.selectedModuleId = params['moduleId'];
      }
      this.loadData();
    });
  }

  /**
   * Executa a busca em cascata de módulos e catálogo de gatilhos, garantindo ordenação alfabética e natural.
   */
  loadData(): void {
    this.isLoading.set(true);
    this.moduleService.getCatalog().subscribe({
      next: (modRes) => {
        this.modules.set(this.sortModulesAlphabetically(modRes.data));
        this.triggerService.getCatalog().subscribe({
          next: (trigRes) => {
            this.isLoading.set(false);
            this.triggers.set(this.sortTriggersNaturally(trigRes.data));
          },
          error: () => this.isLoading.set(false),
        });
      },
      error: () => this.isLoading.set(false),
    });
  }

  /**
   * Altera o módulo selecionado para filtragem.
   *
   * @param moduleId UUID do módulo ou string vazia para todos
   */
  selectModule(moduleId: string): void {
    this.selectedModuleId = moduleId;
  }

  /**
   * Retorna o rótulo limpo do chip de filtro do módulo sem duplicar código e nome.
   *
   * @param mod Módulo GTT
   * @returns Rótulo amigável para exibição no chip
   */
  getModuleChipLabel(mod: GttModule): string {
    const normalized = mod.code.trim().toUpperCase();
    if (normalized === 'UTI' || normalized === 'I') {
      return 'Cuidados Intensivos';
    }
    if (normalized === 'URGENCIA' || normalized === 'E') {
      return 'Urgência/PA';
    }
    return mod.name;
  }

  /**
   * Mapeia o código canônico do módulo para a mesma paleta de cores do Catálogo de Módulos GTT.
   *
   * @param code Código do módulo (C, M, S, I, P, E ou nome canônico)
   * @returns String com classes Tailwind para fundo, texto e borda
   */
  getModuleColor(code: string): string {
    const normalized = code.trim().toUpperCase();
    switch (normalized) {
      case 'C':
      case 'CUIDADOS':
        return 'bg-blue-50 text-blue-700 border border-blue-200';
      case 'M':
      case 'MEDICACAO':
        return 'bg-amber-50 text-amber-700 border border-amber-200';
      case 'S':
      case 'CIRURGICO':
        return 'bg-emerald-50 text-emerald-700 border border-emerald-200';
      case 'I':
      case 'UTI':
        return 'bg-purple-50 text-purple-700 border border-purple-200';
      case 'P':
      case 'PERINATAL':
        return 'bg-rose-50 text-rose-700 border border-rose-200';
      case 'E':
      case 'URGENCIA':
        return 'bg-orange-50 text-orange-700 border border-orange-200';
      default:
        return 'bg-slate-50 text-slate-700 border border-slate-200';
    }
  }

  /**
   * Filtra a lista de gatilhos com base no módulo selecionado e no termo de busca,
   * preservando a ordenação natural alfanumérica por código.
   *
   * @returns Array de gatilhos que atendem aos filtros
   */
  filteredTriggers(): GttTrigger[] {
    const q = this.searchQuery.toLowerCase().trim();
    return this.triggers().filter((t) => {
      const matchesModule = !this.selectedModuleId || t.moduleId === this.selectedModuleId;
      const matchesQuery =
        !q ||
        t.code.toLowerCase().includes(q) ||
        t.name.toLowerCase().includes(q) ||
        t.description.toLowerCase().includes(q) ||
        t.moduleName.toLowerCase().includes(q);

      return matchesModule && matchesQuery;
    });
  }

  /**
   * Ordena módulos alfabeticamente pelo nome (locale pt-BR), com desempate por código.
   */
  private sortModulesAlphabetically(list: GttModule[]): GttModule[] {
    return [...list].sort(
      (a, b) => a.name.localeCompare(b.name, 'pt-BR') || a.code.localeCompare(b.code, 'pt-BR')
    );
  }

  /**
   * Ordena gatilhos em ordem alfanumérica natural (prefixo de letras ASC, parte numérica inteira ASC, código ASC).
   */
  private sortTriggersNaturally(list: GttTrigger[]): GttTrigger[] {
    return [...list].sort((a, b) => this.compareTriggerCodesNatural(a.code, b.code));
  }

  /**
   * Compara dois códigos de gatilho em ordem alfanumérica natural (ex: C2 antes de C10).
   */
  private compareTriggerCodesNatural(codeA: string, codeB: string): number {
    const prefixA = codeA.replace(/[0-9].*$/, '');
    const prefixB = codeB.replace(/[0-9].*$/, '');
    const prefixDiff = prefixA.localeCompare(prefixB, 'pt-BR');
    if (prefixDiff !== 0) {
      return prefixDiff;
    }

    const numA = parseInt(codeA.replace(/\D/g, ''), 10) || 0;
    const numB = parseInt(codeB.replace(/\D/g, ''), 10) || 0;
    if (numA !== numB) {
      return numA - numB;
    }

    return codeA.localeCompare(codeB, 'pt-BR');
  }
}
