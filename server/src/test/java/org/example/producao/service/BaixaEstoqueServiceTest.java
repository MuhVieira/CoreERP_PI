package org.example.producao.service;

import org.example.producao.model.FaltaInsumo;
import org.example.producao.model.ItemProducao;
import org.example.produto.model.ItemReceita;
import org.example.produto.model.Produto;
import org.example.provisorio.EstoqueInsumoEmMemoria;
import org.example.provisorio.Insumo;
import org.example.provisorio.MotivoMovimentacao;
import org.example.provisorio.MovimentacaoEstoque;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class BaixaEstoqueServiceTest {

    private EstoqueInsumoEmMemoria estoque;
    private BaixaEstoqueService service;
    private Insumo farinha;
    private Insumo ovo;
    private Insumo chocolate;
    private Produto bolo;
    private Produto brigadeiro;
    private Produto torta;

    @BeforeEach
    void prepararDados() {
        farinha = new Insumo(1, "Farinha de trigo", "g", new BigDecimal("1000"), new BigDecimal("0.0065"));
        ovo = new Insumo(2, "Ovo", "un", new BigDecimal("5"), new BigDecimal("0.80"));
        chocolate = new Insumo(3, "Chocolate em pó", "g", new BigDecimal("500"), new BigDecimal("0.04"));

        estoque = new EstoqueInsumoEmMemoria();
        estoque.adicionarInsumo(farinha);
        estoque.adicionarInsumo(ovo);
        estoque.adicionarInsumo(chocolate);
        service = new BaixaEstoqueService(estoque);

        bolo = new Produto(1, "Bolo simples", new BigDecimal("60.00"));
        bolo.adicionarItemReceita(new ItemReceita(farinha, new BigDecimal("300")));
        bolo.adicionarItemReceita(new ItemReceita(ovo, new BigDecimal("3")));

        brigadeiro = new Produto(2, "Brigadeiro", new BigDecimal("2.50"));
        brigadeiro.adicionarItemReceita(new ItemReceita(chocolate, new BigDecimal("10")));

        torta = new Produto(3, "Torta de limão", new BigDecimal("80.00"));
        torta.adicionarItemReceita(new ItemReceita(farinha, new BigDecimal("200")));
        torta.adicionarItemReceita(new ItemReceita(ovo, new BigDecimal("2")));
    }

    private List<ItemProducao> pedidoGrande() {
        return List.of(new ItemProducao(bolo, 2), new ItemProducao(brigadeiro, 20), new ItemProducao(torta, 1));
    }

    private static void assertValor(String esperado, BigDecimal obtido) {
        assertEquals(0, new BigDecimal(esperado).compareTo(obtido),
                "esperado " + esperado + ", obtido " + obtido);
    }

    @Test
    void calcularConsumoMultiplicaPelaQuantidadeESomaInsumosRepetidos() {
        Map<Integer, BigDecimal> consumo = service.calcularConsumo(pedidoGrande());

        assertValor("800", consumo.get(1));
        assertValor("8", consumo.get(2));
        assertValor("200", consumo.get(3));
    }

    @Test
    void estoqueSuficienteNaoTemFaltas() {
        assertTrue(service.verificarFaltas(List.of(new ItemProducao(bolo, 1))).isEmpty());
    }

    @Test
    void verificarFaltasApontaOQueFaltaSemMexerNoEstoque() {
        List<FaltaInsumo> faltas = service.verificarFaltas(pedidoGrande());

        assertEquals(1, faltas.size());
        assertEquals("Ovo", faltas.get(0).nomeInsumo());
        assertValor("8", faltas.get(0).necessario());
        assertValor("5", faltas.get(0).disponivel());
        assertValor("3", faltas.get(0).faltante());
        assertValor("5", ovo.getQuantidadeEstoque());
    }

    @Test
    void baixarEstoqueDescontaCadaInsumoMesmoFicandoNegativo() {
        service.baixarEstoque(10, pedidoGrande());

        assertValor("200", farinha.getQuantidadeEstoque());
        assertValor("-3", ovo.getQuantidadeEstoque());
        assertValor("300", chocolate.getQuantidadeEstoque());
        assertEquals(3, estoque.listarSaidasDoPedido(10).size());
    }

    @Test
    void baixarOMesmoPedidoDuasVezesDaErro() {
        service.baixarEstoque(10, pedidoGrande());

        assertThrows(IllegalStateException.class, () -> service.baixarEstoque(10, pedidoGrande()));
        assertValor("200", farinha.getQuantidadeEstoque());
    }

    @Test
    void insumoInexistenteNaoBaixaNada() {
        Insumo fantasma = new Insumo(99, "Insumo fora do estoque", "g", BigDecimal.ONE, BigDecimal.ONE);
        Produto estranho = new Produto(4, "Produto estranho", new BigDecimal("10.00"));
        estranho.adicionarItemReceita(new ItemReceita(fantasma, BigDecimal.ONE));

        assertThrows(IllegalArgumentException.class,
                () -> service.baixarEstoque(10, List.of(new ItemProducao(bolo, 1), new ItemProducao(estranho, 1))));
        assertValor("1000", farinha.getQuantidadeEstoque());
        assertTrue(estoque.listarSaidasDoPedido(10).isEmpty());
    }

    @Test
    void quantidadeMenorQueUmDaErro() {
        assertThrows(IllegalArgumentException.class,
                () -> service.calcularConsumo(List.of(new ItemProducao(bolo, 0))));
    }

    @Test
    void produtoSemFichaTecnicaNaoConsomeNada() {
        Produto refrigerante = new Produto(5, "Refrigerante", new BigDecimal("6.00"));

        assertTrue(service.calcularConsumo(List.of(new ItemProducao(refrigerante, 3))).isEmpty());
    }

    @Test
    void cancelamentoRegistraPerdaSemDevolverOEstoque() {
        service.baixarEstoque(10, pedidoGrande());

        BigDecimal valorPerdido = service.registrarPerdaPorCancelamento(10);

        assertValor("19.60", valorPerdido);
        assertValor("200", farinha.getQuantidadeEstoque());
        for (MovimentacaoEstoque saida : estoque.listarSaidasDoPedido(10)) {
            assertEquals(MotivoMovimentacao.PERDA, saida.motivo());
        }
        assertThrows(IllegalStateException.class, () -> service.baixarEstoque(10, pedidoGrande()));
    }

    @Test
    void cancelamentoSemBaixaDaErro() {
        assertThrows(IllegalStateException.class, () -> service.registrarPerdaPorCancelamento(10));
    }
}
