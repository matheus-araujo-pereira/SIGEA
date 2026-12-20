# Testes de Carga k6 — SIGEA (Aula Prática IHI-GTT)

Este diretório contém o roteiro de teste de carga com [Grafana k6](https://k6.io/) para validar a estabilidade, latência e controle de concorrência otimista do backend SIGEA sob uso simultâneo em sala de aula.

---

## 1. Cenário Simulado (`classroom-load.js`)

O script executa dois cenários paralelos parametrizados por variáveis de ambiente (**sem credenciais hardcoded**):

1. **`students_classroom` (`ramping-vus`)** — Simula uma turma de **30 discentes simultâneos** (ramp-up de 30s → platô de 2 min → ramp-down de 30s), executando exclusivamente endpoints autorizados para `STUDENT`:
   - `POST /api/auth/login` (uma vez por VU, com reuso do JWT nas iterações seguintes)
   - `GET /api/gtt/modules/catalog`, `GET /api/gtt/triggers/catalog`, `GET /api/gtt/severities/guide`
   - `GET /api/academic/classes/my-classes` e `GET /api/academic/activities?classId=...`
   - `GET /api/academic/activities/{id}` e `POST /api/academic/activities/{id}/submissions` com `isDraft: true` e `version` (tratando `HTTP 409 Conflict` como resposta esperada do bloqueio otimista e contabilizando em `sigea_draft_version_conflicts`)
   - `GET /api/academic/submissions/my-submissions`
2. **`professor_dashboard` (`constant-vus`, 1 VU)** — Simula o docente acompanhando o painel epidemiológico da turma a cada 5 segundos:
   - `POST /api/auth/login`
   - `GET /api/academic/classes/{classId}/dashboard`

### Limiares de Aceitação (Thresholds)

| Métrica | Limiar |
| :--- | :--- |
| `http_req_duration` | `p(95) < 1500ms` e `p(99) < 3000ms` |
| `http_req_failed` | `rate < 1%` (`< 0.01`, com `200` e `409` aceitos no auto-save) |
| `sigea_draft_save_duration` | `p(95) < 1200ms` e `p(99) < 2500ms` |
| `sigea_dashboard_duration` | `p(95) < 1500ms` e `p(99) < 3000ms` |
| `sigea_business_checks_passed` | `rate > 99%` |

---

## 2. Pré-requisitos

- **k6 nativo** (Fedora/Linux/macOS) ou container **Podman/Docker** (`docker.io/grafana/k6`).
- Um usuário `STUDENT` matriculado em uma turma com ao menos uma atividade aberta (prazo futuro e sem submissão definitiva prévia) e um usuário `PROFESSOR` responsável pela mesma turma.

### Variáveis de Ambiente

| Variável | Obrigatória | Padrão | Descrição |
| :--- | :---: | :--- | :--- |
| `BASE_URL` | Não | `http://localhost:8080` | URL base da API Spring Boot |
| `STUDENT_EMAIL` | **Sim** | — | E-mail `@academico.ufs.br` do discente de teste |
| `STUDENT_PASSWORD` | **Sim** | — | Senha do discente de teste |
| `PROFESSOR_EMAIL` | **Sim** | — | E-mail `@academico.ufs.br` do docente de teste |
| `PROFESSOR_PASSWORD` | **Sim** | — | Senha do docente de teste |
| `CLASS_ID` | Não | Descoberta automática | UUID da turma alvo |
| `ACTIVITY_ID` | Não | Descoberta automática | UUID da atividade alvo para auto-save |
| `MAX_STUDENTS` | Não | `30` | Pico de discentes simultâneos |
| `RAMP_UP` / `PLATEAU` / `RAMP_DOWN` | Não | `30s` / `2m` / `30s` | Duração das etapas de carga |

---

## 3. Como Executar

### Ambiente Local (PostgreSQL 16 + Spring Boot em `localhost:8080`)

```bash
k6 run \
  -e BASE_URL=http://localhost:8080 \
  -e STUDENT_EMAIL=aluno.carga@academico.ufs.br \
  -e STUDENT_PASSWORD="$SIGEA_LOAD_STUDENT_PASSWORD" \
  -e PROFESSOR_EMAIL=prof.carga@academico.ufs.br \
  -e PROFESSOR_PASSWORD="$SIGEA_LOAD_PROFESSOR_PASSWORD" \
  --summary-export=infra/load-tests/summary-local.json \
  infra/load-tests/classroom-load.js
```

### Ambiente de Homologação (Render + NeonDB)

> [!NOTE]
> Antes de executar contra o Render (plano gratuito/starter), aqueça a instância chamando `GET /actuator/health` para evitar distorção de cold start nas primeiras requisições e verifique os limites do `RateLimitFilter` configurados no ambiente.

```bash
k6 run \
  -e BASE_URL=https://sigea-api.onrender.com \
  -e STUDENT_EMAIL=aluno.carga@academico.ufs.br \
  -e STUDENT_PASSWORD="$SIGEA_LOAD_STUDENT_PASSWORD" \
  -e PROFESSOR_EMAIL=prof.carga@academico.ufs.br \
  -e PROFESSOR_PASSWORD="$SIGEA_LOAD_PROFESSOR_PASSWORD" \
  -e MAX_STUDENTS=30 \
  --summary-export=infra/load-tests/summary-homologacao.json \
  infra/load-tests/classroom-load.js
```

### Execução via Podman (sem instalar k6 localmente)

```bash
podman run --rm --network=host \
  -v "$(pwd)/infra/load-tests:/scripts:Z" \
  -e BASE_URL=http://localhost:8080 \
  -e STUDENT_EMAIL=aluno.carga@academico.ufs.br \
  -e STUDENT_PASSWORD="$SIGEA_LOAD_STUDENT_PASSWORD" \
  -e PROFESSOR_EMAIL=prof.carga@academico.ufs.br \
  -e PROFESSOR_PASSWORD="$SIGEA_LOAD_PROFESSOR_PASSWORD" \
  docker.io/grafana/k6 run \
  --summary-export=/scripts/summary-local.json \
  /scripts/classroom-load.js
```

---

## 4. Extração de Métricas para o Relatório Final (M6) e TCC

Ao usar `--summary-export=summary.json`, extraia os indicadores consolidados para tabelas do Relatório Final (Marco M6) e da monografia DCOMP/UFS:

```bash
jq '{
  total_requests: .metrics.http_reqs.values.count,
  throughput_rps: .metrics.http_reqs.values.rate,
  error_rate_pct: (.metrics.http_req_failed.values.rate * 100),
  latency_ms: {
    avg: .metrics.http_req_duration.values.avg,
    p50: .metrics.http_req_duration.values.med,
    p95: .metrics.http_req_duration.values["p(95)"],
    p99: .metrics.http_req_duration.values["p(99)"]
  },
  draft_autosave_p95_ms: .metrics.sigea_draft_save_duration.values["p(95)"],
  dashboard_p95_ms: .metrics.sigea_dashboard_duration.values["p(95)"],
  optimistic_lock_conflicts_409: (.metrics.sigea_draft_version_conflicts.values.count // 0),
  business_checks_pct: (.metrics.sigea_business_checks_passed.values.rate * 100)
}' infra/load-tests/summary-local.json
```

Recomenda-se registrar no relatório: ambiente (hardware/nuvem), quantidade de VUs (`MAX_STUDENTS`), duração do platô, latências `p50/p95/p99`, vazão (`req/s`), taxa de erro (`< 1%`) e número de conflitos otimistas `409` tratados sem perda de integridade.
