CREATE TABLE produto (
    id BIGINT NOT NULL AUTO_INCREMENT,
    sku VARCHAR(50) NOT NULL,
    nome VARCHAR(255) NOT NULL,
    preco DECIMAL(12,2) NOT NULL,
    estoque INT NOT NULL DEFAULT 0,
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    fornecedor_id BIGINT NOT NULL,
    criado_em DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_produto_sku UNIQUE (sku),
    CONSTRAINT ck_produto_preco CHECK (preco >= 0),
    CONSTRAINT ck_produto_estoque CHECK (estoque >= 0),
    CONSTRAINT fk_produto_fornecedor FOREIGN KEY (fornecedor_id) REFERENCES fornecedor (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE pedido (
    id BIGINT NOT NULL AUTO_INCREMENT,
    empresa_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL,
    total DECIMAL(14,2) NOT NULL,
    criado_por VARCHAR(255) NOT NULL,
    criado_em DATETIME(6) NOT NULL,
    cancelado_em DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_pedido_empresa FOREIGN KEY (empresa_id) REFERENCES empresa (id),
    INDEX ix_pedido_empresa (empresa_id),
    INDEX ix_pedido_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE item_pedido (
    id BIGINT NOT NULL AUTO_INCREMENT,
    pedido_id BIGINT NOT NULL,
    produto_id BIGINT NOT NULL,
    quantidade INT NOT NULL,
    preco_unitario DECIMAL(12,2) NOT NULL,
    subtotal DECIMAL(14,2) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT ck_item_pedido_quantidade CHECK (quantidade > 0),
    CONSTRAINT uk_item_pedido_produto UNIQUE (pedido_id, produto_id),
    CONSTRAINT fk_item_pedido_pedido FOREIGN KEY (pedido_id) REFERENCES pedido (id),
    CONSTRAINT fk_item_pedido_produto FOREIGN KEY (produto_id) REFERENCES produto (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE movimentacao_estoque (
    id BIGINT NOT NULL AUTO_INCREMENT,
    produto_id BIGINT NOT NULL,
    tipo VARCHAR(30) NOT NULL,
    quantidade INT NOT NULL,
    saldo_apos INT NOT NULL,
    pedido_id BIGINT NULL,
    observacao VARCHAR(255) NULL,
    usuario VARCHAR(255) NOT NULL,
    criado_em DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT ck_movimentacao_quantidade CHECK (quantidade > 0),
    CONSTRAINT fk_movimentacao_produto FOREIGN KEY (produto_id) REFERENCES produto (id),
    CONSTRAINT fk_movimentacao_pedido FOREIGN KEY (pedido_id) REFERENCES pedido (id),
    INDEX ix_movimentacao_produto_criado (produto_id, criado_em)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
