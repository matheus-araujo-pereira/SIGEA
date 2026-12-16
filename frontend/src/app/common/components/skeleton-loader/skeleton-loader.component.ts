import { Component, computed, input } from '@angular/core';

/**
 * Variantes visuais suportadas pelo componente de carregamento esqueletal clínico.
 */
export type SkeletonVariant = 'table' | 'dashboard' | 'detail' | 'cards' | 'section';

/**
 * Componente standalone reutilizável para placeholders de carregamento (Skeleton Loaders)
 * com estilização exclusiva em TailwindCSS e suporte nativo a acessibilidade e `prefers-reduced-motion`.
 */
@Component({
  selector: 'app-skeleton-loader',
  standalone: true,
  imports: [],
  templateUrl: './skeleton-loader.component.html',
})
export class SkeletonLoaderComponent {
  /** Variante estrutural proporcional ao layout real da tela. */
  readonly variant = input<SkeletonVariant>('table');

  /** Quantidade de linhas ou itens repetidos nas variantes de tabela e cartões. */
  readonly rows = input<number>(5);

  /** Quantidade de colunas exibidas na variante tabular. */
  readonly columns = input<number>(4);

  /** Texto descritivo anunciado para leitores de tela durante o carregamento. */
  readonly ariaLabel = input<string>('Carregando conteúdo...');

  /** Índices computados para renderização das linhas ou cartões de placeholder. */
  readonly rowIndexes = computed<number[]>(() =>
    Array.from({ length: Math.max(1, this.rows()) }, (_, idx) => idx)
  );

  /** Índices computados para renderização das colunas na variante de tabela. */
  readonly columnIndexes = computed<number[]>(() =>
    Array.from({ length: Math.max(1, this.columns()) }, (_, idx) => idx)
  );
}
