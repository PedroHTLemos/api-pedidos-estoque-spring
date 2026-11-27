package com.pedrolemos.estoque.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "movimentacao_estoque")
public class MovimentacaoEstoque {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "produto_id")
    private Produto produto;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoMovimentacao tipo;

    @Column(nullable = false)
    private int quantidade;

    @Column(name = "saldo_apos", nullable = false)
    private int saldoApos;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pedido_id")
    private Pedido pedido;

    @Column(length = 255)
    private String observacao;

    @Column(nullable = false)
    private String usuario;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm;

    public MovimentacaoEstoque() {}

    public MovimentacaoEstoque(Produto produto, TipoMovimentacao tipo, int quantidade, int saldoApos,
                               Pedido pedido, String observacao, String usuario, LocalDateTime criadoEm) {
        this.produto = produto;
        this.tipo = tipo;
        this.quantidade = quantidade;
        this.saldoApos = saldoApos;
        this.pedido = pedido;
        this.observacao = observacao;
        this.usuario = usuario;
        this.criadoEm = criadoEm;
    }

    public Long getId() { return id; }

    public Produto getProduto() { return produto; }

    public TipoMovimentacao getTipo() { return tipo; }

    public int getQuantidade() { return quantidade; }

    public int getSaldoApos() { return saldoApos; }

    public Pedido getPedido() { return pedido; }

    public String getObservacao() { return observacao; }

    public String getUsuario() { return usuario; }

    public LocalDateTime getCriadoEm() { return criadoEm; }
}
