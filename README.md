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
| **Fluxo Acadêmico & Prontuários** | Turmas UFS, atividades com prontuários **100% simulados em `JSONB`**, auto-save de rascunho (`is_draft`), revisão primária discente e correção docente com nota (`0–10`). |
| **Ferramentas da Qualidade** | **Ishikawa (6M)**, **5W2H**, **Matriz GUT**, **Ciclo PDCA**, **SWOT** e **Brainstorming** integrados à resolução e correção. |
| ** Epidemiologia & Usabilidade** | Cálculo automático das 3 taxas IHI (EAs/1.000 pacientes-dia, EAs/100 admissões, % de admissões com dano), exportação PDF/CSV e avaliação **SUS** (Brooke, 1996; escore `0–100`). |
| **Governança & Segurança** | Autenticação JWT stateless (HMAC-SHA256) + BCrypt, RBAC (`ADMIN`, `PROFESSOR`, `STUDENT`), domínio exclusivo `@academico.ufs.br` e troca de senha obrigatória no 1º login. |
| **Ergonomia Clínica** | **Desktop-first clínico** (1280×720 a Ultrawide 21:9, tabelas de 10 itens/página) com suporte responsivo adaptativo para notebooks (escala 125%/150%), tablets e mobile (*drawer off-canvas* `< 1024px`). |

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
| **Desenvolvimento Local** | [`docs/guias/desenvolvimento.md`](docs/guias/desenvolvimento.md) | Setup com Podman/Docker, variáveis de ambiente, Flyway (`V1–V5`), credenciais iniciais e boas práticas |
| **Homologação & Deploy** | [`docs/guias/homologacao.md`](docs/guias/homologacao.md) | Deploy em nuvem (Vercel + Render + PostgreSQL Serverless) e roteiro clínico de testes por perfil |
| **Coleção de API (Bruno)** | [`docs/api/bruno/`](docs/api/bruno/) | Requisições REST completas para ambientes Local e Homologação |
| **Manual Oficial IHI-GTT** | [`docs/referencias/metodologia_global_trigger_tool.pdf`](docs/referencias/metodologia_global_trigger_tool.pdf) | Referência normativa IHI Global Trigger Tool (2ª Edição) |
| **Tema do TCC** | [`docs/referencias/tema_trabalho_conclusao_de_curso.pdf`](docs/referencias/tema_trabalho_conclusao_de_curso.pdf) | Proposta institucional original do tema interdisciplinar |
| **Relatório Parcial (6 Meses)** | [`docs/relatorios/relatorio-parcial/`](docs/relatorios/relatorio-parcial/) | Relatório Técnico Parcial (Marco M2) em Markdown e LaTeX/PDF (`dcomp-abntex2`) |
| **Projeto Departamental** | [`projeto_departamental/`](projeto_departamental/) | Monografia aprovada institucionalmente em LaTeX ([PDF compilado](projeto_departamental/projeto_departamental.pdf)) |

---

## 🛠️ Stack Tecnológica

| Camada | Tecnologias Homologadas |
| :--- | :--- |
| **Backend (`backend/`)** | Java 21 LTS, Spring Boot 3.3.6, Spring Security 6 (JWT stateless + BCrypt), Spring Data JPA / Hibernate 6, Bean Validation (RFC 7807 `ProblemDetail`), MapStruct, Lombok, OpenPDF, SpringDoc OpenAPI 3 |
| **Banco & Migrações** | PostgreSQL 16 LTS (`UUID`, `JSONB`, índices `GIN jsonb_path_ops`, triggers PL/pgSQL), **Flyway (`V1` a `V5`)** como fonte única de verdade |
| **Frontend (`frontend/`)** | Angular 18+ (Standalone Components, Signals, Reactive Forms, Guards/Interceptors), **TailwindCSS 3.4 puro + HTML5/SVG acessível**, Compodoc |
| **Qualidade & CI/CD** | JUnit 5 + Mockito + MockMvc + **JaCoCo (100%)**, Jest + `jest-preset-angular` (**100%**), GitHub Actions ([`quality-gate.yml`](.github/workflows/quality-gate.yml)) |
| **Infraestrutura (`infra/`)** | Podman / Docker Compose local, Render Web Service (Docker), Vercel SPA (reverse proxy `/api/*` anti-CORS), PostgreSQL 16 Serverless (Neon / Supabase) |

---

## 🚀 Quick Start (Execução Local)

Pré-requisitos: **Java 21 LTS** (`.sdkmanrc` incluso), **Node.js 20+ / npm 10+** e **Podman** (ou Docker) com Compose V2. O passo a passo detalhado está em [`docs/guias/desenvolvimento.md`](docs/guias/desenvolvimento.md).

```bash
# 1. Variáveis de ambiente e banco PostgreSQL 16 (sobe vazio; o Flyway aplica V1..V5 no start da API)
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
| **Backend API (Render)** | [https://sigea-backend-vzq0.onrender.com](https://sigea-backend-vzq0.onrender.com) | IaC em [`infra/deploy/render.yaml`](infra/deploy/render.yaml) (cold start ~30s no plano Free) |
| **Swagger UI (Produção)** | [https://sigea-backend-vzq0.onrender.com/swagger-ui/index.html](https://sigea-backend-vzq0.onrender.com/swagger-ui/index.html) | Especificação interativa OpenAPI 3 |

---

## ✅ Quality Gate (100% de Cobertura)

Nenhum código é integrado sem **100% de cobertura automatizada**, zero falhas e zero testes ignorados:

```bash
# Backend: compilação, testes JUnit 5 e verificação estrita JaCoCo 100%
cd backend && ./mvnw clean verify

# Frontend: suíte Jest 100%, build de produção Angular e geração Compodoc
cd frontend && npm test -- --coverage && npm run build && npm run docs:build

# Projeto Departamental (LaTeX abnTeX2 DCOMP/UFS — somente leitura)
cd projeto_departamental && make clean && make
```

---

## 📁 Estrutura do Repositório

```text
SIGEA/
├── backend/                          # API RESTful Spring Boot 3.3.6 (Java 21 LTS)
│   ├── Dockerfile                    # Build containerizado isolado do backend
│   └── src/main/resources/db/migration/ # Migrations Flyway V1–V5 (fonte única do banco)
├── frontend/                         # SPA Angular 18+ (Signals + TailwindCSS puro)
│   ├── proxy.conf.json               # Proxy local /api/* -> localhost:8080
│   └── vercel.json                   # Reverse proxy de produção + fallback SPA
├── infra/                            # Infraestrutura local e de nuvem
│   ├── docker/                       # docker-compose.yml (PostgreSQL 16) e .env.example
│   └── deploy/render.yaml            # Manifesto IaC do Render Web Service
├── docs/                             # Documentação técnica e acadêmica
│   ├── guias/                        # arquitetura.md, desenvolvimento.md, homologacao.md
│   ├── api/bruno/                    # Coleção Bruno API Client
│   ├── referencias/                  # PDFs normativos (IHI-GTT e Tema TCC)
│   └── relatorios/relatorio-parcial/ # Relatório Técnico Parcial (6 meses — MD + LaTeX/PDF)
├── projeto_departamental/            # Projeto Departamental aprovado (LaTeX abnTeX2)
├── .agents/                          # Regras, skills, agentes e plugin do Antigravity IDE
├── .github/workflows/quality-gate.yml # Pipeline CI/CD (JaCoCo 100% + Jest 100% + Compodoc)
├── Dockerfile                        # Multi-stage build raiz utilizado pelo Render
└── GEMINI.md                         # Norma regulatória executiva do workspace
```

---

## 🔒 Ética, Sigilo e Direitos Autorais

Projeto aprovado pelo **CEP/UFS (CAAE nº 91836925.8.0000.5546)** e **GEP/EBSERH (HU-UFS)**. Todos os prontuários, pacientes, prescrições e evoluções clínicas no SIGEA são **estritamente simulados e fictícios**, sendo vedada a inserção de dados reais identificáveis (LGPD — Lei nº 13.709/2018).

**© 2026 Matheus Araujo Pereira — Universidade Federal de Sergipe (`UFS • DCOMP • DEN`).** Uso acadêmico e científico.
