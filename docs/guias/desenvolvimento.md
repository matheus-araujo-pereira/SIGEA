# SIGEA — Guia Prático de Desenvolvimento Local

**Instituição**: Universidade Federal de Sergipe (UFS) — DCOMP / Departamento de Enfermagem  
**Autor Líder**: Matheus Araujo Pereira  
**Ambiente Homologado**: Fedora 44 Workstation (x86_64) | Antigravity IDE  

Este guia detalha o processo de configuração, execução, testes e ciclo de desenvolvimento local do ecossistema **SIGEA**.

---

> [!TIP]
> Para testar os endpoints REST localmente ou contra o ambiente de homologação, importe a coleção Bruno disponível em [`docs/api/bruno/`](../api/bruno/). Veja também a [Arquitetura Sistêmica](arquitetura.md) e o [Guia de Homologação](homologacao.md).

## 🛠️ 1. Requisitos de Ambiente

Para executar e desenvolver o SIGEA localmente, certifique-se de possuir instalado:

| Ferramenta | Versão Mínima | Finalidade | Verificação |
| :--- | :--- | :--- | :--- |
| **Java JDK** | 21 LTS (OpenJDK / Temurin) | Runtime da API Spring Boot | `java -version` |
| **Node.js** | 20 LTS ou 22 LTS | Runtime do frontend Angular | `node -v` |
| **npm** | 10.x | Gerenciador de pacotes frontend | `npm -v` |
| **Podman ou Docker** | 4.x / 24.x | Containerização do PostgreSQL | `podman -v` ou `docker -v` |
| **Git** | 2.40+ | Controle de versionamento | `git --version` |

> [!TIP]
> Em distribuições Linux, recomendamos o uso de [SDKMAN!](https://sdkman.io) para gerenciar o Java 21 (`sdk install java 21.0.6-tem`) e [NVM](https://github.com/nvm-sh/nvm) para gerenciar o Node.js (`nvm install 22`).

---

## 🗄️ 2. Provisionamento do Banco de Dados (PostgreSQL 16)

O banco de dados relacional oficial é o **PostgreSQL 16 LTS**. Você pode executá-lo via container ou conectando a uma instância local nativa.

### Execução via Container (Recomendado)
A configuração de containers reside em [`infra/docker/docker-compose.yml`](../../infra/docker/docker-compose.yml) (volume nomeado persistente `sigea_postgres_data`). Copie o `.env` de exemplo uma única vez (os valores padrão atendem ao desenvolvimento local):

```bash
cp -n infra/docker/.env.example infra/docker/.env

# Iniciar o container em segundo plano com Podman (recomendado no Fedora)
podman compose -f infra/docker/docker-compose.yml up -d
# ou com Docker:
docker compose -f infra/docker/docker-compose.yml up -d
```

> [!IMPORTANT]
> O container sobe com o banco **vazio**. O **Flyway do backend** (`backend/src/main/resources/db/migration/V1..V7`) é a **fonte única de verdade** e cria automaticamente o schema, índices GIN, triggers, seeds oficiais (6 módulos IHI-GTT, 53 gatilhos, 9 gravidades NCC MERP, 2 administradores e templates clínicos), coluna de versão otimista (`V6`) e gabarito padrão-ouro `expected_triggers` (`V7`) na inicialização — exatamente como em produção/homologação.

> [!NOTE]
> `podman compose` exige um *compose provider* (`podman-compose` ou `docker-compose`) instalado no sistema.

---

## ☕ 3. Execução da API Backend (Spring Boot 3.3 / Java 21)

1. Acesse o diretório do backend:
   ```bash
   cd backend
   ```
2. Configure as variáveis de ambiente necessárias (caso difiram do padrão `application.yml`):
   ```bash
   export DB_HOST=localhost
   export DB_PORT=5432
   export DB_NAME=sigea
   export DB_USER=sigea_admin
   export DB_PASSWORD=sigea_dev_password
   export JWT_SECRET=sigea-secret-key-ufs-computacao-enfermagem-2026-very-secure-key-32chars
   export ALLOWED_EMAIL_DOMAINS=academico.ufs.br
   ```
3. Execute a aplicação via Maven Wrapper:
   ```bash
   ./mvnw spring-boot:run
   ```
4. A API estará disponível em:
   * **URL Base**: `http://localhost:8080/api`
   * **Health Check Público**: `http://localhost:8080/api/public/ping`
   * **Spring Boot Actuator**: `http://localhost:8080/actuator/health`
   * **Swagger UI / Documentação OpenAPI**: `http://localhost:8080/swagger-ui.html`
   * **OpenAPI JSON**: `http://localhost:8080/v3/api-docs`

---

## 🅰️ 4. Execução do Frontend SPA (Angular 18+)

1. Acesse o diretório do frontend:
   ```bash
   cd frontend
   ```
2. Instale as dependências:
   ```bash
   npm install
   ```
3. Inicie o servidor de desenvolvimento:
   ```bash
   npm start
   # ou: npm run dev
   ```
4. Acesse a aplicação no navegador em:
   * **Aplicação Web**: `http://localhost:4200`

> [!NOTE]
> O proxy de desenvolvimento já está configurado no arquivo `proxy.conf.json` para encaminhar automaticamente chamadas `/api/*` para `http://localhost:8080`, eliminando restrições de CORS no ambiente local.

---

## 🔑 5. Credenciais de Acesso Inicial

O banco é inicializado exclusivamente com as contas dos dois administradores líderes:

| Nome de Exibição | E-mail Institucional | Perfil | Matrícula | Senha Inicial | Status do Acesso |
| :--- | :--- | :---: | :---: | :---: | :---: |
| **Matheus Araujo Pereira** | `matheusaraujopereira@academico.ufs.br` | `ADMIN` | — | `SigeaUFS@2026` | 1º Acesso Pendente |
| **Profª. Drª. Ana Waleska** | `anawaleska@academico.ufs.br` | `ADMIN` | — | `SigeaUFS@2026` | 1º Acesso Pendente |

### Fluxo de Primeiro Acesso
Ao realizar o primeiro login com a senha provisória `SigeaUFS@2026`, o sistema detecta `must_change_password = true`, bloqueia rotas comuns e redireciona para a tela `/first-login`. Após salvar a nova senha, a navegação completa é liberada.

---

## 🛡️ 6. Pirâmide de Testes e Quality Gate Institucional

Nenhum código pode ser integrado à branch principal sem atingir **100% de cobertura unitária, 0 warnings no Javadoc e zero regressões** em toda a pirâmide:

### 6.1 Backend — Unitários (JaCoCo 100%), Javadoc e Integração PostgreSQL 16 (Testcontainers)
```bash
cd backend
./mvnw clean verify                  # Unitários (387+ testes) + JaCoCo 100% (LINE e BRANCH)
./mvnw javadoc:javadoc               # Documentação Javadoc (0 warnings)
./mvnw verify -Pintegration-tests -B # Integração real em PostgreSQL 16 via Testcontainers (Docker)
```
* Relatório JaCoCo gerado em `backend/target/site/jacoco/index.html`.
* A suíte de integração valida Flyway `V1`–`V7`, JSONB, concorrência otimista (`HTTP 409`) e exportação PDF/CSV com e sem gabarito.

### 6.2 Frontend — Unitários (Jest 100%), Build, Compodoc e E2E (Playwright)
```bash
cd frontend
npm test -- --coverage # Jest 100% (Statements, Branches, Functions e Lines — 621+ testes)
npm run build          # Bundle de produção Angular (100% TailwindCSS puro + @defer)
npm run docs:build     # Documentação técnica Compodoc
npm run test:e2e       # E2E Playwright (Chromium headless — Desktop 1280×720 e Mobile 375×812)
```
* Para instalar o navegador Chromium na primeira execução local: `npx playwright install chromium`.

### 6.3 Testes de Carga (Grafana k6)
* O roteiro de carga simulando 30 discentes simultâneos + 1 docente está documentado em [`infra/load-tests/README.md`](../../infra/load-tests/README.md).

### 6.4 Registro de Evidências (Marco M6)
* Consulte [`docs/relatorios/registro-evolucao-m6.md`](../relatorios/registro-evolucao-m6.md) para o histórico consolidado de métricas e melhorias pós-M2.

---

## 📐 7. Regras de Código e Boas Práticas

1. **Domínio de E-mail**: Toda funcionalidade que manipula e-mails deve exigir a terminação `@academico.ufs.br`.
2. **Ergonomia Desktop-First Responsiva**: Projete com foco primário em estações clínicas desktop (1280×720 até Ultrawide), garantindo suporte responsivo adaptativo para notebooks com escala 125%/150%, tablets e dispositivos móveis (com *drawer off-canvas* abaixo de `1024px`), utilizando TailwindCSS puro e HTML5/SVG acessível.
3. **Padrão de Tabelas**: Exatamente 10 registros por página, com busca com debounce de 300ms e ordenação por cabeçalho.
4. **Modais de Confirmação**: Obrigatórios para exclusões, inativações e finalizações irreversíveis de auditoria.
5. **Documentação de Código**:
   - Backend: Javadoc em 100% das classes, interfaces, métodos de serviço e endpoints SpringDoc.
   - Frontend: JSDoc padronizado para geração de relatórios Compodoc.
