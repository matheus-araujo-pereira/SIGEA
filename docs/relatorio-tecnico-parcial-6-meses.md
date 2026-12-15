# SIGEA — Relatório Técnico Parcial (6 Meses)

> [!IMPORTANT]
> **Natureza do Documento**: Este documento constitui o **Relatório Técnico Parcial do 1º Semestre (Marco M2 — 6 Meses)** do Projeto Departamental SIGEA, destinado à prestação de contas semestral e ao **encaminhamento formal da etapa de validação**. **Não se trata do Relatório Técnico Final (Marco M6 — 12 Meses)**, que será emitido ao término do ciclo completo do projeto com a consolidação dos resultados experimentais em escala, análise estatística da curva de aprendizado/usabilidade (SUS) e produção científica/tecnológica (INPI e publicações).

---

## 1. Identificação Institucional do Projeto

| Campo | Descrição |
| :--- | :--- |
| **Título do Projeto** | **SIGEA — Sistema Inteligente de Gestão de Eventos Adversos** |
| **Modalidade / Documento** | Relatório Técnico Parcial (6 Meses — 1º Semestre) — Marco M2 |
| **Instituição** | Universidade Federal de Sergipe (**UFS**) — Campus São Cristóvão/SE |
| **Identidade Institucional** | **UFS • DCOMP • DEN** |
| **Unidades Envolvidas** | Departamento de Computação (**DCOMP / CCET**) e Departamento de Enfermagem (**DEN / CCBS**) |
| **Curso** | Engenharia de Computação |
| **Autor Líder / Desenvolvedor** | Matheus Araujo Pereira (Matrícula: `202100114080`) |
| **Orientação (Computação)** | Prof. Dr. Gilton José Ferreira da Silva (DCOMP / CCET) |
| **Coorientação (Enfermagem)** | Prof.ª Dr.ª Ana Waleska de Menezes Seixas Souza (DEN / CCBS) |
| **Colaboração em Extensão Clínica** | Prof.ª Dr.ª Queliane Gomes da Silva Carvalho (DEN / CCBS) |
| **Conformidade Ética** | Comitê de Ética em Pesquisa (**CEP/UFS**) — Parecer **CAAE nº 91836925.8.0000.5546** |
| **Natureza dos Dados Clínicos** | **100% simulados e fictícios** (sem conexão com bases hospitalares ou dados reais de pacientes) |
| **Período de Referência** | 1º Semestre de Execução (Meses 1 a 6) — Encaminhamento para Validação |
| **Ambiente de Homologação** | Frontend: `https://sigea-liard.vercel.app` · Backend API: `https://sigea-backend-vzq0.onrender.com` |

---

## 2. Sumário Executivo e Posicionamento no Cronograma (6 Meses vs. 12 Meses)

O projeto departamental **SIGEA** tem como objetivo geral **desenvolver um sistema de monitoramento de eventos adversos como ferramenta educacional na segurança dos pacientes hospitalizados**, integrando a engenharia de software do **DCOMP/CCET** à expertise clínica em segurança do paciente do **DEN/CCBS** na Universidade Federal de Sergipe (**UFS • DCOMP • DEN**).

Conforme o cronograma físico de 12 meses aprovado no Projeto Departamental (`projeto_departamental/`), o **Mês 6 (Marco M2)** prevê a emissão deste **Relatório Técnico Parcial (6 Meses)** para registro de progresso semestral e encaminhamento formal da validação.

Ao encerramento deste primeiro semestre, o desenvolvimento técnico apresentou **avanço expressivo em relação à linha de base prevista**:
- As **Fases 1, 2 e 3** (infraestrutura de segurança e usuários, catálogos oficiais IHI-GTT e NCC MERP, ferramentas da qualidade, gestão de turmas/atividades, prontuários simulados em `JSONB`, correção docente, dashboards epidemiológicos e avaliação SUS) encontram-se **implementadas, testadas com 100% de cobertura e implantadas em ambiente de homologação em nuvem**.
- Foram conduzidas rodadas iniciais de uso supervisionado e coleta de feedback qualitativo com foco em usabilidade, estabilidade e aderência pedagógica, cujas melhorias já foram incorporadas à plataforma.
- O **Relatório Técnico Final (Marco M6 — 12 Meses)** permanece reservado ao encerramento do segundo semestre (Fase 4), contemplando a aplicação extensiva do treinamento clínico com os acadêmicos de Enfermagem, a consolidação quantitativa da aprendizagem e da escala SUS, o depósito de registros/patentes junto ao INPI e a submissão de artigos científicos e capítulos de livros.

### 2.1 Situação Consolidada das Fases do Projeto (Mês 6)

| Fase | Escopo Previsto no Projeto Departamental | Horizonte Previsto | Situação no Relatório Parcial (6 Meses) |
| :--- | :--- | :---: | :--- |
| **Fase 1** | Arquitetura base, ergonomia desktop, autenticação JWT, RBAC e gestão de usuários | Meses 1 a 4 | **Concluída e homologada** (Quality Gate 100% atendido) |
| **Fase 2** | Catálogo oficial IHI-GTT (6 módulos, 53 gatilhos), gravidades NCC MERP (A–I) e Ferramentas da Qualidade | Meses 5 a 7 | **Concluída antecipadamente e homologada** (Marco M2 entregue) |
| **Fase 3** | Módulo educacional (turmas UFS, atividades com prontuários `JSONB`, correção docente, dashboards e relatórios) | Meses 8 a 10 | **Concluída antecipadamente em homologação** (pronta para validação) |
| **Fase 4** | Validação experimental em larga escala com acadêmicos de Enfermagem, análise SUS/pedagógica, INPI, artigos e **Relatório Final (12 Meses)** | Meses 11 a 12 | **Iniciada preliminarmente (homologação piloto)** — consolidação prevista para o 2º semestre (Marco M6) |

---

## 3. Escopo Técnico e Clínico Entregue no Semestre

### 3.1 Arquitetura Computacional e Pilha Tecnológica Homologada
A plataforma foi construída em arquitetura monorepo desacoplada, utilizando exclusivamente tecnologias livres em versões LTS:

- **Backend (API RESTful)**: Java 21 LTS, Spring Boot 3.3.6, Spring Security 6 (autenticação JWT stateless com HMAC-SHA256 e hashing BCrypt), Spring Data JPA / Hibernate 6, validação Bean Validation com tratamento centralizado RFC 7807, documentação interativa OpenAPI 3 / Swagger UI e geração de relatórios em PDF (OpenPDF) e CSV.
- **Frontend (SPA Web)**: Angular 18+ (100% Standalone Components, Signals reativos, sintaxe moderna `@if`/`@for`, Reactive Forms), TailwindCSS 3.4.x e Angular Material. Projetado sob ergonomia hospitalar desktop para estações clínicas (WUXGA `1920×1200`, HD+ `1600×900`, HD `1280×720` e Ultrawide `21:9`), com paginação padronizada em 10 registros por página.
- **Banco de Dados e Versionamento**: PostgreSQL 16 LTS com 10 tabelas canônicas, colunas estruturadas `JSONB` com índices `GIN` (`jsonb_path_ops`), triggers PL/pgSQL para integridade temporal e versionamento controlado via Flyway (`V1` a `V5`).
- **Infraestrutura de Homologação em Nuvem**: Banco PostgreSQL 16 com SSL obrigatório (Supabase), backend containerizado via Docker (Render) e frontend SPA com proxy reverso `/api/*` (Vercel).

### 3.2 Aderência Metodológica ao Protocolo IHI-GTT e NCC MERP
O núcleo clínico-pedagógico do SIGEA reproduz fielmente o protocolo oficial **IHI Global Trigger Tool (GTT)** e a taxonomia **NCC MERP**:

- **Catálogo IHI-GTT Completo (6 Módulos e 53 Gatilhos Clínicos)**:
  - **Cuidados (`C`)**: 15 gatilhos (`C1` a `C15`);
  - **Medicação (`M`)**: 13 gatilhos (`M1` a `M13`);
  - **Cirúrgico (`S`)**: 11 gatilhos (`S1` a `S11`);
  - **Terapia Intensiva / UTI (`I`)**: 4 gatilhos (`I1` a `I4`);
  - **Perinatal (`P`)**: 8 gatilhos (`P1` a `P8`);
  - **Serviço de Urgência / Pronto Atendimento (`E`)**: 2 gatilhos (`E1` e `E2`).
- **Classificação de Gravidade de Dano NCC MERP (Categorias A a I)**: parametrização integral das 9 categorias com distinção algorítmica entre incidentes sem dano físico (**A a D**) e Eventos Adversos com dano real (**E a I**).
- **Guias de Referência Integrados**: telas de consulta em modo somente leitura para módulos, gatilhos, descrições clínicas oficiais e gravidades, acessíveis durante o processo educativo.
- **Ferramentas da Qualidade Hospitalar**: suíte interativa embarcada na resolução de atividades, contemplando **Diagrama de Ishikawa (6M)**, **Ciclo PDCA / PDSA**, **Matriz GUT**, **Matriz SWOT (FOFA)**, **Método 5W2H** e **Brainstorming livre**.
- **Simulação 100% Fictícia**: todos os prontuários eletrônicos simulados (identificação fictícia, anamnese, evoluções multiprofissionais, prescrições com checagem, exames laboratoriais e procedimentos) são totalmente artificiais, sem exposição de dados reais de pacientes (CEP/UFS — CAAE nº `91836925.8.0000.5546`).

### 3.3 Módulo Acadêmico, Segurança Institucional e Dashboards Analíticos
- **Governança de Acesso (RBAC)**: perfis `ADMIN`, `PROFESSOR` e `STUDENT`, restrição ao domínio institucional `@academico.ufs.br`, matrícula obrigatória exclusivamente para discentes e fluxo compulsório de redefinição de senha no primeiro acesso (`must_change_password = true`).
- **Fluxo de Auditoria em Duas Etapas**:
  - **Revisão Primária (Discente)**: análise de prontuário simulado com cronômetro metodológico IHI de 20 minutos, filtro de gatilhos por módulo, registro obrigatório de evidência clínica do prontuário, salvamento automático silencioso de rascunho (`isDraft`), bloqueio de edição pós-envio definitivo e bloqueio automático após expiração do prazo limite.
  - **Revisão de Consenso e Avaliação (Docente)**: fila de correção com visualização integral das evidências clínicas e ferramentas da qualidade, atribuição de nota (`0.00` a `10.00`) e parecer pedagógico individualizado.
- **Dashboards Epidemiológicos e Exportação**: cálculo automatizado das três métricas oficiais do IHI (**Eventos Adversos por 1.000 pacientes-dia**, **Eventos Adversos por 100 admissões** e **percentual de admissões com dano**), distribuição por categoria NCC MERP, ranking dos gatilhos mais identificados, boletim docente em PDF e exportação CSV para análise científica.
- **Avaliação de Usabilidade (SUS)**: formulário psicométrico da *System Usability Scale* (10 itens em escala Likert de 1 a 5) integrado ao sistema com cálculo imediato do escore normalizado (`0` a `100`) e consolidação por turma.

### 3.4 Adequação da Identidade Institucional (`UFS • DCOMP • DEN`)
Para refletir de forma explícita e equânime a cooperação interdepartamental entre a Computação (**DCOMP/CCET**) e a Enfermagem (**DEN/CCBS**) na Universidade Federal de Sergipe, a identidade institucional exibida na plataforma foi atualizada para **`UFS • DCOMP • DEN`** nos seguintes pontos:
- **Menu lateral / cabeçalho da aplicação** (`AppShellComponent`): subtítulo atualizado de `UFS • DCOMP` para `UFS • DCOMP • DEN`, com ajuste tipográfico e de truncamento responsivo na sidebar.
- **Tela de autenticação** (`LoginComponent`): identificação atualizada para `Universidade Federal de Sergipe • DCOMP • DEN`.
- **Metadados da aplicação web** (`index.html`): descrição institucional atualizada para `UFS • DCOMP • DEN`.
- **Cabeçalho dos relatórios PDF gerados** (`ReportExportService`): linha departamental atualizada para `DCOMP • DEN (Departamento de Enfermagem) • SIGEA`.
- **Especificação técnica OpenAPI / Swagger** (`OpenApiConfig`): descrição alinhada a `Universidade Federal de Sergipe (UFS • DCOMP • DEN)`.

---

## 4. Qualidade de Engenharia e Evidências de Verificação (Quality Gate)

O desenvolvimento respeitou continuamente o **Quality Gate** rigoroso estabelecido no Projeto Departamental (zero testes ignorados e 100% de cobertura automatizada):

| Camada | Ferramenta / Comando de Validação | Quantidade de Testes | Falhas / Pulados | Cobertura Atingida | Situação |
| :--- | :--- | :---: | :---: | :---: | :---: |
| **Backend** | JUnit 5 + Mockito + JaCoCo (`./mvnw clean test`) | **352 testes** (47 classes analisadas) | `0` / `0` | **100%** (JaCoCo `check` aprovado) | **Aprovado** |
| **Frontend** | Jest + `jest-preset-angular` (`npm test -- --coverage`) | **597 testes** em **82 suítes** | `0` / `0` | **100%** (Statements, Branches, Functions e Lines) | **Aprovado** |
| **Build SPA** | Angular CLI (`npm run build`) | Bundle de produção completo | `0` erros | — | **Aprovado** |

---

## 5. Resultados Preliminares de Homologação e Feedback Coletado

Durante o primeiro ciclo de testes práticos em ambiente de homologação com a equipe interdisciplinar (docentes e discentes do DEN/CCBS), foram coletadas percepções diretas sobre a execução de atividades clínicas, estabilidade operacional e usabilidade, bem como refinamentos ergonômicos imediatamente atendidos.

### 5.1 Síntese Objetiva do Feedback Coletado na Validação Preliminar

| Dimensão Avaliada | Evidência e Percepção Coletada | Avaliação |
| :--- | :--- | :--- |
| **Execução da Atividade** | As informações na área da atividade foram avaliadas como claras, fáceis de utilizar e simples de compreender, com fluxo concluído sem falhas, quedas ou bugs. | **Satisfatória** |
| **Utilização e Robustez do Sistema** | As funcionalidades foram testadas de maneira intensiva e não apresentaram falhas mesmo em tentativas intencionais de induzir erros de usuário (como abrir várias abas e acionar múltiplas funções em sequência), preservando o funcionamento padrão do sistema. | **Satisfatória** |
| **Design e Usabilidade** | A interface foi considerada intuitiva e direta, facilitando a localização das funções desejadas e a consulta rápida às explicações de termos clínicos e CIDs diretamente no próprio sistema, sem necessidade de ferramentas externas. | **Satisfatória** |
| **Veredito Geral** | Os usuários relataram uma ótima experiência no uso da plataforma, sem grandes dificuldades na condução das atividades avaliativas nem na operação das funcionalidades disponibilizadas. | **Aprovado para continuidade da validação** |

### 5.2 Refinamentos Evolutivos Incorporados no Ciclo de Homologação
Em resposta direta às observações práticas dos primeiros testes com docentes e estudantes, foram incorporados os seguintes incrementos de usabilidade e integridade clínica antes do encaminhamento formal da validação:
1. **Salvamento automático silencioso de rascunhos** (persistência local imediata + sincronização assíncrona com o backend sem bloqueio visual por spinner), preservando o progresso em caso de recarregamento ou oscilação de conexão.
2. **Persistência do formulário de gatilho entre abas**, permitindo consultar o prontuário simulado e as ferramentas da qualidade sem perder seleções ou textos parcialmente preenchidos.
3. **Filtro de gatilhos por módulo GTT** no painel de detecção, acelerando a localização entre os 53 gatilhos oficiais.
4. **Obrigatoriedade de evidência clínica no prontuário** (validada no frontend e no backend) ao submeter gatilhos, mantendo retrocompatibilidade de leitura para submissões anteriores.
5. **Edição controlada de gatilhos apenas em rascunho**, com travamento definitivo pós-submissão para preservação da trilha de auditoria.
6. **Ampliação das áreas de texto nas Ferramentas da Qualidade** (Ishikawa, SWOT, Brainstorming, 5W2H, Matriz GUT e PDCA) tanto na tela do discente quanto na visão de correção docente.
7. **Bloqueio de acesso e sinalização clara de atividades expiradas** (`Prazo Expirado` nos cartões, status `Expirado` no histórico de rascunhos não enviados e bloqueio no backend e frontend após o término do prazo).
8. **Atualização da identidade institucional** para **`UFS • DCOMP • DEN`**.

---

## 6. Equipe Envolvida no Encaminhamento da Validação

A validação interdisciplinar articula docentes e discentes do **DCOMP/CCET** e do **DEN/CCBS** (UFS):

| Integrante | Unidade (UFS) | Papel na Execução e Validação | Perfil RBAC |
| :--- | :--- | :--- | :---: |
| Matheus Araujo Pereira (`202100114080`) | DCOMP / CCET | Desenvolvedor, Engenheiro de Software e Arquiteto do Sistema | `ADMIN` |
| Prof. Dr. Gilton José Ferreira da Silva | DCOMP / CCET | Orientador Geral, Metodológico e Arquitetural | `ADMIN` / `PROFESSOR` |
| Prof.ª Dr.ª Ana Waleska de Menezes Seixas Souza | DEN / CCBS | Coorientadora Clínica e Especialista no Protocolo IHI-GTT | `PROFESSOR` |
| Prof.ª Dr.ª Queliane Gomes da Silva Carvalho | DEN / CCBS | Professora de Extensão e Orientadora Clínica | `PROFESSOR` |
| Acadêmicos de Enfermagem (Equipe de Validação Clínica) | DEN / CCBS | Auditores clínicos primários (Fase 1 IHI-GTT) e avaliadores de usabilidade | `STUDENT` |

---

## 7. Encaminhamento da Validação e Próximos Passos (2º Semestre — Meses 7 a 12)

Com a conclusão antecipada do desenvolvimento central, o atendimento integral do Quality Gate (100% de cobertura) e os resultados positivos obtidos na homologação preliminar, o projeto encontra-se **apto para o encaminhamento formal da etapa de validação clínica e pedagógica** junto ao **DEN/CCBS** e acompanhamento pelo **DCOMP/CCET**.

As atividades programadas para o segundo semestre — a serem consolidadas no **Relatório Técnico Final (Marco M6 — 12 Meses)** — compreendem:
1. **Condução das sessões estruturadas de treinamento clínico** com turmas de graduação em Enfermagem utilizando os prontuários simulados curados pelo corpo docente do DEN/UFS.
2. **Coleta e análise quantitativa dos resultados educacionais**: evolução da acurácia na identificação dos 53 gatilhos IHI-GTT, classificação NCC MERP (A–I) e qualidade das análises de causa-raiz.
3. **Consolidação estatística da avaliação psicométrica de usabilidade (SUS)**, apurando escore médio, classificação adjetiva e nível de aceitabilidade da plataforma.
4. **Produção científica e propriedade intelectual**: preparo da documentação para registro de programa de computador/metodologia junto ao **INPI** e redação de artigos científicos e capítulos de livros.
5. **Elaboração e protocolo do Relatório Técnico Final (12 Meses)** encerrando formalmente o Projeto Departamental.

---

**São Cristóvão/SE — Universidade Federal de Sergipe (`UFS • DCOMP • DEN`)**  
*Documento elaborado para encaminhamento institucional do Marco M2 — Relatório Técnico Parcial (6 Meses).*
