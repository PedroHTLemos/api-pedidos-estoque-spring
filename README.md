# Sistema de Gestão de Empresas e Fornecedores (Spring Boot + Angular)

Aplicação full stack para cadastro de **empresas** e **fornecedores** e do vínculo entre eles, com back-end em **Java 17 + Spring Boot** e front-end em **Angular**.

> Projeto desenvolvido como **desafio técnico** de um processo seletivo. A autenticação JWT e os testes de autenticação foram adicionados depois do desafio, como evolução do projeto.

---

## Funcionalidades implementadas

**Autenticação (JWT)**
- Cadastro de usuário com nome, e-mail único (salvo em minúsculas) e senha com hash BCrypt.
- Login que retorna um token JWT (`token`, `tipo`, `expiresIn`).
- Rotas `/empresas/**` e `/fornecedores/**` protegidas: sem token válido, a API responde 401.
- Sessão stateless, com filtro próprio que valida o header `Authorization: Bearer`.
- Front-end com telas de login e cadastro, token no `localStorage`, interceptor que envia o token e redireciona para o login em caso de 401, guard nas rotas internas e botão de logout.

**Empresas**
- CRUD completo (`/empresas`).
- Vínculo de uma empresa com vários fornecedores (relação N:N), validando se cada fornecedor informado existe.
- Consulta dos fornecedores de uma empresa: `GET /empresas/{id}/fornecedores`.
- CNPJ único (restrição no banco).

**Fornecedores**
- CRUD completo (`/fornecedores`).
- Busca por nome (parcial, sem diferenciar maiúsculas), por CPF/CNPJ ou pelos dois combinados.
- Ao excluir um fornecedor, os vínculos com empresas são removidos antes.

**Front-end**
- Telas de empresas, fornecedores e do vínculo entre eles.
- Consulta de CEP na API pública ViaCEP no cadastro de fornecedores.

**Tratamento de erros**
- `GlobalExceptionHandler` centraliza as respostas de erro da API, com uma exceção própria para regras de negócio (`RegraNegocioException`).

### Endpoints

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/auth/register` | Cadastra um usuário (público) |
| `POST` | `/auth/login` | Retorna o token JWT (público) |
| `GET` / `POST` | `/empresas` | Lista ou cadastra empresas |
| `GET` / `PUT` / `DELETE` | `/empresas/{id}` | Consulta, atualiza ou remove uma empresa |
| `GET` | `/empresas/{id}/fornecedores` | Fornecedores vinculados à empresa |
| `GET` / `POST` | `/fornecedores` | Lista ou cadastra fornecedores |
| `GET` / `PUT` / `DELETE` | `/fornecedores/{id}` | Consulta, atualiza ou remove um fornecedor |
| `GET` | `/fornecedores/buscar/nome` | Busca por nome |
| `GET` | `/fornecedores/buscar/cpfcnpj` | Busca por CPF/CNPJ |
| `GET` | `/fornecedores/buscar` | Busca por nome e CPF/CNPJ |
| `DELETE` | `/fornecedores/todos` | Remove todos os fornecedores |

As rotas de empresas e fornecedores exigem o header `Authorization: Bearer <token>`; as rotas `/auth` são públicas.

---

## Tecnologias utilizadas

| Camada | Tecnologia |
|---|---|
| Back-end | Java 17, Spring Boot, Spring Data JPA, Hibernate, Spring Security, JJWT, Bean Validation, Maven |
| Banco de dados | MySQL |
| Front-end | Angular, TypeScript, RxJS |
| Integração | ViaCEP (consultada pelo front-end) |

---

## Como executar

### Pré-requisitos
- Java 17+
- Node.js e Angular CLI
- MySQL em execução (credenciais em `backend/src/main/resources/application.properties`)

### Back-end
As variáveis `JWT_SECRET` e `JWT_EXPIRATION` (em milissegundos) configuram o token. Sem elas, são usados valores padrão de desenvolvimento.

```bash
cd backend
./mvnw spring-boot:run
```
API disponível em `http://localhost:8080`.

### Front-end
```bash
cd frontend
npm install
ng serve
```
Aplicação disponível em `http://localhost:4200`.

---

## Organização do código

```
backend/src/main/java/com/pedro/desafio/
├── auth/         # AuthController e AuthService (cadastro e login)
├── config/       # CORS, RestTemplate e Spring Security
├── dto/          # Requisições e respostas de autenticação
├── controller/   # EmpresaController, FornecedorController
├── exception/    # GlobalExceptionHandler, RegraNegocioException
├── model/        # Entidades JPA (Empresa, Fornecedor)
├── repository/   # Repositórios Spring Data
├── security/     # JwtService e filtro de autenticação
└── service/      # Regras de negócio
frontend/src/app/
├── components/   # empresa, fornecedor, empresa-fornecedor, home
├── auth/         # Guard e interceptor HTTP
├── services/     # Serviços de API, incluindo AuthService
└── layout/       # Estrutura das páginas e navbar
```

---

## Decisões técnicas

- **Arquitetura em camadas** (controller → service → repository), mantendo as regras de negócio fora dos controllers.
- **Relação N:N entre empresa e fornecedor** mapeada com JPA, com os fornecedores do vínculo carregados do banco antes de salvar, para não aceitar IDs inexistentes.
- **Exceção de negócio dedicada e handler global**, para respostas de erro padronizadas.
- **Autenticação stateless com JWT:** o token é validado a cada requisição por um filtro, sem sessão no servidor, e a API devolve 401 (e não 403) quando o token falta ou é inválido.
- **Consultas derivadas do Spring Data** (`findByNomeContainingIgnoreCase`, `findByCpfCnpj`) para as buscas, sem SQL manual.

---

## Testes

Testes de integração com MockMvc em `AuthMockMvcTest` (8 testes), além do teste de contexto do Spring:

- Cadastro com sucesso (201) e com e-mail inválido (400).
- Login com sucesso (retorna o token), com senha errada e com usuário inexistente (401).
- Acesso a `/empresas` sem token (401), com token válido (200) e com token inválido (401).

Os testes usam o MySQL local configurado em `application.properties` e rodam em transação desfeita ao final.

```bash
cd backend
./mvnw test
```

Ainda não há testes das regras de empresas e fornecedores.

---

## Melhorias futuras

- Testes dos services e endpoints de empresas e fornecedores.
- Banco em memória ou Testcontainers nos testes, sem depender do MySQL local.
- Validação de formato de CPF/CNPJ no back-end.
- Usar o `CepService` do back-end (já implementado, ainda não utilizado) para validar o CEP no servidor.
- Documentação da API com OpenAPI/Swagger.
- Variáveis de ambiente para as credenciais do banco.
