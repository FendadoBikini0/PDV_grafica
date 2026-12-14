# Requisitos do Sistema — DigitalVX

## 1. Objetivo

O DigitalVX é um sistema web acadêmico para apoiar a gestão operacional de uma gráfica, reunindo cadastros, pedidos com emissão de Ordem de Serviço (OS), controle de estoque, autenticação por perfil e registros financeiros.

---

## 2. Requisitos funcionais

### RF01 — Painel inicial
O sistema deve apresentar uma página inicial com indicadores gerais da operação em tempo real (total de clientes, produtos ativos, serviços e pedidos).

### RF02 — Clientes
O sistema deve permitir cadastrar, consultar, editar e excluir clientes (com exclusão protegida quando houver registros vinculados), validando nome e e-mail.

### RF03 — Funcionários
O sistema deve permitir cadastrar, consultar, buscar, editar e excluir funcionários (impedindo exclusão quando vinculados a usuários do sistema ou pedidos).

### RF04 — Produtos
O sistema deve permitir cadastrar, consultar, editar e desativar logicamente (`ativo = false`) produtos físicos, com nome, código único entre ativos, preço e quantidade em estoque. Produtos vinculados a pedidos ainda não entregues não podem ser desativados.

### RF05 — Serviços
O sistema deve permitir cadastrar, consultar e editar serviços oferecidos pela gráfica, contendo tipo, preço e descrição opcional.

### RF06 — Pedidos
O sistema deve permitir registrar, consultar, editar (quando ainda não entregues e sem pagamentos vinculados) e excluir pedidos vinculados a clientes e funcionários, contendo produtos e/ou serviços.

### RF07 — Itens, descontos e valores dos pedidos
O sistema deve calcular os subtotais dos itens a partir das quantidades e dos preços obtidos do cadastro, aceitar desconto opcional (`0 <= desconto <= subtotal`) e calcular o valor total líquido (`total = subtotal - desconto`).

### RF08 — Acompanhamento de pedidos e Ordem de Serviço (OS)
O sistema deve permitir acompanhar os pedidos pelos status `ABERTO`, `EM PRODUÇÃO`, `PRONTO` e `ENTREGUE`, além de gerar uma **Ordem de Serviço imprimível** (`/pedidos/{id}/os`) com dados do atendimento, itens, subtotal, desconto, total e campo de assinatura.

### RF09 — Controle de estoque
O sistema deve apresentar as quantidades disponíveis dos produtos ativos, com busca rápida e identificação distinta para produtos **Disponíveis**, com **Estoque baixo** (1 a 5 unidades) ou **Sem estoque** (0).

### RF10 — Baixa e estorno de estoque
O sistema deve debitar o estoque dos produtos de forma atômica quando o pedido for entregue (a partir do status `PRONTO`), após validar a disponibilidade de todos os itens. Itens de serviço não alteram o estoque. Caso um pedido já entregue (sem pagamentos vinculados) seja excluído, o sistema deve estornar automaticamente as quantidades ao estoque.

### RF11 — Autenticação
O sistema deve exigir autenticação por formulário para acessar todas as rotas protegidas, disponibilizando logout seguro em todas as telas.

### RF12 — Controle de acesso
O sistema deve distinguir os perfis `ADMINISTRADOR` e `ATENDENTE`, restringindo o acesso à área de gerenciamento de usuários (`/usuarios/**`) exclusivamente ao perfil `ADMINISTRADOR` e exibindo página amigável de erro `403` em acessos não autorizados.

### RF13 — Gerenciamento de usuários
O sistema deve permitir ao administrador cadastrar usuários vinculados a funcionários ainda sem conta de acesso, exigindo senha mínima de 8 caracteres armazenada com hash BCrypt.

### RF14 — Movimentações financeiras
O sistema deve permitir registrar manualmente entradas e saídas financeiras, com descrição, categoria, tipo (`ENTRADA` ou `SAIDA`), valor positivo e data.

### RF15 — Histórico financeiro
O sistema deve apresentar o histórico das 10 movimentações financeiras mais recentes, mantendo os registros anteriores preservados no banco.

### RF16 — Indicadores financeiros mensais
O sistema deve apresentar os indicadores consolidados do **mês atual** contendo total de entradas, total de saídas e saldo do mês.

### RF17 — Relatório financeiro por período
O sistema deve permitir consultar movimentações entre duas datas informadas (`dataInicial <= dataFinal`), apresentando a listagem do intervalo e os totais de entradas, saídas e saldo do período.

---

## 3. Requisitos não funcionais

| Código | Categoria | Descrição |
|---|---|---|
| **RNF01** | Tecnologia | Desenvolvido em Java 21+ com Spring Boot 4.1.1 e Maven Wrapper. |
| **RNF02** | Persistência | Dados persistidos em PostgreSQL via Spring Data JPA e Hibernate, com `spring.jpa.open-in-view=false`. |
| **RNF03** | Interface | Interface web construída com Thymeleaf, HTML5 e CSS3, utilizando fragmentos reutilizáveis e páginas de erro (`403`, `404` e `500`). |
| **RNF04** | Segurança das senhas | Senhas armazenadas exclusivamente com hash BCrypt (`BCryptPasswordEncoder`). |
| **RNF05** | Proteção web | Autenticação, autorização por perfil e proteção CSRF gerenciadas pelo Spring Security, sem exposição de stack traces ao usuário final. |
| **RNF06** | Configuração | Credenciais do banco de dados e dados do administrador inicial configuráveis por variáveis de ambiente, fora do controle de versão. |
| **RNF07** | Testabilidade | Suíte automatizada (unitários, repositórios, segurança e integração web) executada em H2, com cobertura medida via JaCoCo e CI no GitHub Actions. |
| **RNF08** | Manutenibilidade | Separação clara entre `config`, `controller`, `dto`, `entity`, `repository`, `service` e `templates`. |

---

## 4. Regras de negócio consolidadas

- O número de cada pedido deve ser único.
- Um pedido deve possuir ao menos um item válido, com quantidade positiva e associado exclusivamente a um produto ativo ou a um serviço.
- O preço unitário do item é obtido do cadastro no servidor e gravado em `ItemPedido`.
- O desconto não pode ser negativo nem exceder o subtotal do pedido (`total = subtotal - desconto`).
- A entrega só pode ocorrer a partir do status `PRONTO`, com validação prévia e baixa atômica de estoque dos produtos físicos; serviços não alteram o estoque.
- Pedidos entregues ou com pagamentos vinculados não podem ser editados; pedidos com pagamentos vinculados não podem ser excluídos.
- A exclusão de um pedido entregue sem pagamentos estorna automaticamente as quantidades dos produtos ao estoque.
- Os indicadores principais do módulo financeiro consolidam o mês atual; o relatório por período calcula os valores do intervalo informado.
- As movimentações financeiras são registradas manualmente nesta versão.

---

## 5. Limites do escopo

Esta versão tem finalidade acadêmica e contempla os fluxos de cadastros, pedidos, emissão de Ordem de Serviço, estoque, autenticação por perfil e controle financeiro manual. Migrações versionadas (Flyway), integrações automáticas entre pagamentos de pedidos e lançamentos financeiros, e recursos avançados de implantação em produção ficam planejados para evoluções futuras.
