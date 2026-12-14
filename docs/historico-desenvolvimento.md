# Histórico de Desenvolvimento — DigitalVX

## Etapa 1 — Estrutura inicial
- Configuração do projeto Java com Spring Boot e Maven.
- Configuração da persistência com PostgreSQL, Spring Data JPA e Hibernate.
- Criação da página inicial e da estrutura básica da interface web.

## Etapa 2 — Cadastros
- Implementação dos cadastros, consultas e edições de clientes, funcionários, produtos e serviços.
- Adição de validações de campos obrigatórios, e-mail, valores não negativos e exclusões protegidas.
- Implementação da desativação lógica de produtos (`ativo = false`) com proteção contra pedidos em andamento.

## Etapa 3 — Pedidos e vendas
- Criação das entidades `Pedido` e `ItemPedido` e integração com clientes, funcionários, produtos e serviços.
- Cálculo de subtotais e total do pedido com preços obtidos diretamente do cadastro.
- Fluxo de status: `ABERTO` → `EM PRODUÇÃO` → `PRONTO` → `ENTREGUE`.

## Etapa 4 — Controle de estoque
- Tela de acompanhamento de estoque com indicadores de produtos disponíveis, estoque baixo (1 a 5) e sem estoque (0).
- Baixa atômica de estoque na entrega do pedido, com validação prévia de saldo e isenção para serviços.

## Etapa 5 — Autenticação e usuários
- Integração com Spring Security (autenticação por formulário, BCrypt e proteção CSRF).
- Perfis `ADMINISTRADOR` e `ATENDENTE`, restringindo `/usuarios/**` ao administrador.
- Criação condicional do administrador inicial via variáveis de ambiente (`AdminInitializer`).

## Etapa 6 — Controle financeiro
- Criação da entidade `MovimentacaoFinanceira` e registro manual de entradas e saídas.
- Exibição das 10 movimentações mais recentes e relatório filtrado por período com totais.

## Etapa 7 — Testes iniciais
- Criação de testes automatizados com H2 para serviços, controladores e repositórios.

## Etapa 8 — Qualidade, CI e refinamentos de interface
- Configuração explícita do processador de anotações do Lombok, relatório de cobertura JaCoCo e pipeline de CI no GitHub Actions.
- Inclusão de `docker-compose.yml` (PostgreSQL 16) e `.env.example`.
- Otimização de consultas JPA (`findTop10ByOrderByDataDesc`, `@EntityGraph`, `findSemUsuario`).
- Modularização do frontend Thymeleaf com fragmentos reutilizáveis (`sidebar` e `footer`), logout em todas as telas e páginas customizadas de erro (`403` e `404`).
- Expansão da suíte de testes unitários e inclusão de testes de integração com `MockMvc` e `Spring Security Test`.

## Etapa 9 — Ordem de Serviço, descontos, estorno de estoque e estabilização final
- Implementação da **Ordem de Serviço (OS) imprimível** (`/pedidos/{id}/os`) com redirecionamento automático após criação de pedido e formatação legível de data e valores.
- Suporte a **desconto validado** em pedidos, **edição protegida** de pedidos em aberto e **exclusão com estorno automático de estoque** para pedidos entregues.
- Atualização dos indicadores financeiros principais para consolidarem o **mês atual**.
- Correção de conflito de merge pendente em `PedidoControllerTest` e resolução de `LazyInitializationException` em `/pedidos`, `/pedidos/{id}/os` e `/pedidos?editar={id}` com `@EntityGraph` e `possuiPagamentos`, acompanhada de teste de integração dedicado com `spring.jpa.open-in-view=false` (`PedidoWebIntegrationTest`, totalizando **93 testes automatizados**).
- Adição da página amigável de erro `500.html`, desativação de stack traces expostos (`server.error.include-stacktrace=never`), `.gitignore` na raiz e alinhamento completo do `README.md`, documentos em `docs/` e diagramas PlantUML.

---

## Situação atual

O DigitalVX encontra-se funcional, testado (93 testes automatizados e validação E2E completa em navegador real contra PostgreSQL 16) e com documentação sincronizada ao código-fonte.
