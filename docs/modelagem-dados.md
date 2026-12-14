# Modelo de Dados — DigitalVX

## 1. Visão geral

O modelo de dados do DigitalVX segue o paradigma relacional, com entidades Java mapeadas para o PostgreSQL via **Jakarta Persistence (JPA)** e **Hibernate 7**. O esquema possui **10 tabelas** cobrindo pessoas, clientes, funcionários, usuários, produtos, serviços, pedidos, itens de pedido, pagamentos e movimentações financeiras.

---

## 2. Descrição das entidades

| Entidade | Tabela | Descrição |
|---|---|---|
| `Pessoa` | `pessoas` | Classe abstrata base com atributos comuns: `id`, `nome`, `email` e `numero` (telefone). |
| `Cliente` | `clientes` | Especialização de `Pessoa` representando clientes da gráfica e seu histórico de pedidos. |
| `Funcionario` | `funcionarios` | Especialização de `Pessoa` representando colaboradores responsáveis pelos pedidos. |
| `Usuario` | `usuarios` | Conta de acesso ao sistema (`login` único, `senha` em hash BCrypt, `perfil` e vínculo 1:1 com `Funcionario`). |
| `Produto` | `produtos` | Item físico comercializado (`nome`, `codigo`, `preco`, `estoque` e flag `ativo` para desativação lógica). |
| `Servico` | `servicos` | Serviço oferecido pela gráfica (`tipo`, `preco` e `descricao`), sem controle de estoque. |
| `Pedido` | `pedidos` | Pedido registrado (`numero` único, `data`, `status`, `desconto`, `total`, `cliente` e `responsavel`). |
| `ItemPedido` | `itens_pedido` | Item do pedido (`quantidade`, `preco_unitario`, referência a `produto` **ou** `servico`). |
| `Pagamento` | `pagamentos` | Entidade preparada para registros de pagamento vinculados a pedidos (`valor`, `data`, `forma`). |
| `MovimentacaoFinanceira` | `movimentacoes_financeiras` | Registro financeiro (`descricao`, `categoria`, `tipo`, `valor`, `data`, `origem`, `referencia_id`) com restrição única `(origem, referencia_id)`. |

Enums do domínio:
- `Perfil`: `ADMINISTRADOR`, `ATENDENTE`.
- `TipoMovimentacao`: `ENTRADA`, `SAIDA`.

---

## 3. Diagrama Entidade-Relacionamento

```mermaid
erDiagram
    PESSOA ||--o| CLIENTE : especializa
    PESSOA ||--o| FUNCIONARIO : especializa
    FUNCIONARIO ||--o| USUARIO : possui
    CLIENTE ||--o{ PEDIDO : realiza
    FUNCIONARIO ||--o{ PEDIDO : registra
    PEDIDO ||--|{ ITEM_PEDIDO : contem
    PRODUTO ||--o{ ITEM_PEDIDO : referencia
    SERVICO ||--o{ ITEM_PEDIDO : referencia
    PEDIDO ||--o{ PAGAMENTO : recebe
    PEDIDO {
        bigint id PK
        varchar numero UK
        timestamp data
        varchar status
        numeric desconto
        numeric total
    }
    MOVIMENTACAO_FINANCEIRA {
        bigint id PK
        varchar descricao
        varchar categoria
        varchar tipo
        numeric valor
        timestamp data
        varchar origem
        bigint referencia_id
    }
```

### Relacionamentos principais
- `Cliente` e `Funcionario` herdam de `Pessoa`.
- Um `Funcionario` pode possuir no máximo um `Usuario` (`@OneToOne` obrigatório no lado de `Usuario`).
- Um `Cliente` pode realizar vários `Pedido`s; um `Funcionario` pode ser responsável por vários `Pedido`s.
- Um `Pedido` contém um ou mais `ItemPedido`s (`cascade = ALL`, `orphanRemoval = true`).
- Cada `ItemPedido` referencia exatamente um `Produto` **ou** um `Servico` (validado em `@PrePersist`/`@PreUpdate` e em `PedidoService`).
- `MovimentacaoFinanceira` opera de forma independente dos pedidos nesta versão (lançamentos manuais com `origem = "MANUAL"`), já possuindo estrutura para futura integração automática.

---

## 4. Regras de integridade e estratégia de carregamento

- **Unicidade:** `Pedido.numero`, `Usuario.login`, `Usuario.funcionario_id` e o par `(origem, referencia_id)` em `MovimentacaoFinanceira`.
- **Histórico de preços:** `ItemPedido.precoUnitario` armazena o valor vigente no momento do pedido, evitando que alterações futuras no catálogo alterem pedidos antigos.
- **Cálculo de total com desconto:** `subtotal = soma(quantidade * precoUnitario)` e `total = subtotal - desconto`, com `0 <= desconto <= subtotal`.
- **Integridade de estoque:** baixa executada somente na entrega (`PRONTO` → `ENTREGUE`) após validar saldo de todos os produtos; estorno automático caso um pedido entregue sem pagamentos seja excluído.
- **Carregamento `LAZY` e `@EntityGraph`:** associações `@ManyToOne` e `@OneToMany` de `Pedido` e `ItemPedido` utilizam `FetchType.LAZY`. Com `spring.jpa.open-in-view=false`, `PedidoRepository` carrega explicitamente os grafos necessários em cada operação (`findAllByOrderByDataDesc` e `findComDetalhesById`), evitando consultas N+1 e `LazyInitializationException`.
