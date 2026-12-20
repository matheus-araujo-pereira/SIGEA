# Regra 03: Ergonomia Visual Clínica e Resoluções de Tela

## 1. Princípio Fundamental: Desktop-First Clínico com Suporte Responsivo Adaptativo
O SIGEA adota abordagem **Desktop-first clínico com suporte responsivo adaptativo para notebooks (escala 125%/150%), tablets e mobile (drawer off-canvas abaixo de 1024px)**. O sistema prioriza alta densidade informacional para workstations de enfermagem e postos de auditoria médica, assegurando adaptação fluida e sem quebras em telas compactas ou escalas de DPI elevadas.

---

## 2. Resoluções de Tela e Breakpoints Homologados
O layout do frontend deve ser verificado e apresentar usabilidade fluida nos seguintes cenários:
1. **WUXGA (1920 × 1200)**: Proporção 16:10. Espaço vertical ideal para leitura de prontuários clínicos e listas de checagem simultâneas.
2. **HD+ (1600 × 900)**: Proporção 16:9. Resolução intermediária comum em estações corporativas hospitalares.
3. **HD (1280 × 720)**: Proporção 16:9. Resolução desktop de entrada, com barra lateral fixa/colapsável (`≥ 1024px`) sem sobreposição de componentes.
4. **Ultrawide (2560 × 1080 e 3440 × 1440)**: Proporção 21:9. Visão panorâmica com painéis clínicos lado a lado.
5. **Notebooks com Escala de Exibição (125% / 150%)**: Preservação de legibilidade, truncamento seguro (`min-w-0`, `truncate`) e tabelas com rolagem horizontal contida sem corte de ações.
6. **Tablets e Mobile (`< 1024px`, validado em `375px`)**: Barra de navegação lateral convertida em **drawer off-canvas** acessível com backdrop, **paridade funcional completa** com Desktop (tabelas convertidas em cards empilhados preservando 100% das ações, sem overflow horizontal), empilhamento vertical limpo de formulários/painéis e áreas de toque ergonômicas.

---

## 3. Paleta Cromática e Semiótica Hospitalar
- **Azul Primário Clínico**: `#1E3A8A` (Dark Blue 900) e `#2563EB` (Blue 600).
  - Usado em: Cabeçalho superior, botões de ação primária, abas ativas e gráficos institucionais.
- **Verde Hospitalar Suave**: `#059669` (Emerald 600) e `#10B981` (Emerald 500).
  - Usado em: Badges de status "Concluído", categorias sem dano (A-D), mensagens de sucesso e toasts afirmativos.
- **Cinzas Neutros de Baixo Cansaço**:
  - Background principal: `#F8FAFC` (Slate 50) ou `#F1F5F9` (Slate 100).
  - Superfícies de cartões e tabelas: `#FFFFFF` com bordas sutis em `#E2E8F0` (Slate 200).
  - Texto principal: `#0F172A` (Slate 900) para máxima legibilidade (WCAG AAA).
  - Texto secundário/metadados: `#64748B` (Slate 500).
- **Âmbar de Alerta**: `#D97706` (Amber 600) e `#F59E0B` (Amber 500).
  - Usado em: Gatilho identificado pendente de consenso, avisos de tempo limite e status intermediários.
- **Carmim Cirúrgico de Alto Risco**: `#DC2626` (Red 600) e `#EF4444` (Red 500).
  - Usado em: Dano confirmado (Categorias E a I), eventos sentinela, óbito e botões de exclusão/cancelamento definitivo.

---

## 4. Padrões de Componentes de Interface e Design System Único
1. **Design System Único (`.sigea-*` e Componentes Compartilhados)**:
   - Estilização baseada em classes utilitárias padronizadas `.sigea-*` (TailwindCSS 3.4 puro, zero CSS ad-hoc).
   - Uso obrigatório dos componentes compartilhados `PageHeaderComponent`, `FormActionsFooterComponent` e `EmptyStateComponent` para consistência visual em todas as telas.
   - Questionário SUS em tema claro clínico com os **5 rótulos Likert explícitos** (*Discordo totalmente* a *Concordo totalmente*).
2. **Páginas Dedicadas para Formulários (Restrição de Modais)**:
   - Todos os formulários de criação e edição devem operar em páginas dedicadas (`/new` e `/:id/edit`) com suporte completo a recarregamento (`F5`) via `GET /:id`.
   - Modais são permitidos **exclusivamente** para `ConfirmDialogComponent` (ações destrutivas ou conclusões irreversíveis) e leitura de comentários qualitativos do SUS.
3. **Tabelas de Dados (Desktop) e Cards Empilhados (Mobile 375px)**:
   - Exatamente **10 registros por página** (padrão universal homologado).
   - Ordenação natural alfanumérica para códigos de gatilhos GTT (`C1..C15`, `M1..M13`, etc.) e ordenação alfabética para módulos GTT.
   - Campo de busca textual com filtro por múltiplos campos e debounce de 300ms.
   - Linhas com efeito hover suave (`hover:bg-slate-50`) no Desktop e **paridade funcional completa** em cards empilhados no Mobile (`375px`) com todas as ações e **zero overflow horizontal**.
4. **Modais de Confirmação (`ConfirmDialogComponent`)**:
   - Toda ação destrutiva (excluir usuário, apagar prontuário simulado) ou de transição irreversível (concluir auditoria de consenso) requer `ConfirmDialogComponent` com:
     - Título claro em carmim ou âmbar.
     - Descrição explícita do impacto da ação.
     - Dois botões: "Cancelar" (neutro) e ação afirmativa (destrutiva/carmim ou confirmação/azul).
5. **Indicadores de Carregamento e Feedback**:
   - Spinner global sobreposto (`overlay spinner`) durante requisições assíncronas críticas para evitar cliques duplicados.
   - Skeletons em tabelas e cards durante o carregamento de dados.
   - Toast Notifications fixadas no canto superior direito para confirmação imediata de ações.
