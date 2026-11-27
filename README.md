# API de Pedidos e Estoque

Backend em Spring Boot e frontend em Angular para cadastro de empresas, fornecedores e produtos, com pedidos que dão baixa no estoque de forma consistente sob concorrência.

[![CI](https://github.com/PedroHTLemos/api-pedidos-estoque-spring/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/PedroHTLemos/api-pedidos-estoque-spring/actions/workflows/ci.yml)

![Painel do sistema](docs/prints/02-painel.png)

---

## 1. Objetivo

O sistema cadastra empresas atendidas e seus fornecedores (pessoas físicas e jurídicas), vincula cada empresa aos fornecedores que a atendem, mantém um catálogo de produtos com saldo de estoque e registra pedidos que dão baixa nesse estoque. A baixa é atômica: dois pedidos simultâneos no mesmo produto não podem vender mais do que existe. É voltado a equipes de compras e operação que controlam fornecedores, estoque e pedidos.

O projeto nasceu como desafio técnico de processo seletivo e foi evoluído como projeto de portfólio.

---

## 2. Funcionalidades

**Cadastros**
- Empresas (CNPJ, nome fantasia, CEP e UF) com CRUD e vínculo N:N com fornecedores.
- Fornecedores (CPF ou CNPJ, nome, e-mail, CEP e, opcionalmente, RG e data de nascimento) com CRUD e busca por nome e por CPF/CNPJ.
- Regra do Paraná: empresa com UF PR não pode ter fornecedor pessoa física menor de 18 anos. A validação ocorre ao salvar o vínculo na empresa e ao alterar um fornecedor já vinculado a empresa do PR. A violação responde 422.
- Consulta de CEP no ViaCEP ao cadastrar ou alterar empresas e fornecedores, atrás da interface `ConsultaCep`.

**Estoque**
- Produtos com SKU único, preço e fornecedor. Todo produto é cadastrado com estoque zero; o saldo sobe por entradas registradas.
- Produtos inativos deixam de aparecer em novos pedidos.
- Movimentações de estoque (`ENTRADA`, `SAIDA_PEDIDO`, `ESTORNO_CANCELAMENTO`) funcionam como histórico de auditoria: cada linha guarda quantidade, saldo após a operação, pedido de origem quando houver, usuário e data.

**Pedidos**
- Pedido de uma empresa com um ou mais itens. Cada produto precisa pertencer a um fornecedor vinculado à empresa; produtos repetidos no mesmo pedido são recusados.
- O preço unitário é copiado do produto para o item no momento do pedido, e o subtotal e o total são calculados a partir dele. Alterações posteriores no preço do produto não mudam pedidos já feitos.
- Tudo ou nada: se um item não tem estoque, nenhum item é baixado e nada é gravado. A resposta é 422 com o SKU e o saldo disponível.
- Cancelamento com estorno: o estoque de cada item volta e as movimentações de estorno são registradas. Um pedido só pode ser cancelado uma vez; a segunda tentativa responde 409.
- Listagem paginada com filtros por empresa e status.

**Painel**
- `GET /painel` retorna empresas, fornecedores (com a contagem de pessoas físicas), produtos ativos e sem estoque, pedidos e faturamento do mês, estoque crítico e pedidos recentes.
- Dados de demonstração: no profile `demo`, um banco vazio recebe empresas, fornecedores, produtos e pedidos fictícios para exibir o painel.

**Segurança**
- Autenticação JWT stateless: o filtro valida o header `Authorization: Bearer` em cada requisição, sem sessão no servidor.
- Senhas com hash BCrypt; e-mail normalizado em minúsculas no cadastro e no login.
- Token ausente ou inválido responde 401. Erros seguem o formato ProblemDetail (RFC 9457).

**Frontend**
- Telas de login, cadastro, painel, empresas, fornecedores, vínculos, produtos e pedidos, em Angular Material.
- Rotas internas protegidas por guard; o interceptor envia o token e redireciona para o login quando a API responde 401.

---

## 3. Tecnologias

| Camada | Tecnologia | Versão |
|---|---|---|
| Linguagem (backend) | Java | 17 (`pom.xml`; CI com Temurin 17) |
| Framework (backend) | Spring Boot | 4.0.2 |
| Segurança | Spring Security | 7.0.2 |
| Autenticação | JJWT (`jjwt-api`, `jjwt-impl`, `jjwt-jackson`) | 0.13.0 |
| Persistência | Spring Data JPA / Hibernate | Hibernate 7.2.1.Final |
| Banco de dados | MySQL | 8.4 (imagem `mysql:8.4`) |
| Migrações | Flyway (`flyway-mysql`) | 11.14.1 |
| Documentação da API | springdoc-openapi (Swagger UI) | 3.0.3 |
| Testes (backend) | JUnit Jupiter | 6.0.2 |
| Testes de integração | Testcontainers (módulo MySQL) | 2.0.3 |
| Linguagem (frontend) | TypeScript | 5.9 (`~5.9.2`) |
| Framework (frontend) | Angular | 21.1.4 |
| UI (frontend) | Angular Material | 21.1.6 |
| Testes (frontend) | Vitest (com jsdom) | 4.0.18 |
| Infraestrutura local | Docker Compose | v2 (`docker-compose.yml`, sem chave `version`) |
| CI | GitHub Actions | `checkout@v7`, `setup-java@v6`, `setup-node@v7` (Node 22) |

---

## 4. Organização técnica

### Estrutura de pastas

```
backend/src/main/java/com/pedrolemos/estoque/
├── controller/    # endpoints REST (Empresa, Fornecedor, Produto, Pedido, Painel)
├── service/       # regras de negócio e transações
├── repository/    # Spring Data JPA, consultas e Specifications
├── model/         # entidades JPA
├── dto/           # requisições e respostas (records), por domínio
├── mapper/        # conversão entidade <-> DTO
├── domain/        # regras de domínio (regra do Paraná)
├── cep/           # interface ConsultaCep e cliente ViaCEP
├── auth/          # cadastro e login
├── security/      # JWT e filtro de autenticação
├── config/        # segurança, CORS, OpenAPI, Clock, cliente ViaCEP
├── exception/     # exceções de negócio e GlobalExceptionHandler (ProblemDetail)
├── validation/    # validação de CPF e CNPJ
└── demo/          # seeder de dados de demonstração (profile demo)

backend/src/main/resources/db/migration/   # V1, V2 e V3 do Flyway

frontend/src/app/
├── components/    # telas e diálogos por entidade (empresa, fornecedor, produto, pedido, painel...)
├── layout/        # estrutura com menu lateral, carregada sob demanda
├── services/      # clientes HTTP da API
├── shared/        # componentes e utilitários reutilizados (page-header, status-chip, confirmação...)
├── models/        # interfaces TypeScript dos DTOs
├── auth/          # guard e interceptor HTTP
└── pipes/         # formatação de CEP e de CPF/CNPJ
```

### Fluxo de uma requisição

```mermaid
flowchart LR
    A[Angular] -->|HTTP JSON com JWT| B[Controller]
    B --> C[Service]
    C --> D[Repository]
    D --> E[(MySQL 8.4)]
    C -->|ConsultaCep| F[ViaCepClient]
    F --> G[ViaCEP]
```

### Modelo de dados

O modelo é gerado a partir das migrations V1 a V3. A tabela `usuario` não tem chave estrangeira com as demais.

```mermaid
erDiagram
    USUARIO {
        bigint id PK
        varchar nome
        varchar email
        varchar senha
    }
    EMPRESA {
        bigint id PK
        varchar cnpj
        varchar nome_fantasia
        varchar cep
        char uf
    }
    FORNECEDOR {
        bigint id PK
        varchar nome
        varchar cpf_cnpj
        varchar rg
        date data_nascimento
        varchar email
        varchar cep
    }
    EMPRESA_FORNECEDOR {
        bigint empresa_id FK
        bigint fornecedor_id FK
    }
    PRODUTO {
        bigint id PK
        varchar sku
        varchar nome
        decimal preco
        int estoque
        boolean ativo
        bigint fornecedor_id FK
        datetime criado_em
    }
    PEDIDO {
        bigint id PK
        bigint empresa_id FK
        varchar status
        decimal total
        varchar criado_por
        datetime criado_em
        datetime cancelado_em
    }
    ITEM_PEDIDO {
        bigint id PK
        bigint pedido_id FK
        bigint produto_id FK
        int quantidade
        decimal preco_unitario
        decimal subtotal
    }
    MOVIMENTACAO_ESTOQUE {
        bigint id PK
        bigint produto_id FK
        varchar tipo
        int quantidade
        int saldo_apos
        bigint pedido_id FK
        varchar observacao
        varchar usuario
        datetime criado_em
    }

    EMPRESA ||--o{ EMPRESA_FORNECEDOR : vincula
    FORNECEDOR ||--o{ EMPRESA_FORNECEDOR : vinculado
    EMPRESA ||--o{ PEDIDO : realiza
    FORNECEDOR ||--o{ PRODUTO : fornece
    PEDIDO ||--o{ ITEM_PEDIDO : contem
    PRODUTO ||--o{ ITEM_PEDIDO : aparece
    PRODUTO ||--o{ MOVIMENTACAO_ESTOQUE : gera
    PEDIDO |o--o{ MOVIMENTACAO_ESTOQUE : origina
```

A relação N:N entre empresa e fornecedor usa a tabela `empresa_fornecedor`, com chave primária composta. Em `movimentacao_estoque`, `pedido_id` é opcional: entradas manuais não têm pedido de origem.

---

## 5. Decisões técnicas

### a) Baixa atômica de estoque

**Problema:** ler o saldo, calcular e gravar no Java permite que duas transações leiam o mesmo saldo e ambas concluam a baixa.
**Decisão:** a baixa é um único `UPDATE ... SET estoque = estoque - :qtd WHERE id = :id AND estoque >= :qtd AND ativo = true`. O banco checa a condição e trava a linha durante a operação. Há também `CHECK (estoque >= 0)` na migration V3, e o campo `estoque` da entidade é `@Column(updatable = false)`, então o JPA nunca regrava o saldo por merge.
**Por quê:** a regra de estoque fica garantida pelo banco, não por uma sequência de leituras que pode ser intercalada.

### b) Deadlock na criação de pedido

Esta foi a falha mais importante do projeto e a que mais ensinou sobre concorrência.

**Causa.** Na versão inicial, o pedido e os itens eram gravados antes da baixa de estoque. O `INSERT` em `item_pedido` referencia `produto` por chave estrangeira, e o InnoDB pega um lock compartilhado (S) na linha do produto para checar a FK. Em seguida, o `UPDATE` da baixa precisa de lock exclusivo (X) na mesma linha. Duas transações no mesmo produto ficam cada uma com o S que a outra precisa converter em X, e o MySQL aborta uma delas com o erro 1213 (deadlock).

**Como apareceu.** Escrevi primeiro o `PedidoConcorrenciaTest`, com 4 cenários, cada um repetido 5 vezes, 20 threads por execução e largada simultânea com `CountDownLatch`. Só depois corrigi o código. Antes da correção, os resultados foram:

| Cenário | Antes da correção | Depois da correção |
|---|---|---|
| 20 threads disputando 10 unidades | falhou 5/5 | passou 5/5 |
| Ordem cruzada de produtos, `[A,B]` × `[B,A]` | falhou 5/5 | passou 5/5 |
| Cancelamento duplo | passou 5/5 | passou 5/5 |
| Entradas e pedidos simultâneos | falhou 5/5 | passou 5/5 |

No total, a versão anterior gerou cerca de 420 `CannotAcquireLockException` com a mensagem "Deadlock found when trying to get lock; try restarting transaction".

**Correção.** A ordem da transação em `PedidoService.criar` passou a ser:
1. validar a empresa, os produtos (existência, ativo, vínculo do fornecedor) e a ausência de produtos repetidos;
2. baixar o estoque de cada produto em ordem crescente de `produto_id`, com o `UPDATE` condicional;
3. gravar o pedido e os itens, com o preço copiado do produto;
4. registrar as movimentações de saída.

A ordem crescente faz todas as transações adquirirem locks na mesma sequência, o que impede o ciclo de espera. A baixa (`EstoqueService.baixar`) e o registro da movimentação (`registrarSaidaPedido`) ficaram em métodos separados.

**Depois.** `PedidoConcorrenciaTest`: 20 de 20 execuções passando, sem deadlock. Não usei retry para mascarar o problema: se a transação falhar por deadlock, ela falha e o erro aparece.

### c) Cancelamento com transição de status condicional

**Problema:** dois cancelamentos simultâneos do mesmo pedido estornariam o estoque duas vezes.
**Decisão:** o cancelamento executa `UPDATE pedido SET status = 'CANCELADO' ... WHERE id = :id AND status = 'CONFIRMADO'`. Só uma das transações afeta a linha; a outra recebe zero linhas e responde 409. O estorno só acontece na transação que venceu.
**Por quê:** a verificação de "ainda não cancelado" e a mudança de status acontecem na mesma operação atômica, sem janela entre leitura e escrita.

### d) Preço copiado para o item e movimentações como auditoria

**Problema:** se o item apenas referenciasse o produto, uma mudança de preço alteraria o total de pedidos antigos. Além disso, o saldo de estoque não tem histórico.
**Decisão:** `item_pedido` guarda `preco_unitario` e `subtotal` no momento do pedido. Cada movimentação grava `saldo_apos`, o saldo após a operação, obtido por `refresh` do produto logo após o `UPDATE`, na mesma transação, de modo que reflete o valor que a própria baixa aplicou.
**Por quê:** o pedido vira um registro fechado, e o histórico de estoque reconstitui qualquer saldo passado.

### e) Erros no padrão ProblemDetail (RFC 9457)

**Decisão:** o `GlobalExceptionHandler` converte exceções de domínio e de framework em `ProblemDetail`, com `title`, `status`, `detail` e, na validação, a lista `erros` com campo e mensagem. Os status em uso são:

| Status | Quando |
|---|---|
| 400 | Campos inválidos, corpo ilegível, parâmetro inválido ou ordenação inexistente |
| 401 | Token ausente ou inválido, ou credenciais incorretas |
| 404 | Empresa, fornecedor, produto ou pedido não encontrado |
| 409 | Conflito com dados existentes (por exemplo, pedido já cancelado ou CPF/CNPJ duplicado) |
| 422 | Regra de negócio violada (estoque insuficiente, regra do Paraná, CEP não encontrado) |
| 503 | Serviço de CEP indisponível |

Erros não previstos respondem 500 com título "Erro interno".

### f) Flyway com `ddl-auto=validate`

**Decisão:** o schema é versionado em `V1`, `V2` e `V3`. O Hibernate roda com `ddl-auto=validate`: se o mapeamento das entidades divergir do banco, a aplicação não sobe.
**Por quê:** o banco muda só por migration, e divergências entre entidade e tabela aparecem no startup, não em produção.

### g) Testcontainers com MySQL real

**Decisão:** os testes de integração usam MySQL 8.4 real via Testcontainers, sem H2, porque o comportamento de locks, da FK e do `CHECK` precisa ser o do MySQL. O container é um singleton, iniciado uma vez e exposto ao contexto por `JdbcConnectionDetails`. A anotação `@IntegrationTest` usa `@DirtiesContext(classMode = AFTER_CLASS)`, para que o contexto seja descartado ao fim de cada classe de teste.

**Problema de build.** O Surefire exibia o aviso "kill self fork JVM": o HikariPool ficava preso no handshake com o MySQL durante o shutdown. Foi resolvido com o container singleton e o `@DirtiesContext` por classe, descritos acima.

### h) Clock injetável e ConsultaCep como interface

**Decisão:** o `Clock` é um bean (`ClockConfig`, fuso `America/Sao_Paulo`) injetado nos services e na regra do Paraná, o que permite testes com data fixa. A consulta de CEP é a interface `ConsultaCep`; em produção, a implementação é o `ViaCepClient`, e os testes usam um stub que responde CEPs conhecidos, inclusive erros e indisponibilidade.
**Por quê:** os testes ficam determinísticos e não dependem de rede nem da data real.

### i) Painel e listagens sem N+1

**Decisão:** o painel e as listagens usam projeções e consultas agregadas (contagem de itens, somas por status e período) em vez de carregar entidades e navegar associações. O `default_batch_fetch_size=50` cobre os casos em que a associação ainda é carregada. `open-in-view=false` mantém o carregamento lazy explícito na camada de serviço.
**Testes:** `PainelSemNPlusOneTest` e `ListagemSemNPlusOneTest` medem o número de statements preparados com o Hibernate `Statistics` (`getPrepareStatementCount`) e comparam esse número entre cenários de tamanhos diferentes.

### j) Frontend: Angular zoneless com signals e layout sob demanda

**Decisão:** a aplicação roda com `provideZonelessChangeDetection()`, e o estado das telas usa signals. Sem zone.js, a tela só atualiza quando um signal muda, então é preciso que as escritas de estado passem por signals. Um bug em que a tela só atualizava depois de um clique apareceu nesse modelo e foi corrigido. Os testes `produto.component.spec.ts` e `empresa.component.spec.ts` cobrem o caso ("mostra ... carregados na requisição inicial, sem nenhum clique").
**Bundle:** o layout (menu e casca) e as telas são carregados sob demanda pela rota, o que reduziu o bundle inicial de cerca de 621 kB para cerca de 323 kB (323,33 kB brutos, 88,15 kB transferidos). O valor de 621 kB foi medido antes do carregamento sob demanda do layout.

### k) Seeder de demonstração no profile demo

**Decisão:** `DadosDemoSeeder` é um `ApplicationRunner` ativo somente no profile `demo`. Ele é idempotente: se já existir alguma empresa, não faz nada. Os dados passam pelos services (`ProdutoService`, `PedidoService`, `AuthService`), então respeitam as mesmas regras de negócio da API, inclusive a regra do Paraná. Os testes comuns não sobem esse profile, e o seeder tem testes próprios (`DadosDemoSeederIntegracaoTest`).

---

## 6. Demonstração

Os prints foram tirados em 1440x900 (e 390x844 no mobile) com os dados fictícios do profile `demo`. O painel está no topo deste README.

**Login.** Tela de entrada, sem dados.

![Login](docs/prints/01-login.png)

**Produtos.** Listagem com situação, estoque e fornecedor de cada item.

![Produtos](docs/prints/03-produtos.png)

**Novo produto.** Diálogo preenchido e fechado sem salvar.

![Novo produto](docs/prints/04-produto-novo-dialogo.png)

**Pedidos.** Histórico com status confirmado ou cancelado.

![Pedidos](docs/prints/05-pedidos.png)

**Novo pedido.** Empresa escolhida e dois itens, com o total estimado. O preço final é confirmado pelo servidor.

![Novo pedido](docs/prints/06-pedido-novo-dialogo.png)

**Empresas.** Cadastro com UF e quantidade de fornecedores vinculados.

![Empresas](docs/prints/07-empresas.png)

**Regra do Paraná.** Tentativa de vincular um fornecedor pessoa física menor de idade a uma empresa do PR. O servidor recusa e a mensagem aparece no rodapé. Nada foi salvo.

![Regra do Paraná](docs/prints/08-regra-parana.png)

**Documentação da API.** Swagger UI gerado pelo springdoc, com os endpoints por grupo.

![Swagger](docs/prints/09-swagger.png)

**Painel no mobile.** Layout em 390 px, com o menu fechado.

![Painel mobile](docs/prints/10-painel-mobile.png)

### Exemplos reais de API

Respostas capturadas contra a API em execução local, com o profile `demo`. Os valores de token foram abreviados e as listas, cortadas com "...".

**Login (`POST /auth/login`)**

```http
POST /auth/login
{"email": "demo@example.com", "senha": "demo1234"}
```

```json
{
  "token": "eyJhbGciOiJIUzM4NCJ9...",
  "tipo": "Bearer",
  "expiresIn": 86400
}
```

**Painel (`GET /painel`)**

```json
{
  "empresas": 6,
  "fornecedores": { "total": 12, "pessoasFisicas": 5 },
  "produtos": { "ativos": 28, "semEstoque": 7 },
  "pedidosNoMes": { "quantidade": 13, "faturado": 11986.36 },
  "estoqueCritico": [
    { "id": 22, "sku": "PRD-0022", "nome": "Álcool em gel 70% 500 ml", "fornecedor": "Limpeza Total Comércio Ltda", "estoque": 0 },
    { "id": 17, "sku": "PRD-0017", "nome": "Armário de aço 2 portas", "fornecedor": "Móveis Pinheiros ME", "estoque": 0 },
    "..."
  ],
  "pedidosRecentes": [
    { "id": 15, "empresa": "Mineira Ferragens e Ferramentas", "quantidadeItens": 5, "total": 461.6, "status": "CONFIRMADO", "criadoEm": "2026-11-27T17:31:50.166843" },
    { "id": 14, "empresa": "Pampa Papelaria e Suprimentos", "quantidadeItens": 1, "total": 22.8, "status": "CONFIRMADO", "criadoEm": "2026-11-27T17:31:50.130730" },
    "..."
  ]
}
```

**Criação de pedido com sucesso (`POST /pedidos`, 201)**

```http
POST /pedidos
{"empresaId": 4, "itens": [{"produtoId": 5, "quantidade": 2}]}
```

```json
{
  "id": 16,
  "empresa": { "id": 4, "nomeFantasia": "Horizonte Informática" },
  "status": "CONFIRMADO",
  "total": 69.0,
  "criadoPor": "demo@example.com",
  "criadoEm": "2026-11-27T17:35:49.063595095",
  "canceladoEm": null,
  "itens": [
    {
      "produtoId": 5,
      "sku": "PRD-0005",
      "nome": "Cabo HDMI 2 metros",
      "precoUnitario": 34.5,
      "quantidade": 2,
      "subtotal": 69.0
    }
  ]
}
```

**Estoque insuficiente (`POST /pedidos`, 422)**

O produto `PRD-0015` tem 7 unidades. O pedido pede 50, e nenhum item é gravado.

```json
{
  "detail": "Estoque insuficiente para o produto SKU PRD-0015 (disponível 7, solicitado 50).",
  "instance": "/pedidos",
  "status": 422,
  "title": "Regra de negócio violada"
}
```

**Cancelamento duplicado (`POST /pedidos/16/cancelamento`, segunda chamada, 409)**

A primeira chamada responde 200 e estorna o estoque. A segunda responde:

```json
{
  "detail": "Pedido já está cancelado.",
  "instance": "/pedidos/16/cancelamento",
  "status": 409,
  "title": "Conflito com dados existentes"
}
```

### Resultados de teste

Medidos em 27/11/2026 com os comandos da seção 7.

| Suíte | Comando | Resultado |
|---|---|---|
| Backend | `./mvnw -B verify` | 120 testes, 0 falhas, 0 erros (BUILD SUCCESS, 2 min) |
| Frontend | `npx ng test --watch=false` | 40 testes em 10 arquivos, todos passando |

O CI roda essas duas suítes e o build do frontend a cada push e pull request para `main`: [workflow no GitHub](https://github.com/PedroHTLemos/api-pedidos-estoque-spring/actions/workflows/ci.yml).

Não há deploy público. A demonstração roda localmente: o backend e o banco sobem com `docker compose up -d --build`, e o frontend com `npm start`.

---

## 7. Execução

### Pré-requisitos

- **Docker** com Compose v2. É o único requisito para executar o backend e o banco.
- **Node 22** e **Java 17**: necessários apenas para desenvolvimento do frontend e para rodar os testes do backend fora do Docker.

### Passos

```bash
cp .env.example .env
# edite o .env: MYSQL_ROOT_PASSWORD, DB_PASSWORD e JWT_SECRET (mínimo de 32 caracteres)

docker compose up -d --build

cd frontend
npm ci
npm start
```

### Endereços e credencial de demonstração

| Serviço | URL |
|---|---|
| Frontend | http://localhost:4200 |
| API | http://localhost:8080 |
| Swagger UI | http://localhost:8080/swagger-ui.html (redireciona para `/swagger-ui/index.html`) |

Credencial de demonstração: `demo@example.com` / `demo1234`.

### Zerar os dados

```bash
docker compose down -v
```

Isso remove o volume do MySQL. Na próxima subida, com o profile `demo`, o seeder recria os dados de demonstração.

### Rodar os testes

```bash
# backend (requer Docker, pois os testes usam Testcontainers)
cd backend
./mvnw -B verify

# frontend
cd frontend
npx ng test --watch=false
```

### Observações

- A porta do MySQL no host é a **3307**, para não conflitar com um MySQL local na 3306. Ela pode ser trocada pela variável `MYSQL_PORT`.
- `docker compose down` também precisa do `.env`, porque o `docker-compose.yml` exige as variáveis de senha e falha sem elas, mesmo para desligar os containers.
- O seeder só roda com o banco vazio (sem empresas) e com o profile `demo`.
- Sem `SPRING_PROFILES_ACTIVE=demo`, o sistema sobe vazio. O `.env.example` já vem com `SPRING_PROFILES_ACTIVE=demo` ativo, então a cópia padrão carrega os dados de demonstração.

---

## 8. Melhorias futuras

- **Deploy público** com o perfil `demo`, para que o sistema possa ser visitado sem instalação.
- **Mensagem de estoque insuficiente com saldo exato.** Sob concorrência, o "disponível N" da mensagem pode sair defasado. Com o `UPDATE` sem linhas afetadas, a leitura do saldo usa o snapshot do `REPEATABLE READ`, que pode ser anterior ao commit concorrente. O `saldoApos` das movimentações não é afetado, pois vem do próprio `UPDATE`.
- **Cache das consultas de CEP**, para reduzir chamadas ao ViaCEP e a exposição à indisponibilidade do serviço.
- **Seletores do frontend limitados a 100 registros.** Trocar por autocomplete com busca no servidor.
- **Filtros de estoque baixo e de período:** hoje a listagem de produtos filtra por nome, SKU, fornecedor e situação, e a de pedidos por empresa e status; faltam esses dois filtros no backend e na tela.
- **Vulnerabilidades apontadas pelo `npm audit`**, a serem avaliadas e corrigidas.
- **Fontes servidas pelo próprio projeto**, em vez do Google Fonts.
- **Datas dos pedidos de demonstração espalhadas no tempo**, para o painel mostrar um histórico mensal mais realista.
- **GIF curto do fluxo de pedido**, para ilustrar a criação e o cancelamento sem precisar executar o projeto.
