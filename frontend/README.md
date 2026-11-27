# Frontend

Aplicação Angular 21 (zoneless, com signals e Angular Material) que consome a API de pedidos e estoque.

Estrutura de `src/app`:

- `components/`: telas e diálogos por entidade (empresa, fornecedor, vínculos, produto, pedido, painel, login e cadastro).
- `layout/`: casca com menu lateral, carregada sob demanda.
- `services/`: clientes HTTP da API.
- `shared/`: componentes e utilitários reutilizados.
- `models/`: interfaces TypeScript dos DTOs.
- `auth/`: guard das rotas internas e interceptor HTTP.
- `pipes/`: formatação de CEP e de CPF/CNPJ.

## Comandos

Execute dentro da pasta `frontend/`:

```bash
npm ci                      # instala as dependências a partir do package-lock.json
npm start                   # servidor de desenvolvimento em http://localhost:4200
npm run build               # build de produção em dist/
npx ng test --watch=false   # executa a suíte de testes uma vez
```

A aplicação espera a API em `http://localhost:8080`.

Para subir o sistema completo (banco, API e frontend), veja o [README da raiz](../README.md).
