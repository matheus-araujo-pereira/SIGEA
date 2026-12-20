import { Component, EventEmitter, Output, input } from '@angular/core';

/**
 * Rodapé padronizado de ações para páginas dedicadas de formulário no SIGEA.
 *
 * Renderiza ações de cancelamento e submissão responsivas (empilhadas no mobile
 * e alinhadas à direita a partir de `sm`), utilizando os tokens visuais globais.
 */
@Component({
  selector: 'app-form-actions-footer',
  standalone: true,
  imports: [],
  templateUrl: './form-actions-footer.component.html',
  host: { class: 'block' },
})
export class FormActionsFooterComponent {
  /** Rótulo do botão secundário de cancelamento. */
  readonly cancelLabel = input<string>('Cancelar');

  /** Rótulo do botão primário de submissão. */
  readonly submitLabel = input<string>('Salvar');

  /** Rótulo exibido durante o estado de envio (`submitting = true`). */
  readonly submittingLabel = input<string>('Salvando...');

  /** Indica se o formulário está em processamento assíncrono. */
  readonly submitting = input<boolean>(false);

  /** Desabilita o botão primário de submissão (ex.: formulário inválido). */
  readonly submitDisabled = input<boolean>(false);

  /** Controla se o botão de cancelamento deve ser exibido. */
  readonly showCancel = input<boolean>(true);

  /** Evento emitido quando o usuário clica no botão de cancelamento. */
  @Output() readonly cancelled = new EventEmitter<void>();

  /**
   * Manipula o clique no botão de cancelamento e notifica o componente pai.
   *
   * @returns void
   */
  onCancel(): void {
    this.cancelled.emit();
  }
}
