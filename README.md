# DigitalVX — Sistema de Ponto de Venda (PDV)

Sistema web acadêmico desenvolvido para apoiar a rotina de uma gráfica, reunindo cadastros, acompanhamento de pedidos, controle de estoque e registro financeiro em uma única aplicação.

## Funcionalidades

- **Painel inicial:** visão geral e indicadores da operação (clientes, produtos ativos, serviços e pedidos realizados).
- **Clientes:** cadastro, edição, consulta e exclusão protegida de clientes.
- **Funcionários:** cadastro, edição, consulta e exclusão protegida de funcionários.
- **Produtos:** cadastro, edição e desativação lógica de produtos físicos, com código, preço e quantidade em estoque.
- **Estoque:** acompanhamento das quantidades disponíveis e identificação distinta de produtos com estoque baixo (1 a 5 unidades) ou sem estoque (0).
- **Serviços:** cadastro, edição e consulta de serviços oferecidos.
- **Pedidos e vendas:** criação e acompanhamento de pedidos que podem conter produtos e/ou serviços.
- **Fluxo de pedidos:** `ABERTO` → `EM PRODUÇÃO` → `PRONTO` → `ENTREGUE`.
- **Baixa de estoque:** os produtos do pedido têm o estoque atualizado quando o pedido é marcado como entregue; serviços não afetam o estoque. O sistema valida a disponibilidade antes da baixa.
- **Usuários e autenticação:** login, senha armazenada com hash BCrypt, proteção CSRF e controle de acesso por perfil. A área de usuários é restrita ao perfil `ADMINISTRADOR`.
- **Financeiro:** registro manual de entradas e saídas, indicadores gerais, histórico das 10 movimentações mais recentes e relatório filtrado por período com totais de entradas, saídas e saldo.

## Tecnologias

- Java 21
- Spring Boot 4.1.1
- Spring MVC / Spring Web
- Spring Data JPA e Hibernate
- Spring Security
- Thymeleaf (com fragmentos reutilizáveis e `thymeleaf-extras-springsecurity6`)
- PostgreSQL
- Maven Wrapper (`mvnw` / `mvnw.cmd`)
- JUnit 5 / Spring Boot Test / Spring Security Test / MockMvc
- JaCoCo (relatório de cobertura de testes)
- H2 para testes
- Docker Compose (PostgreSQL local opcional)
- GitHub Actions (CI)

## Estrutura do projeto

O código da aplicação está na pasta `demo/` e a documentação complementar está em `docs/`.

```text
PDV_grafica/
├── .github/workflows/ci.yml  # Pipeline de CI (build + testes + JaCoCo)
├── .env.example              # Exemplo de variáveis de ambiente
├── docker-compose.yml        # PostgreSQL pronto para desenvolvimento local
├── docs/                     # Requisitos, arquitetura, modelagem e diagramas
└── demo/
    ├── src/
    │   ├── main/
    │   │   ├── java/com/example/demo/
    │   │   │   ├── config/       # Segurança e inicialização do administrador
    │   │   │   ├── controller/   # Controladores web
    │   │   │   ├── dto/          # Objetos de formulário
    │   │   │   ├── entity/       # Entidades do domínio
    │   │   │   ├── repository/   # Acesso a dados
    │   │   │   └── service/      # Regras de negócio
    │   │   └── resources/
    │   │       ├── static/css/   # Estilos
    │   │       ├── templates/    # Páginas Thymeleaf, fragmentos e páginas de erro
    │   │       └── application-example.properties
    │   └── test/                 # Testes unitários, de repositório e de integração/segurança
    ├── mvnw
    ├── mvnw.cmd
    └── pom.xml
```

## Requisitos para executar

- JDK 21+ instalado.
- PostgreSQL instalado e em execução (ou Docker para subir via `docker-compose.yml`).
- Arquivo `demo/src/main/resources/application.properties` criado a partir de `application-example.properties`.
- Variáveis de ambiente configuradas conforme a seção abaixo.

## Configuração do banco de dados

Copie o arquivo de exemplo antes da primeira execução:

```powershell
# Windows (PowerShell)
Copy-Item demo\src\main\resources\application-example.properties demo\src\main\resources\application.properties
```

```bash
# Linux / macOS
cp demo/src/main/resources/application-example.properties demo/src/main/resources/application.properties
```

O `application-example.properties` lê as seguintes variáveis de ambiente (veja também `.env.example`):

| Variável | Finalidade | Valor padrão |
|---|---|---|
| `DB_URL` | URL JDBC do PostgreSQL | `jdbc:postgresql://localhost:5433/digitalvx` |
| `DB_USERNAME` | Usuário do banco | `postgres` |
| `DB_PASSWORD` | Senha do banco | Sem valor padrão; deve ser configurada |
| `JPA_DDL_AUTO` | Estratégia de schema do Hibernate | `update` |

### Subindo PostgreSQL com Docker (opcional)

Na raiz do repositório (`PDV_grafica`), execute:

```bash
docker compose up -d
```

Isso sobe um PostgreSQL 16 na porta `5433` com o banco `digitalvx` já criado.

> Não coloque senhas reais no Git nem versione `application.properties` ou `.env` contendo credenciais.

## Primeiro acesso: administrador

Na inicialização, o projeto cria o primeiro usuário administrador quando as quatro variáveis abaixo estiverem preenchidas e ainda não houver usuários cadastrados:

- `ADMIN_LOGIN`
- `ADMIN_PASSWORD`
- `ADMIN_NOME`
- `ADMIN_EMAIL`

A senha é armazenada com hash BCrypt. O inicializador não cria outro administrador quando já existe pelo menos um usuário cadastrado.

## Executar a aplicação

### Windows (PowerShell)

Na pasta `PDV_grafica/demo`, execute:

```powershell
.\mvnw.cmd spring-boot:run
```

### Linux / macOS

Na pasta `PDV_grafica/demo`, execute:

```bash
./mvnw spring-boot:run
```

Depois que a aplicação iniciar, acesse:

```text
http://localhost:8080
```

O acesso às páginas da aplicação exige autenticação. Entre com o usuário administrador configurado pelas variáveis de ambiente.

## Executar testes e relatório de cobertura

### Windows (PowerShell)

```powershell
cd demo
.\mvnw.cmd test
```

### Linux / macOS

```bash
cd demo
./mvnw test
```

Os testes automatizados utilizam banco H2 em memória (perfil `test`) e cobrem serviços, controladores, repositórios, renderização das páginas e regras de segurança (autenticação, autorização por perfil e CSRF).

Ao finalizar `test`, o relatório de cobertura **JaCoCo** é gerado automaticamente em:

```text
demo/target/site/jacoco/index.html
```

## Documentação complementar

- [Requisitos do sistema](docs/requisitos.md)
- [Arquitetura do sistema](docs/arquitetura.md)
- [Modelo de dados](docs/modelagem-dados.md)
- [Histórico de desenvolvimento](docs/historico-desenvolvimento.md)
- [Diagrama de casos de uso (PlantUML)](docs/diagrama-casos-uso.puml)
- [Diagrama de classes (PlantUML)](docs/diagrama-classes.puml)

## Regras de negócio relevantes

- Os pedidos percorrem os estados `ABERTO`, `EM PRODUÇÃO`, `PRONTO` e `ENTREGUE`.
- A entrega só pode ocorrer a partir do estado `PRONTO`.
- O estoque é baixado na entrega do pedido, e não na sua criação.
- Itens de serviço não geram baixa de estoque.
- A disponibilidade dos produtos é validada antes de efetuar a baixa.
- O relatório financeiro por período apresenta os movimentos e os totais referentes ao intervalo informado; os indicadores gerais representam o histórico completo.
- As movimentações financeiras são registradas manualmente nesta versão.

## Observações de segurança e implantação

- Use senhas fortes para o banco e para o administrador.
- Não versione credenciais nem as publique em repositórios.
- A configuração atual de JPA usa `spring.jpa.hibernate.ddl-auto=update`, adequada ao contexto de desenvolvimento acadêmico; antes de uma implantação real, adote migrações versionadas (ex.: Flyway) e revise as configurações de produção.
- O sistema foi desenvolvido como projeto acadêmico e não deve ser considerado pronto para produção sem uma revisão adicional de segurança, operação, backup e implantação.
