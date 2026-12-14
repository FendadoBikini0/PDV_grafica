# DigitalVX — Sistema de Ponto de Venda (PDV) para Gráfica

Sistema web acadêmico desenvolvido em **Java 21** e **Spring Boot** para apoiar a gestão operacional de uma gráfica, reunindo cadastros, pedidos com emissão de Ordem de Serviço (OS), controle de estoque, autenticação por perfil e controle financeiro em uma única aplicação.

---

## Funcionalidades

- **Painel inicial (`/`):** visão geral com indicadores em tempo real (clientes, produtos ativos, serviços e pedidos realizados).
- **Clientes (`/clientes`):** cadastro, edição, consulta, validação de e-mail e exclusão protegida contra registros vinculados.
- **Funcionários (`/funcionarios`):** cadastro, edição, consulta com busca rápida e exclusão protegida contra vínculos com usuários ou pedidos.
- **Produtos (`/produtos`):** cadastro, edição, código único entre ativos e desativação lógica (`ativo = false`), impedindo desativar produtos em pedidos ainda não entregues.
- **Estoque (`/estoque`):** acompanhamento das quantidades disponíveis com classificação distinta entre **Disponível**, **Estoque baixo** (1 a 5 unidades) e **Sem estoque** (0).
- **Serviços (`/servicos`):** cadastro, edição e consulta de serviços oferecidos pela gráfica (sem vínculo de estoque).
- **Pedidos e Ordem de Serviço (`/pedidos` e `/pedidos/{id}/os`):**
  - Registro de pedidos mistos contendo produtos e/ou serviços, com preços obtidos diretamente do cadastro e suporte a **desconto validado** (`0 <= desconto <= subtotal`).
  - Emissão automática de **Ordem de Serviço (OS)** formatada para impressão/PDF (`/pedidos/{id}/os`).
  - Fluxo de produção: `ABERTO` → `EM PRODUÇÃO` → `PRONTO` → `ENTREGUE`.
  - **Baixa de estoque na entrega:** validada atomicamente antes de debitar; itens de serviço não afetam o estoque.
  - **Edição protegida:** permitida para pedidos ainda não entregues e sem pagamentos vinculados.
  - **Exclusão com estorno automático:** pedidos sem pagamentos vinculados podem ser excluídos; quando já entregues, o sistema devolve automaticamente os produtos ao estoque.
- **Usuários e segurança (`/usuarios` e `/login`):** autenticação por formulário, senhas com hash **BCrypt**, proteção **CSRF**, páginas amigáveis de erro (`403`, `404` e `500`) e controle de acesso por perfil (`ADMINISTRADOR` e `ATENDENTE`, sendo `/usuarios` restrito a `ADMINISTRADOR`).
- **Financeiro (`/financeiro`):** registro manual de entradas e saídas, indicadores consolidados do **mês atual** (entradas, saídas e saldo), histórico das **10 movimentações mais recentes** e relatório filtrado por período com totais do intervalo.

---

## Tecnologias

- **Backend:** Java 21, Spring Boot 4.1.1, Spring MVC, Spring Data JPA, Hibernate 7, Spring Security, Lombok
- **Frontend:** Thymeleaf (com fragmentos reutilizáveis e `thymeleaf-extras-springsecurity6`), HTML5, CSS3
- **Banco de dados:** PostgreSQL 16 (aplicação) e H2 em memória (testes automatizados)
- **Qualidade e build:** Maven Wrapper (`mvnw` / `mvnw.cmd`), JUnit 5, Mockito, Spring Boot Test, MockMvc, Spring Security Test, JaCoCo
- **Infraestrutura e CI:** Docker Compose e GitHub Actions

---

## Estrutura do projeto

O código-fonte da aplicação está em `demo/` e a documentação técnica em `docs/`.

```text
PDV_grafica/
├── .github/workflows/ci.yml   # Pipeline de CI (build + testes + relatório JaCoCo)
├── .env.example               # Exemplo de variáveis de ambiente
├── .gitignore                 # Proteção contra versionamento de .env e arquivos locais
├── docker-compose.yml         # PostgreSQL 16 pronto para desenvolvimento local
├── docs/                      # Requisitos, arquitetura, modelagem, histórico e diagramas UML
└── demo/
    ├── src/
    │   ├── main/
    │   │   ├── java/com/example/demo/
    │   │   │   ├── config/        # Spring Security e bootstrap do administrador
    │   │   │   ├── controller/    # Controladores web (Spring MVC)
    │   │   │   ├── dto/           # Objetos de formulário (PedidoForm, UsuarioForm)
    │   │   │   ├── entity/        # Entidades JPA e enums do domínio
    │   │   │   ├── repository/    # Repositórios Spring Data JPA e @EntityGraph
    │   │   │   └── service/       # Regras de negócio transacionais
    │   │   └── resources/
    │   │       ├── static/css/    # Folha de estilos da aplicação
    │   │       ├── templates/     # Páginas Thymeleaf, OS, fragmentos e páginas de erro (403/404/500)
    │   │       └── application-example.properties
    │   └── test/                  # 93 testes (unitários, repositório, segurança e integração web)
    ├── mvnw
    ├── mvnw.cmd
    └── pom.xml
```

---

## Pré-requisitos

- **JDK 21+** instalado.
- **Docker** (recomendado, via `docker-compose.yml`) **ou** **PostgreSQL** instalado localmente.
- *(Não é necessário instalar Maven — o projeto inclui Maven Wrapper.)*

---

## Configuração e execução

### 1. Clonar o repositório

```bash
git clone https://github.com/FendadoBikini0/PDV_grafica.git
cd PDV_grafica
```

### 2. Subir o banco de dados PostgreSQL

#### Opção A — Docker Compose (recomendado)

Na raiz do repositório (`PDV_grafica`), execute:

```bash
docker compose up -d
```

Sobe um PostgreSQL 16 na porta `5433` com o banco `digitalvx` criado e volume persistente (`digitalvx_pgdata`).

#### Opção B — PostgreSQL instalado localmente

Inicie o serviço do PostgreSQL, crie o banco `digitalvx` (`CREATE DATABASE digitalvx;`) e ajuste a variável `DB_URL` para a porta configurada (normalmente `5432`).

### 3. Criar o arquivo `application.properties`

```powershell
# Windows (PowerShell)
Copy-Item demo\src\main\resources\application-example.properties demo\src\main\resources\application.properties
```

```bash
# Linux / macOS
cp demo/src/main/resources/application-example.properties demo/src/main/resources/application.properties
```

### 4. Configurar variáveis de ambiente

Defina as variáveis no terminal/IDE (ou diretamente no `application.properties` local, que é ignorado pelo Git). Veja o modelo em `.env.example`:

| Variável | Finalidade | Valor padrão |
|---|---|---|
| `DB_URL` | URL JDBC do PostgreSQL | `jdbc:postgresql://localhost:5433/digitalvx` |
| `DB_USERNAME` | Usuário do banco | `postgres` |
| `DB_PASSWORD` | Senha do banco | **Obrigatória** (no Docker padrão: `postgres`) |
| `JPA_DDL_AUTO` | Estratégia de schema do Hibernate | `update` |
| `ADMIN_LOGIN` | Login do administrador inicial | Sem padrão (obrigatória no 1º acesso) |
| `ADMIN_PASSWORD` | Senha do administrador inicial | Sem padrão (obrigatória no 1º acesso) |
| `ADMIN_NOME` | Nome do funcionário administrador | Sem padrão (obrigatória no 1º acesso) |
| `ADMIN_EMAIL` | E-mail do administrador inicial | Sem padrão (obrigatória no 1º acesso) |

> **Primeiro acesso:** o `AdminInitializer` cria o primeiro usuário `ADMINISTRADOR` (com senha em hash BCrypt) quando as 4 variáveis `ADMIN_*` estão preenchidas e ainda não há usuários cadastrados.
>
> **Segurança:** nunca versione `application.properties` ou `.env` contendo credenciais reais.

### 5. Iniciar a aplicação

```powershell
# Windows (PowerShell / CMD)
cd demo
.\mvnw.cmd spring-boot:run
```

```bash
# Linux / macOS
cd demo
./mvnw spring-boot:run
```

Acesse **http://localhost:8080** e faça login com o administrador configurado.

---

## Testes automatizados e cobertura

Os testes utilizam banco **H2 em memória** (perfil `test`) e **não exigem PostgreSQL rodando**:

```powershell
# Windows (PowerShell / CMD)
cd demo
.\mvnw.cmd test
```

```bash
# Linux / macOS
cd demo
./mvnw test
```

A suíte executa testes unitários (serviços e controllers), de repositórios e de integração web/segurança (`MockMvc`, CSRF, perfis e renderização com `spring.jpa.open-in-view=false`). Ao final, o relatório **JaCoCo** é gerado em:

```text
demo/target/site/jacoco/index.html
```

---

## Documentação complementar

- [Requisitos do sistema](docs/requisitos.md)
- [Arquitetura do sistema](docs/arquitetura.md)
- [Modelo de dados](docs/modelagem-dados.md)
- [Histórico de desenvolvimento](docs/historico-desenvolvimento.md)
- [Diagrama de casos de uso (PlantUML)](docs/diagrama-casos-uso.puml)
- [Diagrama de classes (PlantUML)](docs/diagrama-classes.puml)

---

## Regras de negócio principais

- Cada pedido possui número único, ao menos um item válido e quantidade positiva por item.
- O preço unitário de cada item é obtido do cadastro de produto/serviço no servidor e gravado em `ItemPedido`, preservando o histórico de vendas.
- O desconto do pedido não pode ser negativo nem superior ao subtotal (`total = subtotal - desconto`).
- Os pedidos percorrem a sequência `ABERTO` → `EM PRODUÇÃO` → `PRONTO` → `ENTREGUE`.
- A entrega só ocorre a partir de `PRONTO`, com validação prévia de saldo e baixa atômica do estoque dos produtos (serviços não afetam o estoque).
- Pedidos entregues ou com pagamentos vinculados não podem ser editados; a exclusão de um pedido entregue sem pagamentos estorna automaticamente os produtos ao estoque.
- Os indicadores principais do módulo financeiro consolidam o **mês atual**, enquanto o relatório por período calcula os totais do intervalo informado.
- As movimentações financeiras são registradas manualmente nesta versão.

---

## Observações de implantação

- O sistema utiliza `spring.jpa.hibernate.ddl-auto=update` para agilidade acadêmica; em ambiente de produção recomenda-se adotar migrações versionadas (ex.: Flyway), HTTPS/TLS, backup automatizado e observabilidade (ex.: Spring Boot Actuator).
- Consulte [LICENSE](LICENSE) para detalhes da licença MIT.
