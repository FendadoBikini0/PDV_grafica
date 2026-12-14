# Arquitetura do Sistema — DigitalVX

## 1. Visão geral

O DigitalVX é uma aplicação web monolítica em camadas desenvolvida em **Java 21** com **Spring Boot 4.1.1** para apoiar a rotina operacional de uma gráfica. A arquitetura separa explicitamente interface web, roteamento HTTP, regras de negócio transacionais, acesso a dados e persistência relacional.

---

## 2. Tecnologias e responsabilidades

| Tecnologia | Responsabilidade |
|---|---|
| **Java 21** | Linguagem principal da aplicação |
| **Spring Boot 4.1.1 / Spring MVC** | Configuração, injeção de dependências e roteamento web |
| **Spring Data JPA / Hibernate 7** | Mapeamento objeto-relacional, consultas e transações |
| **PostgreSQL 16** | Banco de dados relacional da aplicação (local ou via Docker Compose) |
| **Spring Security** | Autenticação por formulário, BCrypt, CSRF e controle de acesso por perfil |
| **Thymeleaf, HTML5 e CSS3** | Renderização server-side, Ordem de Serviço imprimível e fragmentos compartilhados |
| **Lombok** | Redução de código repetitivo (getters, setters e construtores) |
| **Maven Wrapper (`mvnw`)** | Padronização de build e dependências |
| **JUnit 5, Mockito, MockMvc, H2, JaCoCo** | Testes automatizados e relatório de cobertura |
| **GitHub Actions** | Pipeline de Integração Contínua (CI) |

---

## 3. Organização em camadas (`com.example.demo`)

### `config/` — Segurança e inicialização
- `SecurityConfig`: configura `BCryptPasswordEncoder`, `DaoAuthenticationProvider`, rotas públicas (`/login`, `/css/**`, `/js/**`, `/images/**`), restrição de `/usuarios/**` ao perfil `ADMINISTRADOR` e proteção CSRF.
- `AdminInitializer`: `CommandLineRunner` que aciona o `AdminBootstrapService` quando as variáveis `ADMIN_*` estão configuradas e não existem usuários cadastrados.

### `controller/` — Controladores web (10 classes)
Recebem requisições HTTP, validam entradas de formulário, delegam regras complexas aos serviços e retornam views Thymeleaf ou redirecionamentos com flash attributes:
- `HomeController`: painel inicial e contadores gerais.
- `LoginController`: página de autenticação.
- `ClienteController`, `FuncionarioController`, `ProdutoController`, `ServicoController`: cadastros base, edições e exclusões/desativações protegidas.
- `EstoqueController`: consulta de saldos e alertas de estoque baixo/zerado.
- `PedidoController`: listagem, criação, edição (`?editar={id}`), avanço de status, entrega, exclusão e visualização da Ordem de Serviço (`/{id}/os`).
- `FinanceiroController`: indicadores mensais, lançamentos manuais, histórico recente e relatório por período.
- `UsuarioController`: cadastro e listagem de usuários (restrito a `ADMINISTRADOR`).

### `service/` — Regras de negócio transacionais
- `PedidoService`: validações de domínio, cálculo de total com desconto, transições de status, baixa atômica de estoque na entrega e estorno de estoque na exclusão de pedidos entregues.
- `MovimentacaoFinanceiraService`: validação de lançamentos manuais, indicadores do mês atual, listagem recente e consultas por período.
- `UsuarioService`, `UsuarioDetailsService` e `AdminBootstrapService`: cadastro de contas com BCrypt, carregamento de credenciais para o Spring Security e bootstrap do administrador inicial.

### `repository/` — Acesso a dados
Interfaces Spring Data JPA (`ClienteRepository`, `FuncionarioRepository`, `ProdutoRepository`, `ServicoRepository`, `PedidoRepository`, `ItemPedidoRepository`, `UsuarioRepository`, `MovimentacaoFinanceiraRepository`).

Para manter `spring.jpa.open-in-view=false` com desempenho e sem `LazyInitializationException`, consultas críticas de `PedidoRepository` utilizam `@EntityGraph` (`findAllByOrderByDataDesc` e `findComDetalhesById`) e consulta dedicada `possuiPagamentos` para evitar `MultipleBagFetchException`.

### `entity/` e `dto/`
- **Entidades:** `Pessoa`, `Cliente`, `Funcionario`, `Produto`, `Servico`, `Pedido`, `ItemPedido`, `Pagamento`, `Usuario` e `MovimentacaoFinanceira` (além dos enums `Perfil` e `TipoMovimentacao`).
- **DTOs:** `PedidoForm` (incluindo itens e desconto) e `UsuarioForm`.

### `resources/templates/` — Interface web
Templates Thymeleaf utilizando layout compartilhado em `fragments/layout.html` (`sidebar` com controle de exibição por perfil e `footer`), template dedicado de impressão `ordem-servico.html` e páginas amigáveis de erro em `templates/error/` (`403.html`, `404.html` e `500.html`).

---

## 4. Fluxo de uma requisição

```mermaid
flowchart LR
    Browser["Navegador"] --> Security["Spring Security (Login, RBAC, CSRF)"]
    Security --> Controller["Controllers (Spring MVC)"]
    Controller --> Service["Services (@Transactional)"]
    Controller --> Repo["Repositories (Spring Data JPA)"]
    Service --> Repo
    Repo --> DB[("PostgreSQL 16 / H2")]
    Controller --> View["Templates Thymeleaf"]
    View --> Browser
```

1. O navegador envia uma requisição HTTP.
2. O Spring Security valida sessão, perfil de acesso e token CSRF (em operações `POST`).
3. O controller trata os parâmetros e aciona serviços e/ou repositórios.
4. O Spring Data JPA / Hibernate executa as operações no PostgreSQL com carregamento controlado (`@EntityGraph` e `open-in-view=false`).
5. O Thymeleaf renderiza a página HTML final (ou página de erro customizada `403`/`404`/`500`).

---

## 5. Segurança e configuração

- Autenticação baseada em sessão com formulário customizado (`/login`) e logout via `POST /logout`.
- Senhas cifradas com BCrypt e credenciais de banco/admin fornecidas via variáveis de ambiente.
- `server.error.include-stacktrace=never` configurado em `application-example.properties` para não expor detalhes internos em páginas de erro.
- `.gitignore` na raiz e em `demo/` impedindo versionamento acidental de `.env` e `application.properties`.

---

## 6. Evolução prevista

Para implantação em ambiente produtivo, a arquitetura está preparada para evoluir com:
- Migrações versionadas de banco com **Flyway** (substituindo `ddl-auto=update` por `validate`).
- Containerização completa da aplicação com **Dockerfile multi-stage** e **Spring Boot Actuator** (`/actuator/health`).
- Integração automática entre `Pagamento` e `MovimentacaoFinanceira` (utilizando `origem` e `referencia_id` já modelados).
- Controle de concorrência otimista (`@Version`) no saldo de estoque de `Produto`.
