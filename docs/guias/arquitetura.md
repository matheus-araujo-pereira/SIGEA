# SIGEA — Arquitetura Sistêmica e Design Clínico

**Instituição**: Universidade Federal de Sergipe (UFS) — DCOMP / Departamento de Enfermagem  
**Autor Líder**: Matheus Araujo Pereira  
**Orientadores**: Profª. Drª. Ana Waleska de Menezes Seixas Souza, Prof. Dr. Gilton José Ferreira da Silva  
**Aprovação Ética**: Comitê de Ética em Pesquisa (CEP/UFS) — Parecer CAAE nº 91836925.8.0000.5546  
**SGBD Homologado**: PostgreSQL 16 LTS | **Linguagens**: Java 21 LTS & TypeScript  

---

## 1. Visão Geral e Propósito do Sistema

O **SIGEA** (*Sistema Inteligente de Gestão de Eventos Adversos*) é uma plataforma hospitalar e educacional projetada para informatizar e operacionalizar a metodologia **Global Trigger Tool (GTT)** do *Institute for Healthcare Improvement (IHI)*. O sistema possibilita:

1. **Detecção Ativa de Gatilhos Clínicos**: Varredura estruturada de prontuários em busca dos 53 gatilhos padronizados do IHI.
2. **Auditoria Clínica em Duas Etapas**: Revisão primária individual (estudantes/enfermeiros auditores) seguida de revisão de consenso (docente/médico sênior).
3. **Mensuração Epidemiológica de Danos**: Cálculo automático de taxas de eventos adversos (EAs por 1.000 pacientes-dia, EAs por 100 admissões e percentual de pacientes com dano).
4. **Análise Causal com Ferramentas da Qualidade**: Aplicação integrada de Diagrama de Ishikawa (6M), 5W2H, Matriz GUT e Ciclo PDCA.
5. **Avaliação Psicométrica de Usabilidade**: Coleta da Escala de Usabilidade do Sistema (SUS - Brooke, 1996).

---

## 2. Topologia Monorepo e Stack Tecnológica

O ecossistema está organizado em um monorepo modular e desacoplado:

```
SIGEA/
├── backend/               # API RESTful Spring Boot 3.3.6 (Java 21 LTS + Flyway V1–V7)
├── frontend/              # SPA Angular 18+ (Signals, TailwindCSS puro, Playwright E2E)
├── infra/                 # Compose local (PostgreSQL 16), IaC Render e testes de carga k6
├── docs/                  # Guias técnicos, coleção Bruno, relatórios e referências oficiais
│   ├── guias/             # Arquitetura, desenvolvimento local e homologação em nuvem
│   ├── api/bruno/         # Coleção Bruno API Client (Local + Homologação)
│   ├── referencias/       # PDFs normativos (IHI-GTT 2ª Ed. e Tema TCC)
│   └── relatorios/        # Relatório Parcial (Marco M2) e registro-evolucao-m6.md
└── projeto_departamental/ # Projeto Departamental aprovado em LaTeX (abnTeX2 DCOMP/UFS)
```

### 2.1 Backend (API RESTful)
- **Runtime**: Java 21 LTS containerizado com **Docker multi-stage e camadas extraídas** (`dependencies`, `spring-boot-loader`, `snapshot-dependencies`, `application`) + flags JVM otimizadas (`-XX:+UseSerialGC`, `-XX:TieredStopAtLevel=1`), reduzindo o cold start no Render Free de `~183,6s` para `~81,8s`.
- **Framework**: Spring Boot 3.3.6 com Spring Boot Actuator (`/actuator/health`).
- **Segurança & Observabilidade**: Spring Security 6 com autenticação JWT stateless em passagem única (apoiada por **cache Caffeine**), criptografia BCrypt (custo 12), filtro de **Correlation ID (`X-Request-Id`)** em MDC/logs estruturados, **Rate Limiting** com resposta `HTTP 429` e validação parametrizável de domínios institucionais (`ALLOWED_EMAIL_DOMAINS`, padrão `@academico.ufs.br`).
- **Cache em Memória (Caffeine)**: Cache de baixa latência para catálogos GTT (módulos, gatilhos, gravidades) com invalidação automática em mutações administrativas e cache de resolução de identidade no filtro JWT.
- **Mapeamento & SRP**: **MapStruct** padronizado em todo o módulo `academic/` e fatiamento por Responsabilidade Única (SRP) nos serviços de relatórios (`ReportExportService` → `SubmissionPdfBuilder`, `ClassBulletinPdfBuilder`, `ReportCsvExporter`, `PdfLayoutHelper`) e usabilidade (`SusEvaluationService` → `SusScoreCalculator`, `SusCsvExporter`).
- **Concordância Diagnóstica (IHI-GTT)**: `DiagnosticConcordanceCalculator` confronta gatilhos submetidos contra o gabarito padrão-ouro (`expected_triggers`) produzindo VP, FP, FN, Precisão, Sensibilidade, F1-Score e Concordância de Gravidade NCC MERP — integrados na tela docente, no CSV de pesquisa da turma e na Seção 6 do Boletim Epidemiológico PDF.
- **Persistência & Concorrência**: Spring Data JPA e Hibernate 6 sobre PostgreSQL 16 LTS, com controle de concorrência otimista (`@Version`, `HTTP 409 Conflict`) no auto-save de rascunhos.
- **Migração e Versionamento**: Flyway Community Edition (`backend/src/main/resources/db/migration/V1..V7`).
- **Validação de Entrada**: Bean Validation (`jakarta.validation.*`) com tratamento RFC 7807 (`ProblemDetail`).
- **Documentação da API**: SpringDoc OpenAPI 3 / Swagger UI (`/swagger-ui.html`).
- **Testes e Qualidade**: Pirâmide completa com JUnit 5 + Mockito + MockMvc (**100% LINE e BRANCH via JaCoCo**), Javadoc com 0 warnings e **12 Testes de Integração reais contra PostgreSQL 16 via Testcontainers** (`-Pintegration-tests`).

### 2.2 Frontend (Single-Page Application)
- **Framework**: Angular 18+.
- **Arquitetura Reativa & Performance**: Standalone Components, novos blocos de controle de fluxo (`@if`, `@for`, `@switch`), Signals reativos, **Skeleton Loaders** acessíveis e carregamento sob demanda **`@defer (on viewport)`** nos cards dos dashboards epidemiológico e SUS.
- **Estilização e Design System Único**: **100% TailwindCSS 3.4 puro** + HTML5 semântico e SVG acessível (remoção integral de Angular Material, CDK e Animations, reduzindo `styles.css` em `-56,3%` e o bundle inicial em `-67,20 kB`), consolidado em utilitários `.sigea-*` e nos componentes compartilhados `PageHeaderComponent`, `FormActionsFooterComponent` e `EmptyStateComponent`.
- **Páginas Dedicadas & Restrição de Modais**: Todos os formulários de criação e edição operam em rotas dedicadas (`/new` e `/:id/edit`, com suporte integral a recarregamento F5 via `GET /:id`). Modais são restritos exclusivamente ao `ConfirmDialogComponent` (confirmações destrutivas/irreversíveis) e à leitura de comentários qualitativos no dashboard SUS.
- **Catálogos GTT & Usabilidade SUS**: Ordenação natural alfanumérica de gatilhos GTT (`C1..C15`, `M1..M13`, etc.) e ordenação alfabética de módulos; questionário SUS em tema claro clínico com os 5 rótulos Likert explícitos (*Discordo totalmente* a *Concordo totalmente*).
- **Gerenciamento de Estado**: Signals locais e Services com comportamento reativo puro.
- **Testes Automatizados**: **Jest** com **100%** de cobertura (Statements, Branches, Functions e Lines) + **10 testes Playwright E2E em 5 specs** (Chromium headless em Desktop `1280×720` e Mobile `375×812`).

### 2.3 Banco de Dados Relacional
- **SGBD**: PostgreSQL 16 LTS (compatível com execução local via Podman/Docker, Testcontainers e Supabase/Neon Serverless).
- **Extensões**: `uuid-ossp` para geração de identificadores universais únicos (UUID v4).
- **Indexação Otimizada**: Índices GIN (`jsonb_path_ops`) em colunas estruturadas (`activities.clinical_case_data`, `activity_submissions.identified_triggers`, `activity_submissions.quality_tools_data`, `clinical_case_templates.clinical_case_data`) para consultas de alta performance.
- **Integridade Temporal**: Triggers automáticos PL/pgSQL acionando `update_modified_column()` em eventos `BEFORE UPDATE`.
- **Resiliência Serverless (HikariCP)**: Pool configurado com `keepalive-time: 30s`, `connection-test-query: SELECT 1` e `max-lifetime: 10min` prevenindo desconexões em bancos serverless.
- **Fonte Única de Verdade (Flyway `V1–V7`)**: 10 tabelas relacionais versionadas exclusivamente em `backend/src/main/resources/db/migration/`: `V1`–`V5` (schema, seeds dos 6 módulos/53 gatilhos/9 gravidades/admins, templates clínicos, SUS, índices GIN e `is_draft`), **`V6`** (coluna `version` para controle otimista `@Version` em `activity_submissions`) e **`V7`** (coluna JSONB `expected_triggers` para gabarito padrão-ouro IHI-GTT em `activities` e `clinical_case_templates`).

---

## 3. Modelo de Domínio e Tabelas Canônicas

```mermaid
erDiagram
    users ||--o{ academic_classes : "leciona (PROFESSOR)"
    users ||--o{ class_students : "matriculado (STUDENT)"
    users ||--o{ activity_submissions : "submete (STUDENT)"
    users ||--o{ clinical_case_templates : "cria (DOCENTE/HU)"
    users ||--o{ sus_evaluations : "avalia (STUDENT)"
    academic_classes ||--o{ class_students : "possui"
    academic_classes ||--o{ activities : "contém"
    academic_classes ||--o{ sus_evaluations : "associada"
    activities ||--o{ activity_submissions : "recebe"
    gtt_modules ||--o{ gtt_triggers : "agrupa"
```

1. **`users`**: Controle de identidade, perfil de acesso (RBAC), e-mail institucional `@academico.ufs.br`, matrícula (discente) e flag de primeiro acesso obrigatório.
2. **`gtt_modules`**: Os 6 módulos de especialidade do IHI (Cuidados, Medicação, Cirúrgico, UTI, Perinatal, Urgência).
3. **`gtt_triggers`**: Os 53 gatilhos clínicos padronizados com códigos oficiais C1–C15, M1–M13, S1–S11, I1–I4, P1–P8 e E1–E2.
4. **`harm_severities`**: As 9 categorias de gravidade de dano do NCC MERP (A a I, sendo E a I consideradas dano real).
5. **`academic_classes`**: Turmas acadêmicas seguindo o padrão institucional (*Disciplina - Código - Período*).
6. **`class_students`**: Tabela associativa de alunos matriculados em turmas.
7. **`activities`**: Atividades avaliativas contendo prontuários simulados completos em `JSONB`.
8. **`activity_submissions`**: Submissões de auditoria dos alunos com gatilhos detectados, categoria de dano, ferramentas da qualidade preenchidas, nota (0 a 10) e feedback do professor.
9. **`clinical_case_templates`**: Catálogo de prontuários simulados curados pela equipe docente e do Hospital Universitário (HU/UFS).
10. **`sus_evaluations`**: Registros do questionário padronizado SUS (10 itens tipo Likert de 1 a 5, pontuação calculada de 0 a 100).

---

## 4. Segurança e Regras Institucionais Inegociáveis

1. **Restrição Estrita de Domínio de E-mail**:
   - Apenas o domínio `@academico.ufs.br` é aceito em cadastros e autenticações. Validação no frontend (Regex / formulários reativos) e backend (`@Pattern` / `UfsEmailValidator`).
2. **Perfis de Acesso (RBAC)**:
   - `ADMIN`: Gestão de usuários, módulos GTT, gatilhos, gravidades e turmas.
   - `PROFESSOR`: Criação de atividades, formulação de casos clínicos, correção com feedback e acompanhamento de dashboards.
   - `STUDENT`: Visualização de atividades, análise de prontuários simulados, preenchimento de ferramentas de qualidade e avaliação SUS.
3. **Campo Matrícula Discente**:
   - Visível e obrigatório **apenas** quando o perfil for `STUDENT`. Para `ADMIN` e `PROFESSOR`, o campo é oculto no formulário e persistido como `null` no banco.
4. **Ciclo de Primeiro Login e Recuperação de Senha**:
   - Todo usuário novo é cadastrado com senha provisória e `must_change_password = true`.
   - Ao autenticar, o sistema intercepta e bloqueia rotas, direcionando para `/first-login`. Após a definição de senha pessoal, `must_change_password` torna-se `false`.
   - Em homologação (v1.0), o reset de senha é administrativo (realizado pelo administrador ou docente responsável pela turma, gerando nova senha provisória com troca obrigatória no próximo acesso), com aviso informativo acessível diretamente na tela de login (`Esqueci minha senha?`). A recuperação *self-service* via SMTP institucional / SSO UFS está registrada como trabalho futuro de produção.
5. **Bioética e Simulação**:
   - Dados clínicos são **100% simulados e fictícios** (Parecer CEP/UFS CAAE nº 91836925.8.0000.5546). É estritamente vedado o uso de dados de pacientes reais.

---

## 5. Ergonomia Visual Hospitalar (Desktop-First Responsivo)

O SIGEA adota abordagem **Desktop-first clínico com suporte responsivo adaptativo para notebooks (escala 125%/150%), tablets e mobile (drawer off-canvas abaixo de 1024px)**, priorizando alta densidade informacional na auditoria de prontuários sem sacrificar acessibilidade em telas menores:

1. **Resoluções e Breakpoints**:
   - **Estações Clínicas Desktop**: WUXGA (`1920 × 1200`), HD+ (`1600 × 900`), HD (`1280 × 720`) e Ultrawide (`21:9`, `2560 × 1080` / `3440 × 1440`) com painéis clínicos lado a lado e sidebar fixa/colapsável (`≥ 1024px`).
   - **Notebooks com Escala de DPI (125% / 150%)**: Adaptação fluida de grids, tabelas com rolagem horizontal segura e preservação de hierarquia tipográfica sem cortes.
   - **Tablets e Mobile (`< 1024px`)**: Navegação lateral convertida em *drawer off-canvas* acessível com backdrop, **paridade funcional completa em Mobile `375px`** (listagens convertidas em cards empilhados com todas as ações do Desktop e zero overflow horizontal), empilhamento vertical limpo de painéis e alvos de toque adequados.
2. **Semiótica Cromática Hospitalar**:
   - **Azul Clínico Profundo** (`#1E3A8A`, `#2563EB`): Identidade institucional, navegação e comandos primários.
   - **Verde Esmeralda Cirúrgico** (`#059669`, `#10B981`): Sucesso, auditoria concluída, ausência de dano (Categorias A a D).
   - **Cinzas Neutros Hospitalares** (`#F8FAFC`, `#F1F5F9`, `#E2E8F0`, `#0F172A`): Superfícies de baixo cansaço visual e alto contraste WCAG AAA.
   - **Âmbar de Alerta Clínico** (`#D97706`, `#F59E0B`): Gatilhos positivos sob investigação, divergências de consenso.
   - **Carmim de Alto Risco** (`#DC2626`, `#EF4444`): Eventos adversos com dano grave ou óbito (Categorias E a I).
3. **Padrões de Interface**:
   - Design system único baseado nas classes `.sigea-*` e nos componentes compartilhados `PageHeaderComponent`, `FormActionsFooterComponent` e `EmptyStateComponent`.
   - Tabelas de dados em Desktop estritamente com **10 itens por página**, paginação explícita, debounce de busca de 300ms e equivalente em cards empilhados no Mobile (`375px`) com 100% das ações e zero overflow horizontal.
   - Formulários CRUD em páginas dedicadas (`/new` e `/:id/edit` com suporte a F5 via `GET /:id`); modais restritos exclusivamente a `ConfirmDialogComponent` (ações destrutivas ou conclusão irreversível) e visualização de comentários qualitativos do SUS.
   - Notificações não intrusivas via Toast Notification e indicador global de carregamento sobreposto.

---

## 6. Documentos Relacionados

- [Guia de Desenvolvimento Local](desenvolvimento.md)
- [Guia de Homologação em Nuvem e Testes Clínicos](homologacao.md)
- [Registro Vivo de Evidências (Marco M6)](../relatorios/registro-evolucao-m6.md)
- [Testes de Carga k6](../../infra/load-tests/README.md)
- [Coleção Bruno da API REST](../api/bruno/)
- [Manual Oficial IHI Global Trigger Tool (PDF)](../referencias/metodologia_global_trigger_tool.pdf)
