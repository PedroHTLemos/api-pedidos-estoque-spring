CREATE TABLE empresa (
    id BIGINT NOT NULL AUTO_INCREMENT,
    cnpj VARCHAR(255) NOT NULL,
    nome_fantasia VARCHAR(255) NOT NULL,
    cep VARCHAR(255) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_empresa_cnpj UNIQUE (cnpj)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE fornecedor (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nome VARCHAR(255) NOT NULL,
    cpf_cnpj VARCHAR(255) NOT NULL,
    rg VARCHAR(255),
    data_nascimento DATE,
    email VARCHAR(255) NOT NULL,
    cep VARCHAR(255) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_fornecedor_cpf_cnpj UNIQUE (cpf_cnpj)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE empresa_fornecedor (
    empresa_id BIGINT NOT NULL,
    fornecedor_id BIGINT NOT NULL,
    PRIMARY KEY (empresa_id, fornecedor_id),
    CONSTRAINT fk_empresa_fornecedor_empresa FOREIGN KEY (empresa_id) REFERENCES empresa (id),
    CONSTRAINT fk_empresa_fornecedor_fornecedor FOREIGN KEY (fornecedor_id) REFERENCES fornecedor (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE usuario (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nome VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL,
    senha VARCHAR(255) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_usuario_email UNIQUE (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
