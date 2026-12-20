# SIGEA — Sistema Inteligente de Gestão de Eventos Adversos

### Metodologia Global Trigger Tool (IHI-GTT) Aplicada ao Ensino de Segurança do Paciente (`UFS • DCOMP • DEN`)

<div align="center">

[![Java](https://img.shields.io/badge/Java-21_LTS-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.3.6-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![Angular](https://img.shields.io/badge/Angular-18+-DD0031?style=for-the-badge&logo=angular&logoColor=white)](https://angular.dev/)
[![TailwindCSS](https://img.shields.io/badge/TailwindCSS-3.4.x-38B2AC?style=for-the-badge&logo=tailwindcss&logoColor=white)](https://tailwindcss.com/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16_LTS-336791?style=for-the-badge&logo=postgresql&logoColor=white)](https://www.postgresql.org/)
[![Quality Gate](https://img.shields.io/badge/Quality_Gate-100%25_Coverage-10B981?style=for-the-badge)](https://github.com/matheus-araujo-pereira/SIGEA/actions)

[![GitHub Actions](https://img.shields.io/badge/CI%2FCD-GitHub_Actions-2088FF?style=flat-square&logo=githubactions&logoColor=white)](.github/workflows/quality-gate.yml)
[![Vercel](https://img.shields.io/badge/Frontend-Vercel-000000?style=flat-square&logo=vercel)](https://sigea.vercel.app)
[![Render](https://img.shields.io/badge/Backend-Render-46E3B7?style=flat-square&logo=render)](https://sigea-backend-vzq0.onrender.com/swagger-ui/index.html)
[![CEP/UFS](https://img.shields.io/badge/CEP%2FUFS-CAAE_91836925.8.0000.5546-1E3A8A?style=flat-square)](https://www.ufs.br/)

</div>

---

## 🎯 Visão Geral

O **SIGEA** (*Sistema Inteligente de Gestão de Eventos Adversos*) é uma plataforma educacional e de auditoria clínica que digitaliza a metodologia **Global Trigger Tool (IHI-GTT)** do *Institute for Healthcare Improvement* (2ª Edição) para o ensino prático de segurança do paciente na graduação em Enfermagem.

| Pilar Técnico & Clínico | Especificação Implementada |
| :--- | :--- |
| **Protocolo IHI-GTT** | **6 módulos** (`C`, `M`, `S`, `I`, `P`, `E`) e **53 gatilhos clínicos** (`C1–C15`, `M1–M13`, `S1–S11`, `I1–I4`, `P1–P8`, `E1–E2`) fiéis ao manual oficial do IHI. |
| **Gravidade NCC MERP** | Classificação padronizada **A–I** (A–D sem dano físico; **E–I com dano físico / Evento Adverso**). |
| **Fluxo Acadêmico & Prontuários** | Turmas UFS, atividades com prontuários **100% simulados em `JSONB`**, auto-save de rascunho (`is_draft`) com bloqueio otimista (`@Version` / HTTP `409`), revisão primária discente, **Gabarito Padrão-Ouro IHI-GTT (`expected_triggers`)** e correção docente com nota (`0–10`) e concordância diagnóstica. |
| **Ferramentas da Qualidade** | **Ishikawa (6M)**, **5W2H**, **Matriz GUT**, **Ciclo PDCA**, **SWOT** e **Brainstorming** integrados à resolução, correção e PDF individual. |
| **Epidemiologia & Usabilidade** | Cálculo automático das 3 taxas IHI (EAs/1.000 pacientes-dia, EAs/100 admissões, % de admissões com dano), **concordância diagnóstica** (VP, FP, FN, Precisão, Sensibilidade, F1-Score e NCC MERP) no CSV de pesquisa e Boletim PDF, e avaliação **SUS** (Brooke, 1996; escore `0–100`, tema claro e 5 rótulos Likert explícitos). |
| **Governança, Segurança & Observabilidade** | Autenticação JWT stateless (passagem única + cache Caffeine) + BCrypt, RBAC (`ADMIN`, `PROFESSOR`, `STUDENT`), domínios parametrizados (`ALLOWED_EMAIL_DOMAINS`, padrão `@academico.ufs.br`), troca obrigatória de senha no 1º login, redefinição administrativa de senha com aviso no login (recuperação *self-service* via SMTP institucional / SSO UFS prevista como trabalho futuro de produção), **Correlation ID (`X-Request-Id`)**, **Rate Limiting (HTTP `429`)** e `/actuator/health`. |
| **Ergonomia Clínica & Design System** | **Desktop-first clínico** (1280×720 a Ultrawide 21:9, tabelas de 10 itens/página) com **paridade funcional completa em Mobile 375px** (cards empilhados com todas as ações, zero overflow horizontal e *drawer off-canvas* `< 1024px`), design system único (`.sigea-*`, `PageHeaderComponent`, `FormActionsFooterComponent`, `EmptyStateComponent`), formulários em páginas dedicadas (`/new` e `/:id/edit` com suporte a F5 via `GET /:id`; modais restritos a `ConfirmDialogComponent` e leitura de comentários SUS), ordenação natural alfanumérica de gatilhos GTT e alfabética de módulos, **Skeleton Loaders** e **`@defer (on viewport)`**. |

---

## 🏛️ Contexto Institucional

| Campo | Informação |
| :--- | :--- |
| **Instituição & Unidades** | Universidade Federal de Sergipe (**UFS**) — **DCOMP/CCET** e **Departamento de Enfermagem (DEN/CCBS)** |
| **Autor Líder** | Matheus Araujo Pereira — Matrícula `202100114080` |
| **Orientadores** | Prof. Dr. Gilton José Ferreira da Silva (DCOMP) · Profª. Drª. Ana Waleska de Menezes Seixas Souza (DEN) |
| **Conformidade Ética** | **CEP/UFS — CAAE nº 91836925.8.0000.5546** e anuência **GEP/HU-UFS/EBSERH** (dados **100% fictícios**) |

---

## 📚 Portal de Documentação

Toda a documentação técnica, guias operacionais e artefatos acadêmicos estão organizados em [`docs/`](docs/):

| Guia / Artefato | Caminho | Conteúdo Principal |
| :--- | :--- | :--- |
| **Arquitetura Sistêmica** | [`docs/guias/arquitetura.md`](docs/guias/arquitetura.md) | Topologia, camadas Spring Boot/Angular, modelo ER de 10 tabelas, regras RBAC e ergonomia clínica |
| **Desenvolvimento Local** | [`docs/guias/desenvolvimento.md`](docs/guias/desenvolvimento.md) | Setup com Podman/Docker, variáveis de ambiente, Flyway (`V1–V7`), credenciais iniciais e pirâmide de testes |
| **Homologação & Deploy** | [`docs/guias/homologacao.md`](docs/guias/homologacao.md) | Deploy em nuvem (Vercel + Render com camadas extraídas + PostgreSQL Serverless) e roteiro clínico por perfil |
| **Registro de Evolução (M6)** | [`docs/relatorios/registro-evolucao-m6.md`](docs/relatorios/registro-evolucao-m6.md) | Evidências quantitativas pós-M2 (cold start, bundle, bugs capturados e pirâmide de testes) para o Relatório Final |
| **Testes de Carga (k6)** | [`infra/load-tests/README.md`](infra/load-tests/README.md) | Simulação de aula prática (30 discentes + docente) com Grafana k6 e extração de métricas |
| **Coleção de API (Bruno)** | [`docs/api/bruno/`](docs/api/bruno/) | Requisições REST completas para ambientes Local e Homologação |
| **Manual Oficial IHI-GTT** | [`docs/referencias/metodologia_global_trigger_tool.pdf`](docs/referencias/metodologia_global_trigger_tool.pdf) | Referência normativa IHI Global Trigger Tool (2ª Edição) |
| **Tema do TCC** | [`docs/referencias/tema_trabalho_conclusao_de_curso.pdf`](docs/referencias/tema_trabalho_conclusao_de_curso.pdf) | Proposta institucional original do tema interdisciplinar |
| **Relatório Parcial (6 Meses)** | [`docs/relatorios/relatorio-parcial/`](docs/relatorios/relatorio-parcial/) | Relatório Técnico Parcial (Marco M2) em Markdown e LaTeX/PDF (`dcomp-abntex2`) |
| **Projeto Departamental** | [`projeto_departamental/`](projeto_departamental/) | Monografia aprovada institucionalmente em LaTeX ([PDF compilado](projeto_departamental/projeto_departamental.pdf)) |

---

## 🛠️ Stack Tecnológica

| Camada | Tecnologias Homologadas |
| :--- | :--- |
| **Backend (`backend/`)** | Java 21 LTS, Spring Boot 3.3.6, Spring Security 6 (JWT stateless + BCrypt), **Caffeine Cache**, Spring Data JPA / Hibernate 6 (`@Version`), Bean Validation (RFC 7807 `ProblemDetail`), **MapStruct** em todo `academic/`, arquitetura SRP em relatórios/SUS, OpenPDF, Spring Boot Actuator, SpringDoc OpenAPI 3 |
| **Banco & Migrações** | PostgreSQL 16 LTS (`UUID`, `JSONB`, índices `GIN jsonb_path_ops`, triggers PL/pgSQL), **Flyway (`V1` a `V7`)** como fonte única de verdade |
| **Frontend (`frontend/`)** | Angular 18+ (Standalone Components, Signals, Reactive Forms, `@defer (on viewport)`, Skeleton Loaders), **100% TailwindCSS 3.4 puro + HTML5/SVG acessível** (design system único `.sigea-*`, `PageHeaderComponent`, `FormActionsFooterComponent`, `EmptyStateComponent`, sem Angular Material/CDK/Animations, `-56,3%` em `styles.css`), Compodoc |
| **Pirâmide de Testes & CI/CD** | Unitários **100%** (JUnit 5 + **JaCoCo 100%** · Jest **100%**), **12 Testes de Integração PostgreSQL 16 via Testcontainers**, **10 testes Playwright E2E em 5 specs** (Desktop `1280×720` + Mobile `375×812`), Carga **k6** ([`infra/load-tests/`](infra/load-tests/)), GitHub Actions ([`quality-gate.yml`](.github/workflows/quality-gate.yml)) |
| **Infraestrutura (`infra/`)** | Podman / Docker Compose local, Render Web Service (**Docker multi-stage com camadas extraídas**, cold start `~183,6s → ~81,8s`), Vercel SPA (reverse proxy `/api/*` anti-CORS), PostgreSQL 16 Serverless (Supabase / Neon) |

---

## 🚀 Quick Start (Execução Local)

Pré-requisitos: **Java 21 LTS** (`.sdkmanrc` incluso), **Node.js 20+ / npm 10+** e **Podman** (ou Docker) com Compose V2. O passo a passo detalhado está em [`docs/guias/desenvolvimento.md`](docs/guias/desenvolvimento.md).

```bash
# 1. Variáveis de ambiente e banco PostgreSQL 16 (sobe vazio; o Flyway aplica V1..V7 no start da API)
cp -n infra/docker/.env.example infra/docker/.env
podman compose -f infra/docker/docker-compose.yml up -d

# 2. Backend Spring Boot (http://localhost:8080 | Swagger: http://localhost:8080/swagger-ui/index.html)
cd backend && ./mvnw spring-boot:run

# 3. Em outro terminal — Frontend Angular com proxy /api/* (http://localhost:4200)
cd frontend && npm ci && npm start
```

**Credenciais administrativas iniciais (troca de senha obrigatória no 1º acesso):**
- `matheusaraujopereira@academico.ufs.br` / `SigeaUFS@2026` (`ADMIN`)
- `anawaleska@academico.ufs.br` / `SigeaUFS@2026` (`ADMIN`)

---

## 🌐 Ambiente de Homologação em Nuvem

| Serviço | Endereço / Artefato | Observação |
| :--- | :--- | :--- |
| **Frontend SPA (Vercel)** | [https://sigea.vercel.app](https://sigea.vercel.app) | Proxy reverso `/api/*` configurado em [`frontend/vercel.json`](frontend/vercel.json) |
| **Backend API (Render)** | [https://sigea-backend-vzq0.onrender.com](https://sigea-backend-vzq0.onrender.com) | IaC em [`infra/deploy/render.yaml`](infra/deploy/render.yaml) (cold start reduzido de ~183,6s para ~81,8s no plano Free) |
| **Swagger UI (Produção)** | [https://sigea-backend-vzq0.onrender.com/swagger-ui/index.html](https://sigea-backend-vzq0.onrender.com/swagger-ui/index.html) | Especificação interativa OpenAPI 3 |

---

## ✅ Quality Gate (100% de Cobertura)

Nenhum código é integrado sem **100% de cobertura automatizada** (**100% JaCoCo** no backend, **100% Jest** no frontend, **12 ITs PostgreSQL 16** via Testcontainers e **10 testes Playwright E2E em 5 specs** cobrindo Desktop e Mobile), zero falhas e zero testes ignorados:

```bash
# Backend: testes unitários + JaCoCo 100%, Javadoc (0 warnings) e integração PostgreSQL 16 (Testcontainers)
cd backend && ./mvnw clean verify && ./mvnw javadoc:javadoc && ./mvnw verify -Pintegration-tests -B

# Frontend: suíte Jest 100%, build de produção Angular, Compodoc e E2E Playwright (Desktop + Mobile)
cd frontend && npm test -- --coverage && npm run build && npm run docs:build && npm run test:e2e

# Projeto Departamental (LaTeX abnTeX2 DCOMP/UFS — somente leitura)
cd projeto_departamental && make clean && make
```

---

## 📁 Estrutura do Repositório

```text
SIGEA/
├── backend/                          # API RESTful Spring Boot 3.3.6 (Java 21 LTS)
│   ├── Dockerfile                    # Multi-stage build com camadas extraídas + flags JVM (Render)
│   └── src/main/resources/db/migration/ # Migrations Flyway V1–V7 (fonte única do banco)
├── frontend/                         # SPA Angular 18+ (Signals + TailwindCSS puro)
│   ├── e2e/                          # Suíte E2E Playwright (Desktop 1280×720 + Mobile 375×812)
│   ├── proxy.conf.json               # Proxy local /api/* -> localhost:8080
│   └── vercel.json                   # Reverse proxy de produção + fallback SPA
├── infra/                            # Infraestrutura local, carga e nuvem
│   ├── docker/                       # docker-compose.yml (PostgreSQL 16) e .env.example
│   ├── deploy/render.yaml            # Manifesto IaC do Render Web Service
│   └── load-tests/                   # Roteiro de carga k6 (30 discentes + docente) e README
├── docs/                             # Documentação técnica e acadêmica
│   ├── guias/                        # arquitetura.md, desenvolvimento.md, homologacao.md
│   ├── api/bruno/                    # Coleção Bruno API Client (Local + Homologação)
│   ├── referencias/                  # PDFs normativos (IHI-GTT e Tema TCC)
│   └── relatorios/                   # Relatório Parcial M2 e registro-evolucao-m6.md
├── projeto_departamental/            # Projeto Departamental aprovado (LaTeX abnTeX2)
├── .agents/                          # Regras, skills, agentes e plugin do Antigravity IDE
├── .github/workflows/quality-gate.yml # Pipeline CI/CD (JaCoCo 100% + Jest 100% + Compodoc)
└── GEMINI.md                         # Norma regulatória executiva do workspace
```

---

## 🔒 Ética, Sigilo e Direitos Autorais

Projeto aprovado pelo **CEP/UFS (CAAE nº 91836925.8.0000.5546)** e **GEP/EBSERH (HU-UFS)**. Todos os prontuários, pacientes, prescrições e evoluções clínicas no SIGEA são **estritamente simulados e fictícios**, sendo vedada a inserção de dados reais identificáveis (LGPD — Lei nº 13.709/2018).

**© 2026 Matheus Araujo Pereira — Universidade Federal de Sergipe (`UFS • DCOMP • DEN`).** Uso acadêmico e científico.
