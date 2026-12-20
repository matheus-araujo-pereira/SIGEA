import { Component, EventEmitter, Output, input } from '@angular/core';

/**
 * Componente padronizado de estado vazio para listagens, tabelas e painéis sem registros.
 *
 * Apresenta mensagem limpa centralizada em card branco com ação primária opcional.
 */
@Component({
  selector: 'app-empty-state',
  standalone: true,
  imports: [],
  templateUrl: './empty-state.component.html',
  host: { class: 'block' },
})
export class EmptyStateComponent {
  /** Título principal exibido no estado vazio. */
  readonly title = input.required<string>();

  /** Descrição complementar opcional explicando o estado ou próximo passo. */
  readonly description = input<string | null>(null);

  /** Rótulo opcional do botão de ação primária. */
  readonly actionLabel = input<string | null>(null);

  /** Evento emitido ao acionar o botão primário do estado vazio. */
  @Output() readonly actionClick = new EventEmitter<void>();

  /**
   * Manipula o clique no botão de ação primária e notifica o componente pai.
   *
   * @returns void
   */
  onActionClick(): void {
    this.actionClick.emit();
  }
}
