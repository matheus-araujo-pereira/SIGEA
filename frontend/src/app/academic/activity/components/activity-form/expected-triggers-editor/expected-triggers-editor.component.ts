import { Component, EventEmitter, Input, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormArray, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { GttTrigger } from '../../../../../gtt/trigger/models/gtt-trigger.model';
import { HarmSeverity } from '../../../../../gtt/severity/models/harm-severity.model';

/**
 * Seção opcional e recolhível para configuração do Gabarito Clínico (Padrão-Ouro IHI-GTT)
 * nos formulários docentes de atividade avaliativa, jamais exposta aos estudantes.
 */
@Component({
  selector: 'app-expected-triggers-editor',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './expected-triggers-editor.component.html'
})
export class ExpectedTriggersEditorComponent {
  /** Array reativo contendo os gatilhos esperados do padrão-ouro */
  @Input({ required: true }) expectedTriggersArray!: FormArray;

  /** Catálogo dos 53 gatilhos IHI-GTT disponíveis para seleção */
  @Input() availableTriggers: GttTrigger[] = [];

  /** Guia das categorias de gravidade NCC MERP (A a I) */
  @Input() availableSeverities: HarmSeverity[] = [];

  /** Controla se o painel recolhível está expandido */
  @Input() isExpanded = false;

  /** Emite evento para alternar a expansão do painel */
  @Output() toggleExpand = new EventEmitter<void>();

  /** Emite evento para adicionar um novo gatilho esperado ao gabarito */
  @Output() addTrigger = new EventEmitter<void>();

  /** Emite o índice do gatilho esperado a ser removido */
  @Output() removeTrigger = new EventEmitter<number>();

  /**
   * Cast tipado auxiliar para uso em diretiva [formGroup].
   */
  getGroup(control: any): FormGroup {
    return control as FormGroup;
  }
}
