package com.pedrolemos.estoque.demo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

final class CatalogoDemo {

    private CatalogoDemo() {}

    record FornecedorDemo(String nome, LocalDate nascimentoSePessoaFisica, String rg, String cep) {

        boolean pessoaFisica() {
            return nascimentoSePessoaFisica != null;
        }
    }

    record EmpresaDemo(String nome, String uf, String cep, List<Integer> fornecedores) {}

    record ProdutoDemo(String nome, int fornecedor, String preco, int estoque, boolean ativo) {

        BigDecimal precoDecimal() {
            return new BigDecimal(preco);
        }
    }

    static final List<FornecedorDemo> FORNECEDORES = List.of(
            new FornecedorDemo("Alvorada Distribuidora Ltda", null, null, "30130100"),
            new FornecedorDemo("Papelaria Central Ltda", null, null, "01001000"),
            new FornecedorDemo("Móveis Pinheiros ME", null, null, "88010000"),
            new FornecedorDemo("Limpeza Total Comércio Ltda", null, null, "80010000"),
            new FornecedorDemo("Eletrônicos Sul Importadora S.A.", null, null, "04538133"),
            new FornecedorDemo("Informática Vale Verde Ltda", null, null, "31110000"),
            new FornecedorDemo("Ferragens Serra Azul Ltda", null, null, "86010000"),
            new FornecedorDemo("Carlos Eduardo Ramos", LocalDate.of(1978, 3, 12), "MG-10234567", "30130100"),
            new FornecedorDemo("Juliana Ferreira Lima", LocalDate.of(1985, 7, 22), "SP-28765432", "01001000"),
            new FornecedorDemo("Roberto Neves Campos", LocalDate.of(1970, 11, 2), "PR-5543210", "80010000"),
            new FornecedorDemo("Ana Paula Duarte", LocalDate.of(1992, 1, 30), "SC-1122334", "88010000"),
            new FornecedorDemo("Lucas Henrique Moura", LocalDate.of(2010, 5, 18), "MG-20998877", "31110000"));

    static final List<EmpresaDemo> EMPRESAS = List.of(
            new EmpresaDemo("Atlântica Comércio de Móveis", "PR", "80010000", List.of(0, 2, 3, 7, 8)),
            new EmpresaDemo("Pampa Papelaria e Suprimentos", "PR", "86010000", List.of(1, 3, 5, 9, 10)),
            new EmpresaDemo("Mineira Ferragens e Ferramentas", "MG", "30130100", List.of(0, 4, 6, 3, 11)),
            new EmpresaDemo("Horizonte Informática", "MG", "31110000", List.of(4, 5, 1, 11, 8)),
            new EmpresaDemo("Paulista Escritório & Cia", "SP", "01001000", List.of(1, 2, 4, 6, 10, 11)),
            new EmpresaDemo("Catarinense Limpeza e Higiene", "SC", "88010000", List.of(3, 0, 9, 7)));

    static final List<ProdutoDemo> PRODUTOS = List.of(
            new ProdutoDemo("Mouse óptico USB", 5, "39.90", 40, true),
            new ProdutoDemo("Teclado ABNT2 com fio", 5, "89.90", 25, true),
            new ProdutoDemo("Monitor LED 24 polegadas", 4, "789.00", 4, true),
            new ProdutoDemo("Headset com microfone", 4, "129.90", 0, true),
            new ProdutoDemo("Cabo HDMI 2 metros", 4, "34.50", 60, true),
            new ProdutoDemo("Webcam Full HD", 5, "219.00", 0, true),
            new ProdutoDemo("Hub USB 4 portas", 5, "59.90", 3, true),
            new ProdutoDemo("Resma de papel A4 500 folhas", 1, "27.50", 200, true),
            new ProdutoDemo("Caneta esferográfica azul (cx. 50)", 1, "42.00", 90, true),
            new ProdutoDemo("Grampeador de mesa", 1, "35.80", 15, true),
            new ProdutoDemo("Caderno universitário 200 folhas", 1, "18.90", 120, true),
            new ProdutoDemo("Pasta suspensa (cx. 50)", 1, "96.00", 4, true),
            new ProdutoDemo("Marca-texto amarelo", 1, "4.50", 300, true),
            new ProdutoDemo("Clips galvanizados nº 2 (cx. 100)", 1, "8.20", 80, true),
            new ProdutoDemo("Cadeira de escritório giratória", 2, "649.00", 8, true),
            new ProdutoDemo("Mesa para computador 120 cm", 2, "479.90", 5, true),
            new ProdutoDemo("Armário de aço 2 portas", 2, "1290.00", 3, true),
            new ProdutoDemo("Gaveteiro com 3 gavetas", 2, "349.00", 10, true),
            new ProdutoDemo("Luminária de mesa LED", 2, "119.90", 22, true),
            new ProdutoDemo("Detergente neutro 500 ml", 3, "2.49", 500, true),
            new ProdutoDemo("Desinfetante lavanda 2 L", 3, "12.90", 150, true),
            new ProdutoDemo("Álcool em gel 70% 500 ml", 3, "14.50", 0, true),
            new ProdutoDemo("Papel toalha interfolha (pct. 1000)", 3, "36.00", 60, true),
            new ProdutoDemo("Saco de lixo 100 L (pct. 10)", 3, "22.80", 75, true),
            new ProdutoDemo("Esponja dupla face", 0, "3.20", 400, true),
            new ProdutoDemo("Furadeira de impacto 650 W", 6, "289.90", 9, true),
            new ProdutoDemo("Jogo de chaves Allen", 6, "54.90", 0, true),
            new ProdutoDemo("Parafusadeira a bateria 12 V", 6, "399.00", 2, true),
            new ProdutoDemo("Cola instantânea gel 20 g", 6, "9.90", 30, false),
            new ProdutoDemo("Capa para notebook 15,6 polegadas", 5, "79.00", 12, false));
}
