# UNIVERSIDADE FEDERAL DE SERGIPE — UFS
## Centro de Ciências Exatas e Tecnologia (CCET) · Departamento de Computação (DCOMP)
## Centro de Ciências Biológicas e da Saúde (CCBS) · Departamento de Enfermagem (DEN)

---

# SIGEA — Sistema Inteligente de Gestão de Eventos Adversos
## Relatório Técnico Parcial (6 Meses — 1º Semestre / Marco M2)

**Identidade Institucional:** `UFS • DCOMP • DEN`  
**Curso:** Engenharia de Computação — Projeto Departamental  
**Discente / Autor Líder:** Matheus Araujo Pereira (Matrícula: `202100114080`)  
**Orientador:** Prof. Dr. Gilton José Ferreira da Silva (DCOMP / CCET)  
**Coorientadora:** Prof.ª Dr.ª Ana Waleska de Menezes Seixas Souza (DEN / CCBS)  
**Colaboração em Extensão Clínica:** Prof.ª Dr.ª Queliane Gomes da Silva Carvalho (DEN / CCBS)  
**Local e Período:** São Cristóvão – SE · 2026 (1º Semestre — Meses 1 a 6)  

> [!IMPORTANT]
> **Delimitação Formal do Documento (Marco M2 — 6 Meses):** Este documento constitui exclusivamente o **Relatório Técnico Parcial do 1º Semestre (6 Meses / Marco M2)** do Projeto Departamental SIGEA, elaborado em alinhamento ao plano de trabalho aprovado (`projeto_departamental/`) para prestação de contas intermediária e **encaminhamento formal da etapa de validação**. **Não se trata do Relatório Técnico Final (Marco M6 — 12 Meses)**, o qual será protocolado ao encerramento do ciclo anual com a consolidação estatística da validação em turma, avaliação psicométrica SUS completa, depósitos de propriedade intelectual no INPI e publicações científicas.

---

## Resumo Técnico

O presente **Relatório Técnico Parcial (6 Meses)** consolida os avanços de engenharia de software, aderência clínica, conformidade ética e validação preliminar do **SIGEA** (*Sistema Inteligente de Gestão de Eventos Adversos*), desenvolvido no Departamento de Computação (**DCOMP/CCET**) em cooperação interdisciplinar com o Departamento de Enfermagem (**DEN/CCBS**) da Universidade Federal de Sergipe (**UFS • DCOMP • DEN**). Fundamentado na metodologia *Global Trigger Tool* do *Institute for Healthcare Improvement* (**IHI-GTT**), na taxonomia de gravidade **NCC MERP** (Categorias A a I) e em ferramentas consagradas de gestão da qualidade hospitalar (**Ishikawa 6M**, **PDCA/PDSA**, **Matriz GUT**, **Matriz SWOT**, **Método 5W2H/5W3H** e **Brainstorming**), o sistema opera como plataforma educacional sobre prontuários **100% simulados e fictícios**, sob aprovação do Comitê de Ética em Pesquisa (**CEP/UFS — CAAE nº 91836925.8.0000.5546**) e anuência da **GEP/HU-UFS/EBSERH**. Ao término do primeiro semestre (Marco M2), a arquitetura desacoplada em versões LTS (**Java 21 / Spring Boot 3.3.6**, **Angular 18+ / TailwindCSS**, **PostgreSQL 16 LTS com JSONB e Flyway**) alcançou **100% de cumprimento do *Quality Gate*** (`352` testes no backend com **100% JaCoCo** e `597` testes em `82` suítes no frontend com **100% Jest**), encontra-se implantada em homologação com identidade institucional atualizada para **`UFS • DCOMP • DEN`** e recebeu avaliação preliminar altamente favorável em clareza, estabilidade sob uso intenso e usabilidade, encontrando-se apta para o encaminhamento formal da etapa de validação clínica e pedagógica.

**Palavras-chave:** Educação em Saúde. Eventos Adversos. *Global Trigger Tool*. Gestão da Qualidade Hospitalar. Segurança do Paciente. Tecnologia da Informação.

---

## Lista de Abreviaturas e Siglas

| Sigla | Significado |
| :--- | :--- |
| **API** | *Application Programming Interface* |
| **CAAE** | Certificado de Apresentação de Apreciação Ética |
| **CCBS** | Centro de Ciências Biológicas e da Saúde (UFS) |
| **CCET** | Centro de Ciências Exatas e Tecnologia (UFS) |
| **CEP/UFS** | Comitê de Ética em Pesquisa da Universidade Federal de Sergipe |
| **CID** | Classificação Internacional de Doenças |
| **CNS** | Conselho Nacional de Saúde |
| **DCOMP** | Departamento de Computação (UFS) |
| **DEN** | Departamento de Enfermagem (UFS) |
| **DTO** | *Data Transfer Object* |
| **EA / EAs** | Evento Adverso / Eventos Adversos |
| **EBSERH** | Empresa Brasileira de Serviços Hospitalares |
| **GEP** | Gerência de Ensino e Pesquisa (HU-UFS/EBSERH) |
| **GIN** | *Generalized Inverted Index* (PostgreSQL) |
| **GTT** | *Global Trigger Tool* |
| **GUT** | Matriz de Priorização (Gravidade, Urgência e Tendência) |
| **HU-UFS** | Hospital Universitário da Universidade Federal de Sergipe |
| **IHI** | *Institute for Healthcare Improvement* |
| **INPI** | Instituto Nacional da Propriedade Industrial |
| **IPC** | *International Patent Classification* (Classificação Internacional de Patentes) |
| **JSONB** | *Binary JavaScript Object Notation* (PostgreSQL) |
| **JWT** | *JSON Web Token* |
| **LGPD** | Lei Geral de Proteção de Dados Pessoais (Lei nº 13.709/2018) |
| **LPI** | Lei de Propriedade Industrial (Lei nº 9.279/1996) |
| **LTS** | *Long Term Support* |
| **NCC MERP** | *National Coordinating Council for Medication Error Reporting and Prevention* |
| **PDCA / PDSA** | *Plan, Do, Check/Study, Act* |
| **RBAC** | *Role-Based Access Control* (Controle de Acesso Baseado em Papéis) |
| **SIGEA** | Sistema Inteligente de Gestão de Eventos Adversos |
| **SUS** | *System Usability Scale* (Escala de Usabilidade do Sistema) |
| **SWOT (FOFA)** | *Strengths, Weaknesses, Opportunities, Threats* |
| **UFS** | Universidade Federal de Sergipe |
| **UTI** | Unidade de Terapia Intensiva |
| **5W2H / 5W3H** | *What, Why, Where, When, Who, How, How Much / How Many* |

---

## 1. Identificação Institucional e Escopo do Marco (6 Meses)

### 1.1 Ficha de Identificação Institucional e Governança

| Atributo Institucional | Especificação |
| :--- | :--- |
| **Projeto Departamental** | SIGEA — Sistema Inteligente de Gestão de Eventos Adversos |
| **Marco Formal do Relatório** | **Relatório Técnico Parcial — 1º Semestre / Marco M2 (6 Meses)** |
| **Instituição** | Universidade Federal de Sergipe (**UFS**) — Campus São Cristóvão/SE |
| **Unidades Cooperantes** | Departamento de Computação (**DCOMP/CCET**) e Departamento de Enfermagem (**DEN/CCBS**) |
| **Branding Institucional Atualizado** | **`UFS • DCOMP • DEN`** |
| **Discente Responsável** | Matheus Araujo Pereira — Matrícula `202100114080` (Engenharia de Computação) |
| **Orientação (DCOMP/CCET)** | Prof. Dr. Gilton José Ferreira da Silva — Orientador Geral, Metodológico e Arquitetural |
| **Coorientação (DEN/CCBS)** | Prof.ª Dr.ª Ana Waleska de Menezes Seixas Souza — Coorientadora Clínica e Especialista IHI-GTT |
| **Extensão Universitária (DEN/CCBS)** | Prof.ª Dr.ª Queliane Gomes da Silva Carvalho — Professora de Extensão e Orientadora Clínica |
| **Aprovação Ética e Anuência** | CEP/UFS — **CAAE nº 91836925.8.0000.5546** · Anuência GEP / HU-UFS / EBSERH |
| **Regime de Dados Clínicos** | **Simulação 100% fictícia** (zero vínculo com bases hospitalares ou pacientes reais) |
| **Ambiente de Homologação Ativo** | Frontend (Vercel): `https://sigea-liard.vercel.app` · Backend (Render): `https://sigea-backend-vzq0.onrender.com` |

### 1.2 Contextualização e Natureza do Relatório Parcial (Marco M2)

Os Eventos Adversos (EAs) constituem injúrias não intencionais decorrentes do cuidado em saúde e representam um desafio prioritário de saúde pública global. Diante da reconhecida subnotificação dos canais voluntários tradicionais — estimada em torno de apenas 5% de captura efetiva segundo a OMS —, a metodologia **IHI-GTT** (*Global Trigger Tool*) consolida-se como referência internacional para o rastreamento retrospectivo e ativo de danos por meio de gatilhos clínicos padronizados.

No Projeto Departamental aprovado junto ao **DCOMP/UFS**, o ciclo de acompanhamento institucional de **12 meses** foi explicitamente estruturado em dois relatórios técnicos:
1. **Relatório Técnico Parcial (6 Meses — Marco M2 — este documento):** formaliza a prestação de contas do primeiro semestre de execução, documenta o cumprimento do *Quality Gate*, evidencia a operacionalização da arquitetura de segurança, do catálogo completo IHI-GTT, das ferramentas da qualidade e dos módulos acadêmicos em homologação, consolida o feedback preliminar de uso e **encaminha formalmente o sistema para a etapa de validação**;
2. **Relatório Técnico Final (12 Meses — Marco M6 — futuro):** será protocolado ao término do segundo semestre, sintetizando os resultados quantitativos da capacitação prática com os acadêmicos de Enfermagem, os indicadores psicométricos consolidados da escala **SUS**, a análise da curva de aprendizado, os depósitos de propriedade intelectual junto ao **INPI** e as publicações científicas (artigos em periódicos e capítulos de livros).

### 1.3 Conformidade Ética, LGPD e Simulação 100% Fictícia

O projeto dispõe de aprovação formal pelo Comitê de Ética em Pesquisa da Universidade Federal de Sergipe (**CEP/UFS**, **CAAE nº 91836925.8.0000.5546**) e anuência da Gerência de Ensino e Pesquisa (**GEP**) do Hospital Universitário da UFS (**HU-UFS/EBSERH**).

Em estrita observância à **Lei Geral de Proteção de Dados Pessoais (LGPD — Lei nº 13.709/2018)** e à **Resolução CNS nº 466/2012**, o SIGEA opera de forma totalmente independente dos sistemas assistenciais de produção do HU-UFS. Todos os prontuários eletrônicos utilizados nas atividades formativas (identificação, anamnese, evoluções médicas e de enfermagem, prescrições, exames laboratoriais, CIDs e procedimentos) são **100% simulados e fictícios**, garantindo ambiente de aprendizagem não punitivo e sem qualquer exposição de pacientes reais.

### 1.4 Atualização da Identidade Institucional (`UFS • DCOMP • DEN`)

Para refletir explicitamente a governança compartilhada entre o Departamento de Computação (**DCOMP/CCET**) e o Departamento de Enfermagem (**DEN/CCBS**) na Universidade Federal de Sergipe, o branding institucional da plataforma foi padronizado para **`UFS • DCOMP • DEN`** nos seguintes artefatos do sistema:
- **Cabeçalho da barra lateral (`AppShellComponent`)**: subtítulo atualizado de `UFS • DCOMP` para `UFS • DCOMP • DEN`, com ajuste responsivo (`min-w-0`, `tracking-wider`, `truncate`) para preservação visual sem corte na sidebar expandida;
- **Tela de autenticação (`LoginComponent`)**: subtítulo institucional padronizado para `Universidade Federal de Sergipe • DCOMP • DEN`;
- **Metadados web (`frontend/src/index.html`)**: descrição atualizada para `UFS • DCOMP • DEN`;
- **Cabeçalho de relatórios PDF (`ReportExportService`)**: identificação departamental atualizada para `DCOMP • DEN (Departamento de Enfermagem) • SIGEA`;
- **Documentação técnica OpenAPI (`OpenApiConfig`)**: metadados da API alinhados para `Universidade Federal de Sergipe (UFS • DCOMP • DEN)`.

---

## 2. Objetivos e Andamento frente ao Plano de Trabalho

### 2.1 Alinhamento ao Objetivo Geral e aos Objetivos Específicos

O objetivo geral estabelecido no Projeto Departamental consiste em:

> **Desenvolver um sistema de monitoramento de eventos adversos como ferramenta educacional na segurança dos pacientes hospitalizados.**

A Tabela 1 confronta os quatro objetivos específicos aprovados com o estágio técnico comprovado ao final do 1º semestre (Marco M2):

**Tabela 1 — Rastreabilidade dos Objetivos Específicos no Marco M2 (6 Meses)**

| Objetivo Específico (Projeto Departamental) | Entregas Concluídas até o Mês 6 (Marco M2) | Situação no 1º Semestre |
| :--- | :--- | :--- |
| **1. Criar um ambiente de treinamento com os acadêmicos de enfermagem** | Domínio de turmas padronizado na UFS (`Matéria - Turma - Período`), vinculação de docente titular substituível, matrícula discente exclusiva, criação de atividades com prazos e bloqueio automático pós-expiração, prontuários simulados `JSONB` 100% fictícios, auto-save silencioso de rascunhos, correção docente (`0.00` a `10.00`) com parecer qualitativo, histórico permanente e encerramento controlado pelo `ADMIN`. | **Implementado e homologado** |
| **2. Gerar relatórios para análise dos eventos adversos** | Parametrização integral dos 6 módulos e 53 gatilhos oficiais do IHI-GTT, 9 categorias NCC MERP (`A–I`) com distinção automática de dano real (`E–I`), obrigatoriedade de evidência clínica do prontuário, suíte interativa das ferramentas de gestão da qualidade e exportação automatizada de boletins em PDF e datasets CSV. | **Implementado e homologado** |
| **3. Criar dashboard** | Painéis analíticos em tempo real para docentes e administradores com cálculo automático das três taxas epidemiológicas oficiais do IHI, distribuição por gravidade NCC MERP, ranking de gatilhos mais identificados e métricas de desempenho acadêmico da turma, otimizados para estações de trabalho desktop. | **Implementado e homologado** |
| **4. Analisar o uso do sistema como ferramenta educacional para segurança do paciente** | Módulo da Escala de Usabilidade do Sistema (**SUS**) implementado e em operação; rodada piloto de homologação concluída com feedback altamente positivo. A análise experimental em escala com as turmas de Enfermagem, avaliação da curva de aprendizado, registros no INPI e publicações científicas ficam reservados ao 2º semestre (**Fase 4 / Marco M6**). | **Em andamento (Validação preliminar concluída; Fase 4 no 2º semestre)** |

### 2.2 Acompanhamento das Fases e Marcos Críticos (Milestones M1 a M6)

O Plano de Trabalho do Projeto Departamental prevê 12 meses distribuídos em quatro fases condicionadas a seis marcos críticos (*milestones*). A Tabela 2 apresenta o confronto entre o cronograma físico planejado e o andamento verificado no Mês 6.

**Tabela 2 — Evolução das Fases e Marcos Críticos do Cronograma de 12 Meses**

| Fase / Marco | Horizonte Planejado | Escopo Principal | Situação no Mês 6 (Marco M2) |
| :--- | :---: | :--- | :--- |
| **Fase 1** (`M1`) | Meses 1 a 4 | Arquitetura base, ergonomia desktop, segurança JWT/RBAC, login, primeiro acesso, CRUD de usuários, modais, toasts, paginação (10 itens) e Quality Gate 100% | **Concluída e homologada** |
| **Fase 2** (`M2` e `M3`) | Meses 5 a 7 | CRUD e guias dos 6 módulos, 53 gatilhos IHI-GTT e 9 gravidades NCC MERP (`A–I`); ferramentas da qualidade (Ishikawa 6M, PDCA, GUT, SWOT, 5W2H e Brainstorming); **Relatório Parcial (6 Meses)** e Quality Gate 100% | **Concluída antecipadamente** (**Marco M2 formalizado neste relatório**) |
| **Fase 3** (`M4`) | Meses 8 a 10 | Gestão de turmas UFS, atividades com prontuários simulados `JSONB`, resolução discente, fila de correção docente, dashboards epidemiológicos, relatórios PDF/CSV, avaliação SUS e Quality Gate 100% | **Concluída antecipadamente e implantada em homologação** |
| **Fase 4** (`M5` e `M6`) | Meses 11 a 12 | Treinamento clínico com acadêmicos de Enfermagem, avaliação pedagógica/usabilidade consolidada (SUS), registro de software/patente no INPI, artigos científicos, capítulos de livros e **Relatório Técnico Final (12 Meses)** | **Encaminhada para execução plena no 2º semestre** (piloto inicial concluído) |

### 2.3 Próximos Passos rumo ao Relatório Técnico Final (12 Meses — Marco M6)

Em virtude da antecipação da entrega funcional das Fases 1 a 3 com 100% de cobertura de testes, o segundo semestre (Meses 7 a 12) será dedicado integralmente à consolidação científica, clínica e institucional da **Fase 4**:
1. **Condução do ciclo formal de validação clínica e extensão** com as turmas de graduação em Enfermagem do **DEN/CCBS** sob coordenação das docentes Prof.ª Dr.ª Ana Waleska de Menezes Seixas Souza e Prof.ª Dr.ª Queliane Gomes da Silva Carvalho;
2. **Análise quantitativa e qualitativa da eficácia pedagógica**: avaliação da acurácia na detecção de gatilhos IHI-GTT, concordância na classificação NCC MERP entre revisão primária e consenso docente e qualidade das análises de causa-raiz;
3. **Consolidação estatística da avaliação SUS**: apuração do escore médio normalizado (`0` a `100`), classificação adjetiva e aceitabilidade ergonômica da plataforma;
4. **Propriedade intelectual e disseminação científica**: instrução técnica para depósito de registro de programa de computador/patente junto ao **INPI** (enquadramento IPC `G16H` e `G09B`, respaldado pela busca de anterioridade já concluída no Projeto Departamental) e submissão de artigos científicos e capítulos de livros;
5. **Protocolo do Relatório Técnico Final (Marco M6 — 12 Meses)** encerrando formalmente o Projeto Departamental junto ao DCOMP/UFS.

---

## 3. Metodologia, Arquitetura e Ferramentas Implementadas

### 3.1 Metodologia *Global Trigger Tool* (IHI-GTT): 6 Módulos e 53 Gatilhos

A plataforma operacionaliza integralmente a taxonomia oficial do **IHI-GTT**, mantendo fidedignidade textual nos campos de código, denominação e descrição clínica de todos os **53 gatilhos** distribuídos nos **6 módulos especializados**, acompanhados de guias de consulta em modo somente leitura e filtragem rápida por módulo durante a resolução de auditorias (Tabela 3).

**Tabela 3 — Módulos Especializados e Distribuição dos 53 Gatilhos Clínicos IHI-GTT Implementados**

| Código | Módulo Assistencial | Faixa de Códigos | Qtd. de Gatilhos | Foco Clínico de Rastreamento |
| :--- | :--- | :---: | :---: | :--- |
| `CUIDADOS` | Cuidados Assistenciais Gerais | `C1` – `C15` | 15 | Quedas, lesões por pressão (LPP), complicações de procedimentos, readmissões em 30 dias e IRAS |
| `MEDICACAO` | Medicamentos e Farmacoterapia | `M1` – `M13` | 13 | Hipoglicemia severa, RNI crítico, nefrotoxicidade e uso de antídotos (naloxona, flumazenil, vitamina K1) |
| `CIRURGICO` | Cirúrgico e Pós-Operatório | `S1` – `S11` | 11 | Retorno não programado à sala operatória, lesão de órgão, complicações pós-anestésicas e UTI pós-operatória |
| `UTI` | Cuidados Intensivos / Terapia Intensiva | `I1` – `I4` | 4 | Pneumonia hospitalar/PAV, readmissão em UTI, procedimentos invasivos em UTI e intubação/reintubação |
| `PERINATAL` | Perinatal e Obstétrico | `P1` – `P8` | 8 | Tocolíticos, lacerações de 3º e 4º graus, plaquetopenia, hemorragia pós-parto e parto instrumentalizado |
| `URGENCIA` | Serviço de Urgência / Pronto Atendimento | `E1` – `E2` | 2 | Readmissão no pronto atendimento em até 48h pós-alta e permanência superior a 6 horas |
| **Total** | **6 Módulos Especializados** | **53 códigos** | **53** | **Cobertura integral do protocolo oficial IHI-GTT** |

### 3.2 Gravidade de Dano (NCC MERP A–I) e Indicadores Epidemiológicos

Cada gatilho identificado no prontuário simulado exige justificativa/evidência clínica extraída do caso e classificação de gravidade conforme as **9 categorias oficiais do NCC MERP** (Tabela 4), aplicando-se algoritmicamente a distinção entre incidentes sem dano físico (**A a D**) e Eventos Adversos com dano real (**E a I**).

**Tabela 4 — Classificação de Gravidade NCC MERP Parametrizada no SIGEA**

| Categoria | Dano Real (EA)? | Definição Operacional Implementada |
| :---: | :---: | :--- |
| **A** | Não | Circunstâncias ou eventos com capacidade potencial para causar erro |
| **B** | Não | O erro ocorreu, mas não atingiu o paciente (quase-falha / *near miss*) |
| **C** | Não | O erro atingiu o paciente, mas não provocou dano físico |
| **D** | Não | O erro atingiu o paciente e exigiu monitoramento para confirmar ausência de dano |
| **E** | **Sim** | Dano temporário ao paciente com necessidade de intervenção terapêutica |
| **F** | **Sim** | Dano temporário com necessidade de iniciar ou prolongar a hospitalização |
| **G** | **Sim** | Dano permanente ao paciente com sequela funcional irreversível |
| **H** | **Sim** | Intervenção necessária para manutenção da vida (suporte vital) |
| **I** | **Sim** | Óbito do paciente atribuível direta ou indiretamente ao evento adverso |

A partir das auditorias submetidas, o motor analítico (`ClassDashboardService`) automatiza o cálculo determinístico das três métricas epidemiológicas preconizadas pelo IHI:

$$\text{Taxa de EAs / 1.000 pacientes-dia} = \left( \frac{\sum \text{EAs Detectados (Cat. E–I)}}{\text{Total de Pacientes-Dia Auditados}} \right) \times 1.000$$

$$\text{\% de Admissões com EAs} = \left( \frac{\text{Prontuários com } \ge 1 \text{ EA}}{\text{Total de Prontuários Auditados}} \right) \times 100$$

$$\text{EAs / 100 Admissões} = \left( \frac{\text{Total de Eventos Adversos Detectados}}{\text{Total de Prontuários Auditados}} \right) \times 100$$

### 3.3 Ferramentas de Gestão da Qualidade Hospitalar e Avaliação SUS

Integrada à própria tela de resolução da atividade clínica e à interface de correção docente, a plataforma disponibiliza seis ferramentas clássicas da engenharia e gestão da qualidade hospitalar:
1. **Diagrama de Ishikawa (Espinha de Peixe / 6M):** investigação estruturada de causa-raiz nos eixos Método, Mão de Obra, Material, Máquina, Meio Ambiente e Medida;
2. **Ciclo PDCA / PDSA:** planejamento e controle contínuo nos quadrantes *Plan*, *Do*, *Check/Study* e *Act*;
3. **Matriz GUT:** priorização quantitativa de riscos hospitalares com atribuição de notas de 1 a 5 para Gravidade ($G$), Urgência ($U$) e Tendência ($T$) e cômputo automático do índice $\text{Escore} = G \times U \times T$;
4. **Matriz SWOT (FOFA):** diagnóstico situacional em Forças, Fraquezas, Oportunidades e Ameaças;
5. **Método 5W2H / 5W3H:** estruturação executiva de planos de ação corretivos e preventivos (*What, Why, Where, When, Who, How, How Much / How Many*);
6. **Brainstorming Estruturado:** espaço livre e interativo para geração de hipóteses e propostas preventivas.

Complementarmente, encontra-se operacional o módulo de **Avaliação da Escala de Usabilidade do Sistema (SUS)** (10 itens em escala Likert de 1 a 5), com visualização imediata do escore normalizado (`0` a `100`), classificação qualitativa e exportação para pesquisa.

### 3.4 Arquitetura Computacional, Persistência e Regras de Governança

A arquitetura foi implementada em monorepo desacoplado, utilizando tecnologias livres em versões LTS conforme o Projeto Departamental:

- **Backend (`backend/`)**:
  - **Java 21 LTS** e **Spring Boot 3.3.6**, estruturados em camadas (`controller`, `service`, `repository`, `domain`, `dto`, `mapper` e `exception`);
  - **Spring Security 6** com autenticação *stateless* via **JWT** (HMAC-SHA256), hashing BCrypt e autorização **RBAC** restrita aos perfis `ADMIN`, `PROFESSOR` e `STUDENT`;
  - **Regras institucionais aplicadas em todas as camadas**: validação exclusiva de e-mails `@academico.ufs.br`, obrigatoriedade de matrícula estritamente para `STUDENT` (nula e oculta para `ADMIN` e `PROFESSOR`), troca mandatória de senha no primeiro login (`must_change_password = true`), obrigatoriedade de evidência clínica nos gatilhos submetidos e bloqueio de acesso a atividades após a expiração do prazo limite;
  - **Documentação e Exportação**: SpringDoc OpenAPI 3 / Swagger UI, relatórios em PDF (OpenPDF) e exportação CSV.
- **Banco de Dados e Migrações (`database/` e `backend/src/main/resources/db/migration/`)**:
  - **PostgreSQL 16 LTS** com 10 tabelas canônicas (`users`, `gtt_modules`, `gtt_triggers`, `harm_severities`, `academic_classes`, `class_students`, `activities`, `activity_submissions`, `clinical_case_templates`, `sus_evaluations`), chaves `UUID`, colunas `JSONB` com índices `GIN` (`jsonb_path_ops`) e triggers PL/pgSQL;
  - **Flyway Migrations (`V1` a `V5`)**: controle determinístico e aditivo de esquema, preservando integralmente os checksums e os dados já criados no ambiente de homologação (incluindo retrocompatibilidade na leitura de submissões anteriores à introdução de rascunhos e evidência obrigatória).
- **Frontend e Ergonomia Visual Clínica (`frontend/`)**:
  - **Angular 18+** (100% Standalone Components, Signals, blocos `@if`/`@for`, Reactive Forms), **TailwindCSS 3.4.x** e **Angular Material**;
  - **Ergonomia Hospitalar Desktop**: homologada para WUXGA (`1920×1200`), HD+ (`1600×900`), HD (`1280×720`) e Ultrawide (`21:9`), paginação estrita de 10 registros por página, busca com *debounce*, cronômetro orientativo IHI de 20 minutos, modais de confirmação e notificações *toast*.
- **Infraestrutura em Nuvem (Homologação)**:
  - PostgreSQL 16 gerenciado com SSL obrigatório (Supabase), API Java 21 containerizada (Render) e SPA Angular com proxy reverso `/api/*` (Vercel).

### 3.5 Critério de Aceite Estrito (*Quality Gate*) e Cobertura de Testes

Todas as entregas realizadas até o Marco M2 foram validadas sob o *Quality Gate* inegociável definido no Projeto Departamental (zero testes ignorados ou falhos e 100% de cobertura automatizada):

**Tabela 5 — Evidências Verificadas do *Quality Gate* (Marco M2 — 6 Meses)**

| Camada | Ferramentas e Comando | Resultado dos Testes | Cobertura Verificada | Status |
| :--- | :--- | :--- | :--- | :---: |
| **Backend** | JUnit 5 + Mockito + MockMvc + JaCoCo (`./mvnw clean test`) | **352 testes executados** (`0` falhas, `0` ignorados) | **100%** (JaCoCo `check` aprovado em 47 classes) | **Aprovado** |
| **Frontend** | Jest + `jest-preset-angular` (`npm test -- --coverage`) | **597 testes em 82 suítes** (`0` falhas, `0` ignorados) | **100%** (Statements, Branches, Functions e Lines) | **Aprovado** |
| **Build SPA** | Angular CLI (`npm run build`) | Bundle de produção gerado sem erros | — | **Aprovado** |

---

## 4. Validação Preliminar e Feedback Coletado

### 4.1 Equipe Interdisciplinar e Agentes de Validação

Em aderência à composição formal definida no Plano de Trabalho do Projeto Departamental, a homologação preliminar e o encaminhamento da validação articulam o corpo técnico do **DCOMP/CCET** e o corpo docente e discente do **DEN/CCBS** (Tabela 6).

**Tabela 6 — Composição Interdisciplinar de Desenvolvimento e Validação Clínica (`UFS • DCOMP • DEN`)**

| Integrante / Grupo | Unidade (UFS) | Vínculo / Papel no Projeto | Perfil RBAC |
| :--- | :--- | :--- | :---: |
| Matheus Araujo Pereira | DCOMP / CCET | Matrícula `202100114080` — Desenvolvedor, Engenheiro de Software e Arquiteto do Sistema | `ADMIN` |
| Prof. Dr. Gilton José Ferreira da Silva | DCOMP / CCET | Docente Permanente — Orientador Geral, Metodológico e Arquitetural | `ADMIN` / `PROFESSOR` |
| Prof.ª Dr.ª Ana Waleska de Menezes Seixas Souza | DEN / CCBS | Docente Permanente — Coorientadora Clínica e Especialista no Protocolo IHI-GTT | `PROFESSOR` |
| Prof.ª Dr.ª Queliane Gomes da Silva Carvalho | DEN / CCBS | Docente Permanente — Professora de Extensão e Orientadora Clínica | `PROFESSOR` |
| Corpo Discente Validador de Enfermagem | DEN / CCBS | Acadêmicos de Enfermagem — Auditores Clínicos Primários (Fase 1 IHI-GTT) e Validadores de Usabilidade | `STUDENT` |

### 4.2 Consolidação Objetiva do Feedback Coletado

Nas sessões preliminares de uso em ambiente de homologação, coletou-se feedback direto dos usuários sobre a experiência de resolução de atividades, a estabilidade funcional sob estresse e a ergonomia da interface. A Tabela 7 sintetiza objetivamente os achados registrados.

**Tabela 7 — Consolidação do Feedback Coletado na Validação Preliminar**

| Eixo de Avaliação | Síntese Objetiva do Feedback Coletado | Resultado |
| :--- | :--- | :---: |
| **Execução da Atividade** | Informações apresentadas de forma clara na área da atividade, fáceis de utilizar e de compreender, permitindo a condução completa das tarefas sem registro de falhas, quedas ou bugs. | **Positivo** |
| **Utilização e Estabilidade do Sistema** | Todas as funcionalidades testadas mantiveram comportamento íntegro e padrão mesmo em testes exploratórios com tentativa deliberada de induzir erros de usuário (como abertura de várias abas e acionamento de múltiplas funções em sequência), sem apresentação de falhas. | **Positivo** |
| **Design, Ergonomia e Usabilidade** | Interface avaliada como intuitiva e direta, proporcionando facilidade para localizar funcionalidades e possibilitando consultar explicações de termos clínicos e CIDs diretamente no próprio sistema, sem interromper o fluxo de auditoria. | **Positivo** |
| **Veredito Geral** | Ótima experiência geral de utilização do sistema, sem grandes dificuldades na execução das atividades clínicas nem no uso das funcionalidades disponibilizadas. | **Aprovado para encaminhamento da validação** |

### 4.3 Refinamentos Incorporados a partir do Uso em Homologação

Além do feedback qualitativo positivo, o acompanhamento iterativo com a coorientadora clínica e os discentes permitiu incorporar melhorias concretas de ergonomia e integridade metodológica ainda antes do fechamento deste relatório parcial:
- **Salvamento automático silencioso de rascunhos**: persistência local imediata com sincronização em segundo plano (sem acionamento intrusivo do spinner global), preservando o progresso em recarregamentos ou oscilações de rede;
- **Preservação do estado do formulário de gatilhos entre abas**: consulta livre ao prontuário simulado e às ferramentas da qualidade sem perda da seleção ou justificativa parcialmente digitada;
- **Filtro de gatilhos por Módulo GTT**: seleção rápida dentro de cada um dos 6 módulos oficiais, reduzindo o tempo de busca nos 53 gatilhos;
- **Evidência clínica obrigatória no prontuário**: validação no frontend e backend para submissões definitivas, preservando leitura retrocompatível das submissões gravadas anteriormente;
- **Edição segura restrita ao rascunho**: permissão de ajuste de evidências e gatilhos antes do envio final, com bloqueio definitivo pós-submissão para preservação da trilha de auditoria;
- **Ergonomia ampliada das Ferramentas da Qualidade**: caixas de texto expansíveis com visualização integral tanto para o discente quanto para a correção docente;
- **Bloqueio de acesso após prazo expirado**: impedimento de abertura/edição no backend e no frontend após o prazo limite, com indicação visual consistente (`Prazo Expirado` nos cartões e `Expirado` no histórico de rascunhos não enviados);
- **Atualização da identidade institucional**: adoção padronizada de **`UFS • DCOMP • DEN`** na interface, nos metadados web, nos relatórios PDF e na documentação da API.

### 4.4 Encaminhamento Formal da Validação

Diante do cumprimento integral das entregas previstas para o primeiro semestre (**Marco M2 — 6 Meses**), da manutenção do *Quality Gate* em **100% de cobertura de testes automatizados**, da conformidade ética com **simulação 100% fictícia** e dos resultados consistentes obtidos na homologação preliminar, submete-se este **Relatório Técnico Parcial (6 Meses)** à apreciação de:
- **Prof. Dr. Gilton José Ferreira da Silva** (Orientador — DCOMP/CCET), para validação metodológica, arquitetural e registro institucional do Marco M2 no DCOMP/UFS;
- **Prof.ª Dr.ª Ana Waleska de Menezes Seixas Souza** (Coorientadora — DEN/CCBS) e **Prof.ª Dr.ª Queliane Gomes da Silva Carvalho** (Extensão — DEN/CCBS), para encaminhamento formal do ciclo ampliado de validação clínica e pedagógica com os acadêmicos de Enfermagem no segundo semestre, cujos resultados consolidados integrarão o **Relatório Técnico Final (Marco M6 — 12 Meses)**.

---

## Referências Principais

- **BANGOR, A.; KORTUM, P. T.; MILLER, J. T.** An empirical evaluation of the System Usability Scale. *International Journal of Human-Computer Interaction*, v. 24, n. 6, p. 574–594, 2008.
- **BRASIL.** Lei nº 9.279, de 14 de maio de 1996 (Lei de Propriedade Industrial — LPI). Brasília, DF, 1996.
- **BRASIL.** Lei nº 13.709, de 14 de agosto de 2018 (Lei Geral de Proteção de Dados Pessoais — LGPD). Brasília, DF, 2018.
- **BROOKE, J.** SUS: A "quick and dirty" usability scale. In: JORDAN, P. W. et al. (ed.). *Usability Evaluation in Industry*. London: Taylor & Francis, 1996.
- **CEP/UFS.** Comitê de Ética em Pesquisa da Universidade Federal de Sergipe. Parecer Consubstanciado — **CAAE nº 91836925.8.0000.5546**. São Cristóvão: UFS / GEP-HU-UFS/EBSERH, 2025.
- **GRIFFIN, F. A.; RESAR, R. K.** *IHI Global Trigger Tool for Measuring Adverse Events*. 2nd ed. Boston: Institute for Healthcare Improvement (IHI), 2019.
- **NCC MERP.** *National Coordinating Council for Medication Error Reporting and Prevention — Index for Categorizing Medication Errors*. 2001.
- **OMS.** Organização Mundial da Saúde. *Global Patient Safety Action Plan 2021–2030: Towards Eliminating Avoidable Harm in Health Care*. Geneva: World Health Organization, 2020.
- **UFS / DCOMP / DEN.** *SIGEA: Sistema Inteligente de Gestão de Eventos Adversos — Projeto Departamental*. São Cristóvão: Universidade Federal de Sergipe, 2026 (`projeto_departamental/`).
