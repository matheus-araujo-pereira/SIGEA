---
name: deploy-homologacao
description: >-
  Runbook de homologação, conteinerização Docker/Podman e deploy em nuvem (Render, Vercel, Neon.tech).
  Use esta skill quando o usuário solicitar deploy, verificação de containers locais,
  configuração de banco PostgreSQL ou solução de problemas de infraestrutura e CORS.
---

# Skill: Deploy e Homologação (Docker, Render, Vercel & Neon)

Este guia padroniza o ciclo de vida de deploy e teste integrado dos ambientes do SIGEA.

---

## 1. Execução Local Completa via Docker

Para testar a aplicação de ponta a ponta com banco PostgreSQL 16 local:

1. Copie o modelo de variáveis de ambiente e inicie o banco PostgreSQL 16 em segundo plano:
   ```bash
   cp -n infra/docker/.env.example infra/docker/.env
   podman compose -f infra/docker/docker-compose.yml up -d
   # ou: docker compose -f infra/docker/docker-compose.yml up -d
   ```
2. Acompanhe os logs do container do banco:
   - Banco (`postgres`): `podman compose -f infra/docker/docker-compose.yml logs -f postgres`
3. Inicie a API (`cd backend && ./mvnw spring-boot:run`) e a SPA (`cd frontend && npm start`) e valide os endpoints locais:
   - Frontend: `http://localhost:4200`
   - Backend API: `http://localhost:8080/api`
   - Healthcheck: `http://localhost:8080/actuator/health`
4. Encerramento do banco local:
   ```bash
   podman compose -f infra/docker/docker-compose.yml down
   ```

---

## 2. Deploy em Homologação em Nuvem

- **Banco de Dados (Neon.tech)**:
  - PostgreSQL Serverless 16.
  - Parâmetro obrigatório na connection string: `?sslmode=require`.
- **Backend (Render.com)**:
  - Manifesto IaC declarativo em `infra/deploy/render.yaml` (configurado com `rootDir: backend` e `dockerfilePath: ./Dockerfile`, utilizando `backend/Dockerfile` e `backend/.dockerignore`).
  - Build Command: `./mvnw clean package -DskipTests`
  - Start Command: `java -XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -jar target/*.jar`
  - Variáveis de ambiente:
    - `SPRING_PROFILES_ACTIVE`: `prod`
    - `SPRING_DATASOURCE_URL`: `jdbc:postgresql://<neon-host>/<db-name>?sslmode=require`
    - `SPRING_DATASOURCE_USERNAME`: `<user>`
    - `SPRING_DATASOURCE_PASSWORD`: `<password>`
    - `JWT_SECRET`: `<chave-secreta-forte-256-bits>`
- **Frontend (Vercel)**:
  - Framework Preset: Angular
  - Root Directory: `frontend`
  - Build Command: `npm run build`
  - Output Directory: `dist/frontend/browser`
  - O arquivo `frontend/vercel.json` gerencia o roteamento SPA e o proxy reverso `/api/*` para o backend no Render.
