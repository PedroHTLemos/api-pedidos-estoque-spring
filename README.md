# API de Pedidos e Estoque

[![CI](https://github.com/PedroHTLemos/api-pedidos-estoque-spring/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/PedroHTLemos/api-pedidos-estoque-spring/actions/workflows/ci.yml)

Backend em Spring Boot e frontend em Angular para cadastro de empresas, fornecedores e produtos, com pedidos que dão baixa no estoque de forma consistente sob concorrência.

A interface usa a marca fictícia "Nexus Gestão". O projeto nasceu como desafio técnico de processo seletivo e foi evoluído como projeto de portfólio.

![Painel do sistema](docs/prints/02-painel.png)

> Projetos complementares: [Orkest](https://github.com/PedroHTLemos/task-manager-api) e [AsyncTask Hub](https://github.com/PedroHTLemos/async-task-hub).

## Destaques

- **Deadlock no InnoDB, corrigido pela ordem dos locks.** Na versão anterior, três dos quatro cenários de concorrência falhavam em 5 de 5 execuções, e 15 de 20 execuções falharam com deadlock (erro 1213 do MySQL). A correção foi reordenar a transação, sem retry ([decisão 2](#2-deadlock-na-criação-de-pedido)).
- **Estoque nunca vendido acima do saldo.** Em 20 pedidos disputando 10 unidades, 10 são aceitos e 10 são recusados, em 5 de 5 repetições. A baixa é um `UPDATE` condicional, e o `CHECK (estoque >= 0)` no banco impede saldo negativo ([decisão 1](#1-baixa-atômica-de-estoque)).
- **Painel sem consulta por item.** O número de statements do painel é o mesmo com 1 pedido e com 9 pedidos, medido com o Hibernate Statistics ([decisão 9](#9-painel-e-listagens-sem-consulta-por-item)).
- **Bundle inicial do front de 323,33 kB** (88,15 kB transferidos), com as telas carregadas sob demanda ([decisão 10](#10-frontend-zoneless-com-signals-e-layout-sob-demanda)).
- **120 testes no back-end e 40 no front-end, rodando no CI.** Os testes de integração usam MySQL 8.4 real via Testcontainers ([decisão 7](#7-testcontainers-com-mysql-real)).

## Stack

| Categoria | Tecnologia |
|---|---|
| Linguagem (back-end) | Java 17 |
| Framework (back-end) | Spring Boot 4.0.2 |
| Segurança | Spring Security 7.0.2, com JWT (JJWT 0.13.0) |
| Persistência | Spring Data JPA com Hibernate 7.2.1 |
| Banco de dados | MySQL 8.4 |
| Migrações | Flyway 11.14.1 |
| Documentação da API | springdoc-openapi 3.0.3 (Swagger UI) |
| Testes (back-end) | JUnit 6.0.2 e Testcontainers 2.0.3 |
| Linguagem (front-end) | TypeScript 5.9 |
| Framework (front-end) | Angular 21.1.4 |
| Interface (front-end) | Angular Material 21.1.6 |
| Testes (front-end) | Vitest 4.0.18, pelo `ng test` do Angular CLI |
| Infraestrutura local | Docker Compose v2 |
| CI | GitHub Actions |

## Sumário

- [Destaques](#destaques)
- [Stack](#stack)
- [Arquitetura](#arquitetura)
- [Ciclo de vida de um pedido](#ciclo-de-vida-de-um-pedido)
- [Funcionalidades](#funcionalidades)
- [Decisões técnicas](#decisões-técnicas)
- [Limitações conhecidas](#limitações-conhecidas)
- [Demonstração](#demonstração)
- [Como rodar](#como-rodar)
- [Configuração](#configuração)
- [Testes](#testes)
- [CI](#ci)
- [Próximos passos](#próximos-passos)
- [Licença](#licença)

## Arquitetura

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

## Ciclo de vida de um pedido

```mermaid
stateDiagram-v2
    [*] --> CONFIRMADO: criação com estoque suficiente (201)
    [*] --> Recusado: estoque insuficiente (422)
    Recusado --> [*]: nada é gravado
    CONFIRMADO --> CANCELADO: cancelamento (200, com estorno)
    CANCELADO --> CANCELADO: segundo cancelamento (409)
    CANCELADO --> [*]
```

- **Criação com estoque suficiente.** `PedidoService.criar` valida empresa, produtos, vínculos e repetições, baixa o estoque de cada item e grava o pedido já como `CONFIRMADO`. `StatusPedido` só tem `CONFIRMADO` e `CANCELADO`, então não existe pedido pendente.
- **Recusa por estoque insuficiente.** A baixa de um item sem saldo lança `RegraNegocioException`. O método é `@Transactional` e a exceção é de tempo de execução, então a transação inteira é desfeita, inclusive as baixas dos itens anteriores. A resposta é 422 com o SKU e o saldo disponível. `Recusado` não é um status: nenhuma linha de pedido é gravada.
- **Cancelamento com estorno.** O `UPDATE` condicional muda o status para `CANCELADO` só se ele ainda for `CONFIRMADO`. A transação que vence estorna cada item, em ordem de `produto_id`, e grava as movimentações `ESTORNO_CANCELAMENTO`.
- **Segundo cancelamento.** O `UPDATE` não altera nenhuma linha, mas o pedido existe. Por isso o serviço lança `ConflitoException`, que responde 409 com "Pedido já está cancelado.", sem estornar nada.

## Funcionalidades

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

## Decisões técnicas

Cada decisão segue o mesmo formato: problema, decisão, alternativa descartada (quando houve) e como foi verificada.

### 1. Baixa atômica de estoque

- **Problema:** ler o saldo, calcular e gravar no Java permite que duas transações leiam o mesmo saldo e ambas concluam a baixa.
- **Decisão:** a baixa é um único `UPDATE ... SET estoque = estoque - :qtd WHERE id = :id AND estoque >= :qtd AND ativo = true`. O banco checa a condição e trava a linha durante a operação. A migration V3 tem `CHECK (estoque >= 0)`, e o campo `estoque` da entidade é `@Column(updatable = false)`, então o JPA nunca regrava o saldo por merge. A regra de estoque fica garantida pelo banco, não por uma sequência de leituras que pode ser intercalada.
- **Como foi verificado:** `EstoqueAtomicoBancoTest.checkDoBancoDeveImpedirEstoqueNegativoMesmoComSqlDireto`, `EstoqueAtomicoBancoTest.estoqueNaoDeveSerSobrescritoPorEntidadeDesatualizadaAoAlterarOutroCampo` e `PedidoConcorrenciaTest.disputaPeloUltimoEstoqueNaoDeveVenderAlemDoDisponivel`.

### 2. Deadlock na criação de pedido

- **Problema:** na versão inicial, o pedido e os itens eram gravados antes da baixa de estoque. O `INSERT` em `item_pedido` referencia `produto` por chave estrangeira, e o InnoDB pega um lock compartilhado (S) na linha do produto para checar a FK. Em seguida, o `UPDATE` da baixa precisa de lock exclusivo (X) na mesma linha. Duas transações no mesmo produto ficam cada uma com o S que a outra precisa converter em X, e o MySQL aborta uma delas com o erro 1213 (deadlock).
- **Decisão:** a ordem da transação em `PedidoService.criar` passou a ser:
  1. validar a empresa, os produtos (existência, ativo, vínculo do fornecedor) e a ausência de produtos repetidos;
  2. baixar o estoque de cada produto em ordem crescente de `produto_id`, com o `UPDATE` condicional;
  3. gravar o pedido e os itens, com o preço copiado do produto;
  4. registrar as movimentações de saída.

  A ordem crescente faz todas as transações adquirirem locks na mesma sequência, o que impede o ciclo de espera. A baixa (`EstoqueService.baixar`) e o registro da movimentação (`registrarSaidaPedido`) ficaram em métodos separados. Não há retry: se a transação falhar por deadlock, ela falha e o erro aparece.
- **Alternativa descartada:** retry da transação para mascarar o deadlock.
- **Como foi verificado:** os quatro cenários de `PedidoConcorrenciaTest`, cada um com `@RepeatedTest(5)`: `disputaPeloUltimoEstoqueNaoDeveVenderAlemDoDisponivel`, `pedidosComOrdemCruzadaDeProdutosNaoDevemDarDeadlock`, `cancelamentoDuploDeveEstornarUmaUnicaVez` e `entradasConcorrentesComBaixasDevemManterSaldoCoerente`.

| Cenário | Antes da correção | Depois da correção |
|---|---|---|
| 20 threads disputando 10 unidades | falhou 5/5 | passou 5/5 |
| Ordem cruzada de produtos, `[A,B]` × `[B,A]` | falhou 5/5 | passou 5/5 |
| Cancelamento duplo | passou 5/5 | passou 5/5 |
| Entradas e pedidos simultâneos | falhou 5/5 | passou 5/5 |

A coluna "antes" foi reproduzida nesta revisão com o código anterior à correção (commit `5e8eb46`) e o mesmo `PedidoConcorrenciaTest`: 15 de 20 execuções falharam com deadlock (erro 1213 do MySQL). A coluna "depois" é a execução atual: 20 de 20 passando, sem deadlock.

### 3. Cancelamento com transição de status condicional

- **Problema:** dois cancelamentos simultâneos do mesmo pedido estornariam o estoque duas vezes.
- **Decisão:** o cancelamento executa um `UPDATE` equivalente a `UPDATE pedido SET status = 'CANCELADO' ... WHERE id = :id AND status = 'CONFIRMADO'`. Só uma das transações afeta a linha, e ela é a única que estorna. A outra recebe zero linhas e responde 409. A verificação de "ainda não cancelado" e a mudança de status acontecem na mesma operação atômica, sem janela entre leitura e escrita.
- **Como foi verificado:** `PedidoConcorrenciaTest.cancelamentoDuploDeveEstornarUmaUnicaVez` e `EstoqueIntegracaoTest.cancelarDuasVezesDeveRetornar409`.

### 4. Preço copiado para o item e movimentações como auditoria

- **Problema:** se o item apenas referenciasse o produto, uma mudança de preço alteraria o total de pedidos antigos. Além disso, o saldo de estoque não tem histórico.
- **Decisão:** `item_pedido` guarda `preco_unitario` e `subtotal` no momento do pedido. Cada movimentação grava `saldo_apos`, o saldo após a operação, obtido por `refresh` do produto logo após o `UPDATE`, na mesma transação. Assim o valor reflete o que a própria baixa aplicou. O pedido vira um registro fechado, e o histórico de estoque reconstitui qualquer saldo passado.
- **Como foi verificado:** `EstoqueIntegracaoTest.precoDoItemDeveSerCopiadoNoMomentoDoPedido`, `EstoqueIntegracaoTest.entradaDeveRegistrarMovimentacaoComSaldo` e `PedidoConcorrenciaTest.entradasConcorrentesComBaixasDevemManterSaldoCoerente`.

### 5. Erros no padrão ProblemDetail (RFC 9457)

- **Problema:** erros de regra de negócio, conflito, validação e framework precisavam sair em um formato único.
- **Decisão:** o `GlobalExceptionHandler` converte exceções de domínio e de framework em `ProblemDetail`, com `title`, `status`, `detail` e, na validação, a lista `erros` com campo e mensagem. Os status em uso são:

| Status | Quando |
|---|---|
| 400 | Campos inválidos, corpo ilegível, parâmetro inválido ou ordenação inexistente |
| 401 | Token ausente ou inválido, ou credenciais incorretas |
| 404 | Empresa, fornecedor, produto ou pedido não encontrado |
| 409 | Conflito com dados existentes (por exemplo, pedido já cancelado ou CPF/CNPJ duplicado) |
| 422 | Regra de negócio violada (estoque insuficiente, regra do Paraná, CEP não encontrado) |
| 503 | Serviço de CEP indisponível |

Erros não previstos respondem 500 com título "Erro interno".
- **Como foi verificado:** `AuthMockMvcTest.registroComEmailJaCadastradoDeveRetornar409ComProblemDetail`, `FornecedorControllerTest.getInexistenteDeveRetornar404ComProblemDetail`, `RegraParanaCepIntegracaoTest.servicoDeCepIndisponivelDeveRetornar503ComProblemDetail` e `EmpresaControllerTest.semTokenDeveRetornar401ComProblemDetail`.

### 6. Flyway com validação de schema no startup

- **Problema:** o banco precisava mudar só por migration, e uma divergência entre entidade e tabela precisava aparecer no startup, não em uso.
- **Decisão:** o schema é versionado em `V1`, `V2` e `V3`. O Hibernate roda com `ddl-auto=validate`: se o mapeamento das entidades divergir do banco, a aplicação não sobe.
- **Como foi verificado:** `EstoqueApplicationTests.contextLoads`, que sobe o contexto com as migrations aplicadas e a validação ativa.

### 7. Testcontainers com MySQL real

- **Problema:** o comportamento de locks, da FK e do `CHECK` precisa ser o do MySQL. Um banco de teste diferente não reproduz esses casos.
- **Decisão:** os testes de integração usam MySQL 8.4 real via Testcontainers. O container é um singleton, iniciado uma vez e exposto ao contexto por `JdbcConnectionDetails`. A anotação `@IntegrationTest` usa `@DirtiesContext(classMode = AFTER_CLASS)`, para que o contexto seja descartado ao fim de cada classe de teste. Isso também resolveu o aviso "kill self fork JVM" do Surefire, causado por um HikariPool preso no handshake durante o shutdown.
- **Alternativa descartada:** H2 em memória, porque o comportamento de locks, FK e `CHECK` precisa ser o do MySQL.
- **Como foi verificado:** `EstoqueAtomicoBancoTest.checkDoBancoDeveImpedirEstoqueNegativoMesmoComSqlDireto`, que depende do `CHECK` real do MySQL, e `PedidoConcorrenciaTest.disputaPeloUltimoEstoqueNaoDeveVenderAlemDoDisponivel`, que depende dos locks reais.

### 8. Clock injetável e ConsultaCep como interface

- **Problema:** a regra de menor de idade depende da data de hoje, e a consulta de CEP depende da rede. Sem controle sobre os dois, os testes não são determinísticos.
- **Decisão:** o `Clock` é um bean (`ClockConfig`, fuso `America/Sao_Paulo`) injetado nos services e na regra do Paraná, o que permite datas fixas nos testes. A consulta de CEP é a interface `ConsultaCep`. Na aplicação, a implementação é o `ViaCepClient`, e os testes usam um stub que responde CEPs conhecidos, inclusive erros e indisponibilidade.
- **Como foi verificado:** `RegraFornecedorMenorNoParanaTest.pessoaQueCompleta18AnosAmanhaDeveSerBloqueadaNoParana` (com `Clock.fixed`), `RegraParanaCepIntegracaoTest.cepInexistenteNaCriacaoDeEmpresaDeveRetornar422` e `ViaCepClientTest.falhaDeIoDeveSerServicoIndisponivel`.

### 9. Painel e listagens sem consulta por item

- **Problema:** carregar entidades e navegar associações gera uma consulta extra por item (N+1), e o custo cresce com o número de pedidos.
- **Decisão:** o painel e as listagens usam projeções e consultas agregadas (contagem de itens, somas por status e período) em vez de carregar entidades e navegar associações. O `default_batch_fetch_size=50` cobre os casos em que a associação ainda é carregada, e `open-in-view=false` mantém o carregamento lazy explícito na camada de serviço.
- **Como foi verificado:** `PainelSemNPlusOneTest.consultasDoPainelNaoCrescemComONumeroDePedidos` compara o número de statements preparados com 1 e com 9 pedidos, usando `Statistics.getPrepareStatementCount()`. `ListagemSemNPlusOneTest.consultasDeFornecedoresNaoCrescemComONumeroDeItens` e `ListagemSemNPlusOneTest.consultasDeEmpresasNaoCrescemComONumeroDeItens` fazem a mesma comparação nas listagens.

### 10. Frontend zoneless com signals e layout sob demanda

- **Problema:** com `provideZonelessChangeDetection()`, a tela só atualiza quando um signal muda. Uma escrita de estado fora de signals deixa a tela desatualizada. Um bug em que a tela só atualizava depois de um clique apareceu nesse modelo e foi corrigido.
- **Decisão:** a aplicação roda sem zone.js, e o estado das telas usa signals. O layout (menu e casca) e as telas são carregados sob demanda pela rota (`loadComponent`).
- **Bundle:** no build de produção, o bundle inicial tem 323,33 kB brutos e 88,15 kB transferidos.
- **Como foi verificado:** os testes `mostra os produtos carregados na requisição inicial, sem nenhum clique` (`produto.component.spec.ts`) e `mostra as empresas carregadas na requisição inicial, sem nenhum clique` (`empresa.component.spec.ts`). O tamanho do bundle foi medido com `npx ng build`.

### 11. Seeder de demonstração no profile demo

- **Problema:** o painel precisa de dados para ser demonstrado, e o seeder não pode contornar as regras de negócio.
- **Decisão:** `DadosDemoSeeder` é um `ApplicationRunner` ativo somente no profile `demo` (`@Profile("demo")`). Ele é idempotente: se já existir alguma empresa, não faz nada. Os dados passam pelos services (`ProdutoService`, `PedidoService`, `AuthService`), então respeitam as mesmas regras da API, inclusive a regra do Paraná.
- **Como foi verificado:** `DadosDemoSeederIntegracaoTest.criaOsTotaisEsperadosEOsUsuariosDeDemonstracao`, `DadosDemoSeederIntegracaoTest.segundaExecucaoNaoDuplicaNada`, `DadosDemoSeederIntegracaoTest.nenhumEstoqueFicaNegativo` e `DadosDemoSeederIntegracaoTest.regraDoParanaFoiRespeitada`.

## Limitações conhecidas

- **Mensagem de estoque insuficiente com saldo possivelmente defasado.** Quando o `UPDATE` condicional não altera nenhuma linha, `EstoqueService.baixar` relê o produto com `refresh`. Não há isolamento configurado, então o MySQL usa REPEATABLE READ, e essa leitura pode usar o snapshot aberto no início da transação. A recusa continua correta, porque vem do `UPDATE`. Só o número "disponível N" da mensagem pode sair defasado.
- **Seletores limitados a 100 registros.** Os seletores de empresa e de fornecedor (`empresa.service.ts`, `fornecedor.service.ts`) e o diálogo de pedido (`pedido-form-dialog.component.ts`) pedem no máximo `TAMANHO_MAXIMO_PAGINA`, que vale 100. Registros além disso não aparecem nesses seletores.
- **Sem deploy público.** O CI não tem job de deploy, e o repositório não tem configuração de deploy. A demonstração roda localmente.
- **Token JWT no `localStorage`.** O front guarda o token em `localStorage` (`auth.service.ts`), e qualquer script que rode na página pode lê-lo.
- **Sem logout nem revogação.** Não há endpoint de logout. O token vale até expirar, por padrão 24 horas (`JWT_EXPIRATION=86400000`).
- **Cadastro aberto.** `/auth/**` é `permitAll` no `SecurityConfig`, então qualquer pessoa pode criar um usuário e obter um token.
- **Padrões de desenvolvimento fora do compose.** Se `DB_PASSWORD` e `JWT_SECRET` não forem definidos, o `application.properties` usa valores fixos e visíveis no repositório: a senha `estoque` e um segredo de desenvolvimento. No `docker-compose.yml`, essas variáveis são obrigatórias.

## Demonstração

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

A demonstração roda localmente: o backend e o banco sobem com `docker compose up -d --build`, e o frontend com `npm start`. Não há deploy público.

## Como rodar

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

### Observações

- A porta do MySQL no host é a **3307**, para não conflitar com um MySQL local na 3306. Ela pode ser trocada pela variável `MYSQL_PORT`.
- `docker compose down` também precisa do `.env`, porque o `docker-compose.yml` exige as variáveis de senha e falha sem elas, mesmo para desligar os containers.
- O seeder só roda com o banco vazio (sem empresas) e com o profile `demo`.
- Sem `SPRING_PROFILES_ACTIVE=demo`, o sistema sobe vazio. O `.env.example` já vem com `SPRING_PROFILES_ACTIVE=demo` ativo, então a cópia padrão carrega os dados de demonstração.

## Configuração

Variáveis do `.env.example`. A coluna "Valor padrão" mostra o que vale quando a variável não é definida: o fallback do `docker-compose.yml` ou do `application.properties`. Quando a variável é obrigatória no compose, a coluna diz isso.

| Variável | Descrição | Valor padrão |
|---|---|---|
| `MYSQL_ROOT_PASSWORD` | Senha do usuário root do MySQL no container | obrigatória no compose |
| `MYSQL_PORT` | Porta do host para o MySQL do compose | `3307` |
| `DB_USERNAME` | Usuário da aplicação no banco `estoque` | obrigatória no compose; `estoque` fora dele |
| `DB_PASSWORD` | Senha da aplicação no banco | obrigatória no compose; `estoque` fora dele |
| `JWT_SECRET` | Segredo de assinatura do JWT, com mínimo de 32 caracteres | obrigatória no compose; valor de desenvolvimento fora dele |
| `JWT_EXPIRATION` | Validade do token, em milissegundos | `86400000` (24 horas) |
| `CORS_ALLOWED_ORIGINS` | Origens do front-end permitidas, separadas por vírgula | `http://localhost:4200,http://127.0.0.1:4200` |
| `JPA_SHOW_SQL` | Exibe as consultas SQL no log (`true` ou `false`) | `false` |
| `VIACEP_BASE_URL` | Base da API de CEP (comentada no `.env.example`) | `https://viacep.com.br/ws` |
| `SPRING_PROFILES_ACTIVE` | Profile do Spring; `demo` cria dados de demonstração num banco vazio | vazio no compose; `demo` no `.env.example` |

Além dessas, o profile `demo` lê `DEMO_SENHA`, que define a senha do usuário de demonstração (`demo1234` por padrão).

## Testes

### Executar a suíte

Back-end (requer Docker, porque os testes usam Testcontainers):

```bash
cd backend
./mvnw -B verify
```

Na primeira execução, o Testcontainers baixa a imagem do MySQL 8.4 e sobe o container. Na execução medida, o primeiro teste de integração (`AuthMockMvcTest`) levou cerca de 43 s, o que inclui a subida do container.

Front-end:

```bash
cd frontend
npm ci
npx ng test --watch=false
```

### Contagem por classe (back-end)

Contagem de `Tests run` do Surefire em `./mvnw -B verify`. `@RepeatedTest(5)` conta 5 execuções por método.

| Classe | Testes | O que cobre |
|---|---|---|
| `EstoqueApplicationTests` | 1 | O contexto Spring sobe com as migrations e a validação do schema |
| `AuthMockMvcTest` | 9 | Cadastro, login, 401 sem token e com token inválido, e 409 de e-mail repetido |
| `RegraFornecedorMenorNoParanaTest` | 7 | Regra do Paraná sem Spring, com `Clock` fixo |
| `EmpresaControllerTest` | 20 | CRUD de empresas, vínculos, CNPJ, filtros, paginação e ordenação |
| `FornecedorControllerTest` | 22 | CRUD de fornecedores, CPF e CNPJ, data de nascimento, filtros e paginação |
| `RegraParanaCepIntegracaoTest` | 8 | Regra do Paraná com o ViaCEP em stub, CEP inexistente e serviço de CEP indisponível |
| `ViaCepClientTest` | 5 | Cliente do ViaCEP: CEP válido, CEP não encontrado, erro 5xx e falha de I/O |
| `EstoqueIntegracaoTest` | 15 | Produtos, entradas, pedidos, preço copiado, estoque insuficiente, produto inativo e cancelamento |
| `PedidoConcorrenciaTest` | 20 | Quatro cenários de concorrência, com 5 repetições cada |
| `PedidoTudoOuNadaTest` | 2 | Segundo item sem estoque desfaz a baixa do primeiro e as movimentações |
| `EstoqueAtomicoBancoTest` | 2 | `CHECK (estoque >= 0)` e a proteção do estoque contra sobrescrita, com MySQL real |
| `PainelControllerTest` | 2 | Painel reflete cadastros, estoque crítico e pedidos com deltas exatos, e 401 sem token |
| `PainelSemNPlusOneTest` | 1 | Número de consultas do painel não cresce com o número de pedidos |
| `ListagemSemNPlusOneTest` | 2 | Número de consultas das listagens não cresce com o número de itens |
| `DadosDemoSeederIntegracaoTest` | 4 | Totais do seeder, idempotência, estoque não negativo e regra do Paraná |
| **Total** | **120** | |

### Contagem por arquivo (front-end)

Contagem do `ng test` (Vitest) em `npx ng test --watch=false`.

| Arquivo | Testes | O que cobre |
|---|---|---|
| `src/app/pipes/cep.pipe.spec.ts` | 5 | Formatação do CEP |
| `src/app/pipes/documento.pipe.spec.ts` | 6 | Formatação de CPF e CNPJ |
| `src/app/services/painel.service.spec.ts` | 1 | Consulta de `GET /painel` |
| `src/app/shared/logo/logo.component.spec.ts` | 3 | Marca, símbolo e variantes de cor |
| `src/app/shared/validadores/validadores.spec.ts` | 4 | Validação de CPF e CNPJ e mensagens de erro |
| `src/app/shared/mascara/mascara.spec.ts` | 9 | Máscaras de CPF, CNPJ e CEP durante a digitação |
| `src/app/shared/confirmacao/confirmacao.service.spec.ts` | 4 | Diálogo de confirmação |
| `src/app/components/painel/painel.component.spec.ts` | 6 | Indicadores, cores e estados da tela do painel |
| `src/app/components/empresa/empresa.component.spec.ts` | 1 | Lista de empresas carregada sem clique |
| `src/app/components/produto/produto.component.spec.ts` | 1 | Lista de produtos carregada sem clique |
| **Total** | **40** | |

### Resultado da última execução

Medido em 27/11/2026.

| Suíte | Comando | Resultado |
|---|---|---|
| Back-end | `./mvnw -B verify` | 120 testes, 0 falhas, 0 erros, BUILD SUCCESS em 1 min 41 s |
| Front-end | `npx ng test --watch=false` | 40 testes em 10 arquivos, todos passando |
| Build de produção | `npx ng build` | bundle inicial de 323,33 kB brutos e 88,15 kB transferidos |

## CI

O workflow `.github/workflows/ci.yml` roda em `push` e em `pull_request` para `main`. São dois jobs independentes.

- **Backend (Maven):** faz checkout, instala o Temurin 17 com cache do Maven e roda `./mvnw -B clean verify`, que compila e executa a suíte. Se o job falhar, envia os relatórios do Surefire como artefato.
- **Frontend (Angular):** faz checkout, instala o Node 22 com cache do npm, roda `npm ci`, `npm run build` e `npx ng test --watch=false`.

O job de back-end usa Docker, que já está disponível no runner `ubuntu-latest`, para os testes com Testcontainers.

## Próximos passos

Estas ainda não foram feitas:

- **Deploy público** com o perfil `demo`, para que o sistema possa ser visitado sem instalação.
- **Mensagem de estoque insuficiente com saldo exato.** Sob concorrência, o "disponível N" da mensagem pode sair defasado. Ver [Limitações conhecidas](#limitações-conhecidas).
- **Cache das consultas de CEP**, para reduzir chamadas ao ViaCEP e a exposição à indisponibilidade do serviço.
- **Seletores do frontend limitados a 100 registros.** Trocar por autocomplete com busca no servidor.
- **Filtros de estoque baixo e de período:** hoje a listagem de produtos filtra por nome, SKU, fornecedor e situação, e a de pedidos por empresa e status; faltam esses dois filtros no backend e na tela.
- **Vulnerabilidades apontadas pelo `npm audit`**, a serem avaliadas e corrigidas.
- **Fontes servidas pelo próprio projeto**, em vez do Google Fonts.
- **Datas dos pedidos de demonstração espalhadas no tempo**, para o painel mostrar um histórico mensal mais realista.
- **GIF curto do fluxo de pedido**, para ilustrar a criação e o cancelamento sem precisar executar o projeto.

## Licença

Distribuído sob a licença MIT. Veja [LICENSE](LICENSE).
