import { Component, Input } from '@angular/core';
import { CommonModule } from '@angular/common';
import { DiagnosticConcordanceDTO } from '../../../models/activity.model';

/**
 * Card analítico docente exibindo os indicadores de concordância diagnóstica (Precisão,
 * Sensibilidade, F1-Score e acerto de gravidade NCC MERP) em relação ao Padrão-Ouro IHI-GTT.
 */
@Component({
  selector: 'app-grading-concordance-card',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './grading-concordance-card.component.html'
})
export class GradingConcordanceCardComponent {
  /** Dados calculados de concordância diagnóstica da submissão */
  @Input({ required: true }) concordance!: DiagnosticConcordanceDTO;
}
