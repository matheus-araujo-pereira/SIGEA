# SIGEA — Registro Vivo de Evidências de Evolução de Engenharia (Marco M6 — 12 Meses)

**Instituição**: Universidade Federal de Sergipe (UFS) — DCOMP / Departamento de Enfermagem  
**Autor Líder**: Matheus Araujo Pereira | Matrícula: `202100114080`  
**Orientadores**: Prof. Dr. Gilton José Ferreira da Silva (DCOMP) · Profª. Drª. Ana Waleska de Menezes Seixas Souza (DEN)  
**Aprovação Ética**: CEP/UFS — CAAE nº `91836925.8.0000.5546`  
**Finalidade**: Inventário auditável e quantitativo das evoluções arquiteturais, clínicas, de desempenho e de garantia da qualidade implementadas **após a entrega do Relatório Parcial (Marco M2 — 6 meses)**, servindo de base direta para o **Relatório Final (Marco M6 — 12 meses)** e a Monografia/TCC.

> [!NOTE]
> O diretório [`docs/relatorios/relatorio-parcial/`](relatorio-parcial/) permanece estritamente congelado como marco histórico M2 entregue. Todas as medições e artefatos subsequentes são consolidados neste registro vivo.

---

## 1. Resumo Executivo de Ganhos Quantitativos (Antes vs. Depois do Marco M2)

| Dimensão / Indicador | Linha de Base (Marco M2) | Estado Atual (Pré-M6 / `release/v1-wave3`) | Variação / Ganho |
| :--- | :---: | :---: | :---: |
| **Cold Start Backend (Render Free — 512 MB)** | `~183,6 s` | `~81,8 s` | **-55,4%** (`-101,8 s`) |
| **Folha de Estilos (`styles.css` — produção)** | `120,48 kB` | `52,69 kB` | **-56,3%** (`-67,79 kB`) |
| **Remoção de `@angular/animations` + Material/CDK** | Presente no bundle inicial | Removido (`100%` TailwindCSS puro) | **-67,20 kB** no bundle inicial |
| **Carregamento de Dashboards (Epidemiológico e SUS)** | Síncrono no bundle da rota | `@defer (on viewport)` + Skeleton Loaders | Renderização progressiva sob demanda |
| **Migrações Flyway (Fonte Única PostgreSQL 16)** | `V1`–`V5` | `V1`–`V7` (`@Version` + Gabarito `expected_triggers`) | +2 migrations determinísticas |
| **Testes Unitários Backend (JUnit 5 + JaCoCo)** | `342` testes (`100%` LINE/BRANCH) | `387` testes (`100%` LINE/BRANCH, `0` Javadoc warnings) | **+45 testes** (`+13,2%`) |
| **Testes de Integração Reais (PostgreSQL 16 / Testcontainers)** | `0` (inexistente no M2) | `11` testes reais (Flyway, JSONB, 409, PDF/CSV) | **Nova camada na pirâmide** |
| **Testes Unitários Frontend (Jest)** | `51` suítes / `472` testes (`100%`) | `85` suítes / `621` testes (`100%` Stmt/Branch/Fn/Line) | **+34 suítes / +149 testes** (`+31,6%`) |
| **Testes E2E (Playwright — Desktop + Mobile)** | `0` (inexistente no M2) | `8` cenários (4 jornadas × `1280×720` e `375×812`) | **Nova camada na pirâmide** |
| **Teste de Carga (Grafana k6)** | `0` (inexistente no M2) | Roteiro `classroom-load.js` (30 discentes + 1 docente) | **Nova camada na pirâmide** |

---

## 2. Evoluções de Infraestrutura, Desempenho e Observabilidade

### 2.1 Otimização de Cold Start no Render Free (`183,6 s → 81,8 s`)
- **Causa raiz no M2**: Imagem Docker monolítica executando fat-JAR diretamente sem extração de camadas Spring Boot e sem tuning da JVM para ambiente de CPU restrita (0,1 vCPU / 512 MB RAM).
- **Intervenção**: Refatoração de [`backend/Dockerfile`](../../backend/Dockerfile) para build multi-stage com `layertools` (extração de `dependencies`, `spring-boot-loader`, `snapshot-dependencies` e `application`) combinado a flags JVM (`-XX:+UseSerialGC`, `-Xss512k`, `-XX:MaxRAMPercentage=75.0`, `-XX:TieredStopAtLevel=1`).
- **Resultado medido em homologação (Render Free)**: queda do tempo de partida a frio de **`183,6 s`** para **`81,8 s`** (**-55,4%**), reduzindo substancialmente a latência percebida no aquecimento da instância.

### 2.2 Cache, Observabilidade e Proteção Operacional no Backend
- **Cache em Memória (Caffeine)**: Ativado nos catálogos clínicos GTT (módulos, gatilhos e gravidades NCC MERP) com invalidação em operações administrativas e na resolução de identidade do filtro JWT (autenticação em passagem única, eliminando consultas repetitivas ao banco por requisição).
- **Correlation ID (`X-Request-Id`)**: Filtro dedicado injetando identificador único no MDC para rastreabilidade ponta a ponta em logs estruturados e respostas HTTP.
- **Rate Limiting (`HTTP 429 Too Many Requests`)**: Proteção contra abuso em endpoints sensíveis (como `/api/auth/login`).
- **Parametrização de Domínios (`ALLOWED_EMAIL_DOMAINS`)**: Validação institucional extensível por variável de ambiente (padrão `@academico.ufs.br`).
- **Health Check Operacional**: Exposição de `/actuator/health` (incorporado à coleção Bruno em [`docs/api/bruno/01_Public/Actuator health.bru`](../api/bruno/01_Public/Actuator%20health.bru)).

---

## 3. Evoluções Arquiteturais e Clínicas (IHI-GTT)

### 3.1 Controle de Concorrência Otimista no Auto-Save (`Flyway V6`)
- Adicionada coluna `version` (`@Version`) em `activity_submissions`.
- Conflitos de edição simultânea (ex.: discente com duas abas abertas) retornam `HTTP 409 Conflict`, pausam automaticamente o auto-save no frontend e exibem o banner **"Recarregar rascunho atualizado"**, impedindo sobrescrita silenciosa de evidências clínicas.

### 3.2 Gabarito Clínico Padrão-Ouro e Concordância Diagnóstica (`Flyway V7`)
- Adicionada coluna `expected_triggers` (`JSONB`) em `activities` e `clinical_case_templates`.
- Criado o componente `DiagnosticConcordanceCalculator` calculando **Verdadeiros Positivos (VP)**, **Falsos Positivos (FP)**, **Falsos Negativos (FN)**, **Precisão (%)**, **Sensibilidade (%)**, **F1-Score (%)** e **Concordância de Gravidade NCC MERP (%)**.
- Integração completa em 3 frentes:
  1. **Correção Docente (UI)**: card `"Análise de Concordância com o Padrão-Ouro"` para apoio ao consenso clínico (Fase 2 do IHI-GTT).
  2. **CSV de Pesquisa da Turma (`ReportCsvExporter`)**: acréscimo de 8 colunas ao final preservando BOM UTF-8, separador vírgula e retrocompatibilidade limpa com R/SPSS/Excel (`"Não"` + campos vazios quando sem gabarito).
  3. **Boletim Epidemiológico PDF (`ClassBulletinPdfBuilder`)**: inclusão condicional da **Seção 6 — Concordância Diagnóstica frente ao Padrão-Ouro (IHI-GTT)** reutilizando submissões finais já carregadas (zero queries extras) e omissão integral quando a turma não possui gabarito.

### 3.3 Padronização MapStruct e Refatoração SRP
- Padronização de mapeadores **MapStruct** em todo o módulo `academic/`.
- Fatiamento por Responsabilidade Única (SRP) de `ReportExportService` (`SubmissionPdfBuilder`, `ClassBulletinPdfBuilder`, `ReportCsvExporter`, `PdfLayoutHelper`) e `SusEvaluationService` (`SusScoreCalculator`, `SusCsvExporter`).

---

## 4. Evoluções de Frontend, Ergonomia e Performance

| Melhoria | Evidência Técnica |
| :--- | :--- |
| **100% TailwindCSS Puro** | Remoção completa de `@angular/material`, `@angular/cdk` e `@angular/animations`: redução de `styles.css` de **`120,48 kB` → `52,69 kB` (`-56,3%`)** e eliminação de **`67,20 kB`** no bundle inicial. |
| **Responsividade Clínica** | Ergonomia Desktop-first (`1280×720` até Ultrawide 21:9) com sidebar retrátil persistente + *drawer off-canvas* acessível abaixo de `1024px` (fechamento por botão, backdrop, tecla `Escape` e troca de rota). |
| **Carregamento Progressivo** | Adoção de **Skeleton Loaders** acessíveis e blocos **`@defer (on viewport)`** nos cards dos dashboards epidemiológico e SUS. |

---

## 5. Defeitos Reais Capturados e Corrigidos por Auditoria e Testes Automatizados

| Defeito Capturado | Camada de Detecção | Correção Aplicada |
| :--- | :--- | :--- |
| **Vazamento de gabarito em templates para `STUDENT`** | Auditoria de segurança RBAC | Ocultação estrita de `primaryTriggerCode`, `expectedSeverity` e `expectedTriggers` nas respostas de templates para o perfil discente. |
| **Mismatch de input no diálogo de envio (`confirmButtonText` vs `confirmText`)** | Auditoria de template + Playwright E2E + Jest | Correção em `activity-resolution.component.html` para `confirmText="Sim, Submeter"` e `cancelText="Revisar Prontuário"`, com cobertura unitária e E2E. |
| **Exclusão defensiva de rascunhos (`isDraft = true`) em estatísticas e exportações** | Integração PostgreSQL 16 (`DashboardAndReportsIT`) | Validação ponta a ponta no banco real garantindo que rascunhos não distorçam taxas IHI-GTT, CSV de pesquisa nem Boletim PDF. |
| **Sobrescrita silenciosa em auto-save paralelo** | Integração PostgreSQL 16 (`SubmissionConcurrencyIT`) + Playwright E2E | Bloqueio otimista `@Version` (`HTTP 409`) validado em concorrência paralela e sequencial no PostgreSQL 16 e fluxo de recuperação na UI. |

---

## 6. Pirâmide Completa de Testes e Documentação de API

1. **Unitários (100% de Cobertura)**:
   - Backend: `387` testes JUnit 5/Mockito/MockMvc com **100% JaCoCo (LINE e BRANCH)** e **0 warnings no Javadoc**.
   - Frontend: `85` suítes / `621` testes Jest com **100% Statements, Branches, Functions e Lines**, além de `ng build` e Compodoc.
2. **Integração Real (`-Pintegration-tests`)**:
   - `11` testes contra **PostgreSQL 16 via Testcontainers (Docker)** cobrindo migrations Flyway `V1`–`V7`, persistência `JSONB`, concorrência otimista (`HTTP 409`), dashboard e exportações PDF/CSV com e sem gabarito.
3. **End-to-End (`frontend/e2e/`)**:
   - `8` testes Playwright (Chromium headless) cobrindo 4 jornadas críticas em **Desktop (`1280×720`)** e **Mobile (`375×812`)**, integrados ao CI no job `frontend-e2e` em [`.github/workflows/quality-gate.yml`](../../.github/workflows/quality-gate.yml).
4. **Carga (`infra/load-tests/`)**:
   - Script Grafana k6 ([`classroom-load.js`](../../infra/load-tests/classroom-load.js)) simulando **30 discentes simultâneos + 1 docente**, com thresholds de `p(95)`, `p(99)` e taxa de erro `< 1%`, e guia de extração de métricas em [`infra/load-tests/README.md`](../../infra/load-tests/README.md).
5. **Coleção de API REST**:
   - Coleção Bruno sincronizada em [`docs/api/bruno/`](../api/bruno/) incluindo `version` (`V6`), `expectedTriggers` (`V7`) e `/actuator/health`.

---

## 7. Referências Cruzadas

- [Arquitetura Sistêmica](../guias/arquitetura.md)
- [Guia de Desenvolvimento Local](../guias/desenvolvimento.md)
- [Guia de Homologação em Nuvem](../guias/homologacao.md)
- [Relatório Parcial — Marco M2 (Congelado)](relatorio-parcial/)
- [Testes de Carga k6](../../infra/load-tests/README.md)
