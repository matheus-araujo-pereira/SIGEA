import { Component, EventEmitter, Output, computed, inject, input } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';

/**
 * Variantes visuais suportadas para a badge opcional do cabeçalho de página.
 */
export type PageHeaderBadgeVariant = 'info' | 'success' | 'warning' | 'neutral';

/**
 * Cabeçalho padronizado para todas as páginas da aplicação SIGEA (Desktop e Mobile).
 *
 * Centraliza o botão Voltar único, eyebrow institucional, título, subtítulo, badge
 * contextual e slot de ações (`[headerActions]`) sem overflow horizontal.
 */
@Component({
  selector: 'app-page-header',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './page-header.component.html',
  host: { class: 'block' },
})
export class PageHeaderComponent {
  /** Roteador Angular para navegação opcional quando `backRoute` é informado. */
  private readonly router = inject(Router);

  /** Título principal da página (obrigatório). */
  readonly title = input.required<string>();

  /** Subtítulo descritivo opcional exibido abaixo do título. */
  readonly subtitle = input<string | null>(null);

  /** Rótulo superior (eyebrow) de contexto de módulo ou seção. */
  readonly eyebrow = input<string | null>(null);

  /** Metadado complementar opcional exibido ao lado do eyebrow. */
  readonly eyebrowMeta = input<string | null>(null);

  /** Texto da badge opcional exibida junto ao título. */
  readonly badgeText = input<string | null>(null);

  /** Variante cromática da badge opcional. */
  readonly badgeVariant = input<PageHeaderBadgeVariant>('neutral');

  /** Controla a exibição do botão Voltar padronizado. */
  readonly showBack = input<boolean>(false);

  /** Rótulo textual do botão Voltar. */
  readonly backLabel = input<string>('Voltar');

  /** Rota de destino opcional para navegação direta ao clicar em Voltar. */
  readonly backRoute = input<string | readonly unknown[] | null>(null);

  /** Evento emitido sempre que o usuário clica no botão Voltar. */
  @Output() readonly backClick = new EventEmitter<void>();

  /**
   * Classes utilitárias TailwindCSS aplicadas à badge de acordo com `badgeVariant`.
   */
  readonly badgeClasses = computed<string>(() => {
    switch (this.badgeVariant()) {
      case 'info':
        return 'bg-clinical-50 text-clinical-700 border-clinical-200';
      case 'success':
        return 'bg-emerald-50 text-emerald-700 border-emerald-200';
      case 'warning':
        return 'bg-amber-50 text-amber-700 border-amber-200';
      case 'neutral':
      default:
        return 'bg-slate-100 text-slate-700 border-slate-200';
    }
  });

  /**
   * Manipula o clique no botão Voltar emitindo `backClick` e navegando
   * automaticamente caso `backRoute` tenha sido informado.
   *
   * @returns void
   */
  onBackClick(): void {
    this.backClick.emit();
    const route = this.backRoute();
    if (route !== null) {
      if (Array.isArray(route)) {
        void this.router.navigate([...route]);
      } else {
        void this.router.navigateByUrl(route as string);
      }
    }
  }
}
