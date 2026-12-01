package coreerp.pedido;

import coreerp.cliente.ClienteDTO;
import coreerp.cliente.EnderecoDTO;
import coreerp.pagamento.TipoPagamento;
import coreerp.parametro.ParametrosDoPedidoDTO;
import coreerp.produto.ProdutoDTO;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import coreerp.produto.AdicionalDTO;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TelaNovoPedidoTest {

    private static final ParametrosDoPedidoDTO TODA_ENCOMENDA_50 =
            new ParametrosDoPedidoDTO(new BigDecimal("50"), new BigDecimal("0.00"));
    private static final ParametrosDoPedidoDTO A_PARTIR_DE_500_COM_30_5 =
            new ParametrosDoPedidoDTO(new BigDecimal("30.50"), new BigDecimal("500.00"));

    private static ClienteDTO cliente(int id, String nome, LocalDateTime ultimo, String... telefones) {
        return new ClienteDTO(id, nome, "32165498791", List.of(telefones), List.of(), ultimo == null ? 0 : 2,
                ultimo == null ? 0 : 2, ultimo, new BigDecimal("50.00"));
    }

    private static ProdutoDTO produto(int id, String nome, String preco) {
        return new ProdutoDTO(id, nome, new BigDecimal(preco), BigDecimal.ZERO, 0);
    }

    private static final List<AdicionalDTO> CARDAPIO = List.of(
            new AdicionalDTO(1, 11, "Morango", "g", new BigDecimal("100.000"), new BigDecimal("6.00")),
            new AdicionalDTO(2, 9, "Leite condensado", "g", new BigDecimal("100.000"), new BigDecimal("4.00")));

    @Test
    void adicionaisEscolhidosSomamNoPrecoDeCadaUnidadeETiradosNaoMudam() {
        assertEquals(new BigDecimal("10.00"), TelaNovoPedido.extraPorUnidade(Set.of(1, 2), CARDAPIO));
        assertEquals(new BigDecimal("4.00"), TelaNovoPedido.extraPorUnidade(Set.of(2, 99), CARDAPIO));
        assertEquals(BigDecimal.ZERO, TelaNovoPedido.extraPorUnidade(Set.of(), CARDAPIO));
    }

    @Test
    void personalizacaoEscolhidaApareceComoACozinhaVaiLer() {
        assertEquals("com Morango, sem Ovos, sem Cacau em pó",
                TelaNovoPedido.textoDaPersonalizacao(Set.of(1), List.of("Ovos", "Cacau em pó"), CARDAPIO));
        assertNull(TelaNovoPedido.textoDaPersonalizacao(Set.of(), List.of(), CARDAPIO));
    }

    @Test
    void oTotalESoASomaDosItensSemTaxaDeEntrega() {
        Map<ProdutoDTO, Integer> escolhidas = new LinkedHashMap<>();
        escolhidas.put(produto(1, "Bolo de pote", "14.00"), 6);
        escolhidas.put(produto(2, "Torta de limão", "95.00"), 1);

        assertEquals(new BigDecimal("179.00"), TelaNovoPedido.total(escolhidas));
        assertEquals(new BigDecimal("0.00"), TelaNovoPedido.total(Map.of()));
    }

    @Test
    void comValorMinimoZeroTodaEncomendaExigeOPercentualDoServidor() {
        assertTrue(TelaNovoPedido.exigeSinal(TipoPedido.ENCOMENDA, new BigDecimal("14.00"), TODA_ENCOMENDA_50));
        assertEquals(new BigDecimal("7.00"),
                TelaNovoPedido.sinalMinimo(TipoPedido.ENCOMENDA, new BigDecimal("14.00"), TODA_ENCOMENDA_50));
    }

    @Test
    void pedidoDeBalcaoNuncaExigeSinal() {
        assertFalse(TelaNovoPedido.exigeSinal(TipoPedido.BALCAO, new BigDecimal("2000.00"), TODA_ENCOMENDA_50));
        assertEquals(new BigDecimal("0.00"),
                TelaNovoPedido.sinalMinimo(TipoPedido.BALCAO, new BigDecimal("2000.00"), TODA_ENCOMENDA_50));
        assertEquals("Pedido de balcão não exige sinal",
                TelaNovoPedido.textoDaRegra(TipoPedido.BALCAO, new BigDecimal("2000.00"), TODA_ENCOMENDA_50));
    }

    @Test
    void aEncomendaExigeSinalAPartirDoValorMinimoInclusiveComoNoServidor() {
        assertFalse(TelaNovoPedido.exigeSinal(TipoPedido.ENCOMENDA, new BigDecimal("499.99"), A_PARTIR_DE_500_COM_30_5));
        assertTrue(TelaNovoPedido.exigeSinal(TipoPedido.ENCOMENDA, new BigDecimal("500.00"), A_PARTIR_DE_500_COM_30_5));
        assertEquals(new BigDecimal("152.50"),
                TelaNovoPedido.sinalMinimo(TipoPedido.ENCOMENDA, new BigDecimal("500.00"), A_PARTIR_DE_500_COM_30_5));
    }

    @Test
    void aRegraDoResumoMostraOPercentualEOValorMinimoDoServidor() {
        assertEquals("Encomenda: exige 30,5% antes da cozinha (RN02)",
                TelaNovoPedido.textoDaRegra(TipoPedido.ENCOMENDA, new BigDecimal("600.00"), A_PARTIR_DE_500_COM_30_5));
        assertEquals("Encomenda: exige 50% antes da cozinha (RN02)",
                TelaNovoPedido.textoDaRegra(TipoPedido.ENCOMENDA, new BigDecimal("10.00"), TODA_ENCOMENDA_50));
        assertTrue(TelaNovoPedido.textoDaRegra(TipoPedido.ENCOMENDA, new BigDecimal("100.00"), A_PARTIR_DE_500_COM_30_5)
                .startsWith("Encomenda a partir de R$"));
    }

    @Test
    void semAsRegrasDoServidorNaoInventaUmSinal() {
        assertFalse(TelaNovoPedido.exigeSinal(TipoPedido.ENCOMENDA, new BigDecimal("900.00"), null));
        assertEquals(new BigDecimal("0.00"), TelaNovoPedido.sinalMinimo(TipoPedido.ENCOMENDA, new BigDecimal("900.00"), null));
        assertEquals("Regra do sinal ainda não carregada do servidor",
                TelaNovoPedido.textoDaRegra(TipoPedido.ENCOMENDA, new BigDecimal("900.00"), null));
    }

    @Test
    void aoRecarregarOCatalogoOsItensFicamComOPrecoNovoEOsQueSairamSaem() {
        ProdutoDTO bolo = produto(1, "Bolo de pote", "14.00");
        ProdutoDTO torta = produto(2, "Torta de limão", "95.00");
        Map<ProdutoDTO, Integer> escolhidas = new LinkedHashMap<>();
        escolhidas.put(bolo, 6);
        escolhidas.put(torta, 1);
        ProdutoDTO boloMaisCaro = produto(1, "Bolo de pote", "15.00");

        Map<ProdutoDTO, Integer> atualizadas = TelaNovoPedido.manterNoCatalogo(escolhidas,
                List.of(boloMaisCaro, produto(3, "Brigadeiro", "3.00")));

        assertEquals(Map.of(boloMaisCaro, 6), atualizadas);
    }

    @Test
    void buscaPeloTelefoneOlhaTodosOsTelefonesEMostraPrimeiroQuemPediuPorUltimo() {
        ClienteDTO ana = cliente(1, "Ana", LocalDateTime.of(2026, 11, 2, 10, 0), "19991234567", "1938751234");
        ClienteDTO bia = cliente(2, "Bia", LocalDateTime.of(2026, 11, 28, 9, 0), "19998765432");
        ClienteDTO caio = cliente(3, "Caio", null, "11938751299");
        List<ClienteDTO> todos = List.of(ana, bia, caio);

        assertEquals(List.of(bia, ana, caio), TelaNovoPedido.clientesPeloTelefone(todos, ""));
        assertEquals(List.of(ana, caio), TelaNovoPedido.clientesPeloTelefone(todos, "3875"));
        assertEquals(List.of(ana), TelaNovoPedido.clientesPeloTelefone(todos, "1938751234"));
        assertEquals(List.of(), TelaNovoPedido.clientesPeloTelefone(todos, "1940000000"));
    }

    @Test
    void semBuscaMostraSoOsCincoMaisRecentes() {
        List<ClienteDTO> sete = new java.util.ArrayList<>();
        for (int i = 1; i <= 7; i++) {
            sete.add(cliente(i, "Cliente " + i, LocalDateTime.of(2026, 11, i, 10, 0), "1999123450" + i));
        }

        assertEquals(List.of(7, 6, 5, 4, 3),
                TelaNovoPedido.clientesPeloTelefone(sete, "").stream().map(ClienteDTO::id).toList());
        assertEquals(7, TelaNovoPedido.clientesPeloTelefone(sete, "1999").size());
    }

    @Test
    void detalheDoClienteMostraOTelefoneQueBateuEOsPedidos() {
        ClienteDTO ana = cliente(1, "Ana", LocalDateTime.of(2026, 11, 28, 10, 0), "19991234567", "1938751234");

        assertEquals("(19) 3875-1234 · 2 pedidos · último em 28/11/2026", TelaNovoPedido.detalheDoCliente(ana, "3875"));
        assertEquals("(19) 99123-4567 · 2 pedidos · último em 28/11/2026", TelaNovoPedido.detalheDoCliente(ana, ""));
        assertEquals("(11) 93875-1299 · nenhum pedido ainda",
                TelaNovoPedido.detalheDoCliente(cliente(3, "Caio", null, "11938751299"), ""));
    }

    @Test
    void pagamentoNoRegistroEhIntegralQuandoCobreOTotalESinalQuandoNao() {
        assertEquals(TipoPagamento.INTEGRAL, TelaNovoPedido.tipoDoPagamento(new BigDecimal("179.00"), new BigDecimal("179.00")));
        assertEquals(TipoPagamento.SINAL, TelaNovoPedido.tipoDoPagamento(new BigDecimal("89.50"), new BigDecimal("179.00")));
    }

    @Test
    void enderecoNovoEntraNoFimDaListaDoCliente() {
        EnderecoDTO centro = new EnderecoDTO(1, "13330010", "Rua A", "1", null, "Centro", "Indaiatuba", "SP");
        EnderecoDTO novo = new EnderecoDTO(9, "13334170", "Rua B", "2", null, "Cidade Nova", "Indaiatuba", "SP");
        ClienteDTO ana = new ClienteDTO(1, "Ana", "32165498791", List.of("19991234567"), List.of(centro), 0, 0, null,
                new BigDecimal("0.00"));

        ClienteDTO comNovo = TelaNovoPedido.comEndereco(ana, novo);

        assertEquals(List.of(centro, novo), comNovo.enderecos());
        assertEquals(List.of(centro), ana.enderecos());
    }

    @Test
    void dataEHoraCombinadasSoValemCompletasEExistentes() {
        assertEquals(LocalDateTime.of(2026, 12, 2, 14, 30), TelaNovoPedido.dataHoraCombinada("02/12/2026", "14:30"));
        assertNull(TelaNovoPedido.dataHoraCombinada("02/12/202", "14:30"));
        assertNull(TelaNovoPedido.dataHoraCombinada("31/02/2026", "14:30"));
        assertNull(TelaNovoPedido.dataHoraCombinada("02/12/2026", "25:00"));
        assertNull(TelaNovoPedido.dataHoraCombinada("", ""));
    }
}
