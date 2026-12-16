# SIGEA — Frontend (Angular 18 + TailwindCSS)

SPA do SIGEA construída com Angular 18+ (Standalone Components e Signals), TailwindCSS 3.4 puro e HTML5/SVG acessível.
Projeto gerado com [Angular CLI](https://github.com/angular/angular-cli) 18.2.14. Arquitetura completa em [`../docs/guias/arquitetura.md`](../docs/guias/arquitetura.md).

> Requer **Node.js 20+/22 LTS** e npm 10. O backend deve estar em `http://localhost:8080` (o proxy de dev encaminha `/api/*` — ver `proxy.conf.json`).

## Comandos

| Comando | O que faz |
| :--- | :--- |
| `npm ci` | Instala dependências de forma determinística (use `npm install` apenas para alterar o `package-lock.json`) |
| `npm start` | `ng serve` com proxy → <http://localhost:4200> (hot reload) |
| `npm run build` | Build de produção em `dist/` |
| `npm test` | Jest (jest-preset-angular) |
| `npm test -- --coverage` | Jest com relatório de cobertura (**100% obrigatório**, relatório em `coverage/`) |
| `npm run test:watch` | Jest em modo *watch* |
| `npm run docs:build` | Gera documentação Compodoc em `documentation/` (diretório ignorado pelo Git, validado no CI) |
| `npm run docs:serve` | Serve a documentação Compodoc em <http://localhost:8081> |

## Convenções

- **Desktop-first clínico com suporte responsivo adaptativo** para notebooks (escala 125%/150%), tablets e mobile (*drawer off-canvas* abaixo de `1024px`).
- Estilização com **TailwindCSS puro + HTML5/SVG acessível** (zero CSS customizado ad-hoc).
- Tabelas: 10 registros/página, busca com debounce de 300 ms, ordenação por cabeçalho.
- Cada componente em sua pasta, com `.component.ts`, `.component.html` e `.component.spec.ts`.
- E-mails apenas `@academico.ufs.br`.
- Testes com `HttpTestingController`; **nenhum** `xit`/`xdescribe`/`skip`.

## Referências

- Guia de desenvolvimento: [`../docs/guias/desenvolvimento.md`](../docs/guias/desenvolvimento.md)
- Guia de homologação e deploy (`vercel.json`): [`../docs/guias/homologacao.md`](../docs/guias/homologacao.md)
- Coleção Bruno da API: [`../docs/api/bruno/`](../docs/api/bruno/)
